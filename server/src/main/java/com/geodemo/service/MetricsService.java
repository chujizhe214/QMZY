package com.geodemo.service;

import com.geodemo.domain.Brand;
import com.geodemo.domain.Citation;
import com.geodemo.domain.PromptResponse;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.CitationRepository;
import com.geodemo.repo.PromptResponseRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 所有指标都从 prompt_response 原始回答聚合得出。
 * 换了时间窗口或引擎，结果会跟着变 —— 这是和「把比率直接存字段」最本质的区别。
 */
@Service
public class MetricsService {

    private final PromptResponseRepository responses;
    private final CitationRepository citations;
    private final BrandRepository brands;

    public MetricsService(PromptResponseRepository responses, CitationRepository citations,
                          BrandRepository brands) {
        this.responses = responses;
        this.citations = citations;
        this.brands = brands;
    }

    public Map<String, Object> snapshot(Long brandId, int days, String engine) {
        Instant from = Instant.now().minus(Math.max(days, 1), ChronoUnit.DAYS);

        List<PromptResponse> raw;
        if (engine != null && !engine.isBlank()) {
            raw = responses.findByBrandIdAndEngineAndCollectedAtAfterOrderByCollectedAtAsc(brandId, engine, from);
        } else {
            raw = responses.findByBrandIdAndCollectedAtAfterOrderByCollectedAtAsc(brandId, from);
        }

        List<PromptResponse> ok = raw.stream().filter(PromptResponse::succeeded).toList();
        int sample = ok.size();

        long mentioned = ok.stream().filter(PromptResponse::mentioned).count();
        double mentionRate = sample == 0 ? 0 : round(mentioned * 100.0 / sample);

        double avgRank = ok.stream()
                .filter(PromptResponse::mentioned)
                .mapToInt(r -> r.mentionRank == null ? 0 : r.mentionRank)
                .filter(r -> r > 0)
                .average()
                .orElse(0);
        avgRank = round(avgRank);

        long top3 = ok.stream()
                .filter(PromptResponse::mentioned)
                .filter(r -> r.mentionRank != null && r.mentionRank >= 1 && r.mentionRank <= 3)
                .count();
        double top3Rate = sample == 0 ? 0 : round(top3 * 100.0 / sample);

        // 可见性 = 提及率 60% + TOP3 推荐率 40%，与需求说明书的复合评分口径一致
        double visibility = round(mentionRate * 0.6 + top3Rate * 0.4);

        Map<String, Long> sentiment = ok.stream()
                .collect(Collectors.groupingBy(r -> r.sentiment == null ? "neutral" : r.sentiment,
                        Collectors.counting()));
        long pos = sentiment.getOrDefault("positive", 0L);
        long neu = sentiment.getOrDefault("neutral", 0L);
        long neg = sentiment.getOrDefault("negative", 0L);

        // 口碑健康度只在「确实提到了品牌」的回答上计算，且分子分母同口径：
        // 未被提及的回答情感天然是 neutral，若混进来会让从未出现的品牌也拿到 60 分，
        // 也会让健康度超过 100。没有露出就没有口碑可言，故 separate 统计。
        List<PromptResponse> mentionedOnly = ok.stream().filter(PromptResponse::mentioned).toList();
        long mPos = mentionedOnly.stream().filter(r -> "positive".equals(r.sentiment)).count();
        long mNeu = mentionedOnly.stream().filter(r -> r.sentiment == null || "neutral".equals(r.sentiment)).count();
        double health = mentioned == 0 ? 0 : round((mPos * 1.0 + mNeu * 0.6) * 100.0 / mentioned);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("brandId", brandId);
        body.put("days", days);
        body.put("engine", engine == null ? "" : engine);
        body.put("sampleSize", sample);
        // 演示种子与真实采集分开统计，前端据此如实标注数据来源
        long seedSample = ok.stream().filter(r -> r.demoSeed).count();
        body.put("seedSample", seedSample);
        body.put("realSample", sample - seedSample);
        body.put("failedCount", raw.size() - ok.size());
        body.put("mentionRate", mentionRate);
        body.put("avgRank", avgRank);
        body.put("top3Rate", top3Rate);
        body.put("visibility", visibility);
        body.put("health", health);
        body.put("sentiment", Map.of(
                "positive", pos, "neutral", neu, "negative", neg));
        body.put("engines", byEngine(ok));
        body.put("trend", trend(ok, days));
        body.put("shareOfVoice", shareOfVoice(brandId, ok));
        body.put("channels", channelBreakdown(brandId, from, engine));

        // 与上一等长周期对比，涨跌全部由真实数据算出，没有对比数据时标记为不可用
        Instant prevFrom = from.minus(days, ChronoUnit.DAYS);
        List<PromptResponse> prevOk = responses
                .findByBrandIdAndCollectedAtAfterOrderByCollectedAtAsc(brandId, prevFrom)
                .stream()
                .filter(PromptResponse::succeeded)
                .filter(r -> r.collectedAt.isBefore(from))
                .toList();

        double prevMention = 0;
        double prevTop3 = 0;
        double prevVisibility = 0;
        double prevHealth = 0;
        if (!prevOk.isEmpty()) {
            int prevSample = prevOk.size();
            long prevMentioned = prevOk.stream().filter(PromptResponse::mentioned).count();
            prevMention = round(prevMentioned * 100.0 / prevSample);

            long prevTop3Count = prevOk.stream().filter(PromptResponse::mentioned)
                    .filter(r -> r.mentionRank != null && r.mentionRank >= 1 && r.mentionRank <= 3)
                    .count();
            prevTop3 = round(prevTop3Count * 100.0 / prevSample);
            prevVisibility = round(prevMention * 0.6 + prevTop3 * 0.4);

            List<PromptResponse> prevMentionedOnly = prevOk.stream().filter(PromptResponse::mentioned).toList();
            long prevPos = prevMentionedOnly.stream().filter(r -> "positive".equals(r.sentiment)).count();
            long prevNeu = prevMentionedOnly.stream()
                    .filter(r -> r.sentiment == null || "neutral".equals(r.sentiment)).count();
            prevHealth = prevMentionedOnly.isEmpty() ? 0
                    : round((prevPos * 1.0 + prevNeu * 0.6) * 100.0 / prevMentionedOnly.size());
        }

        body.put("previousSampleSize", prevOk.size());
        body.put("hasComparison", !prevOk.isEmpty());
        body.put("visibilityDelta", round(visibility - prevVisibility));
        body.put("mentionDelta", round(mentionRate - prevMention));
        body.put("top3Delta", round(top3Rate - prevTop3));
        body.put("healthDelta", round(health - prevHealth));

        return body;
    }

    /** 分引擎统计，直接来自真实采集，不再用 visibility ± 偏移量编造 */
    private List<Map<String, Object>> byEngine(List<PromptResponse> ok) {
        Map<String, List<PromptResponse>> grouped = ok.stream()
                .collect(Collectors.groupingBy(r -> r.engine == null ? "未知" : r.engine,
                        LinkedHashMap::new, Collectors.toList()));

        List<Map<String, Object>> list = new ArrayList<>();
        grouped.forEach((engine, items) -> {
            int sample = items.size();
            long mentioned = items.stream().filter(PromptResponse::mentioned).count();
            long top3 = items.stream().filter(PromptResponse::mentioned)
                    .filter(r -> r.mentionRank != null && r.mentionRank >= 1 && r.mentionRank <= 3)
                    .count();
            double mention = sample == 0 ? 0 : round(mentioned * 100.0 / sample);
            double top3Rate = sample == 0 ? 0 : round(top3 * 100.0 / sample);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", engine);
            m.put("sampleSize", sample);
            m.put("mentionRate", mention);
            m.put("top3Rate", top3Rate);
            m.put("visibility", round(mention * 0.6 + top3Rate * 0.4));
            list.add(m);
        });
        list.sort(Comparator.comparingDouble((Map<String, Object> m) -> (double) m.get("visibility")).reversed());
        return list;
    }

    /** 按自然日聚合提及率；采集天数不足时只有一个点，这是真实的采样密度 */
    private List<Map<String, Object>> trend(List<PromptResponse> ok, int days) {
        Map<LocalDate, List<PromptResponse>> byDay = ok.stream()
                .collect(Collectors.groupingBy(
                        r -> r.collectedAt.atZone(ZoneId.systemDefault()).toLocalDate(),
                        TreeMap::new, Collectors.toList()));

        List<Map<String, Object>> points = new ArrayList<>();
        byDay.forEach((day, items) -> {
            long mentioned = items.stream().filter(PromptResponse::mentioned).count();
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("date", day.toString());
            point.put("mentionRate", round(mentioned * 100.0 / items.size()));
            point.put("sampleSize", items.size());
            points.add(point);
        });
        return points;
    }

    /**
     * 声量份额：用同行业的其他品牌作为竞品，统计本品牌在回答中的提及占比。
     * 竞品是否被提及同样是对原始回答做的文本判定，不是预设数值。
     */
    /** 品牌在回答里的所有可能写法：全名 + 配置的别名 */
    private static List<String> namesOf(Brand brand) {
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        if (brand.name != null && !brand.name.isBlank()) {
            set.add(brand.name.trim());
        }
        if (brand.aliases != null && !brand.aliases.isBlank()) {
            for (String alias : brand.aliases.split("[,，;；/]")) {
                if (!alias.isBlank()) {
                    set.add(alias.trim());
                }
            }
        }
        return new ArrayList<>(set);
    }

    private Map<String, Object> shareOfVoice(Long brandId, List<PromptResponse> ok) {
        Brand self = brands.findById(brandId).orElse(null);
        List<Brand> competitors = brands.findAll().stream()
                .filter(b -> !b.id.equals(brandId))
                .filter(b -> self == null || self.industry == null || self.industry.equals(b.industry))
                .toList();

        Map<String, Integer> counts = new LinkedHashMap<>();
        // 品牌名 + 别名一起匹配：AI 回答里同一个品牌可能写成 "通义千问" 或 "Qwen"，
        // 只比对全名会漏掉别名写法，导致份额失真。
        Map<String, List<String>> needles = new LinkedHashMap<>();
        if (self != null) {
            counts.put(self.name, 0);
            needles.put(self.name, namesOf(self));
        }
        for (Brand competitor : competitors) {
            counts.put(competitor.name, 0);
            needles.put(competitor.name, namesOf(competitor));
        }

        for (PromptResponse response : ok) {
            String answer = response.rawAnswer;
            if (answer == null) {
                continue;
            }
            for (Map.Entry<String, List<String>> entry : needles.entrySet()) {
                for (String needle : entry.getValue()) {
                    if (!needle.isBlank() && answer.contains(needle)) {
                        counts.merge(entry.getKey(), 1, Integer::sum);
                        break;
                    }
                }
            }
        }

        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        List<Map<String, Object>> list = new ArrayList<>();
        counts.forEach((name, count) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", name);
            m.put("mentions", count);
            m.put("share", total == 0 ? 0 : round(count * 100.0 / total));
            m.put("self", self != null && name.equals(self.name));
            list.add(m);
        });
        list.sort(Comparator.comparingInt((Map<String, Object> m) -> (int) m.get("mentions")).reversed());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("totalMentions", total);
        body.put("items", list);
        return body;
    }

    private List<Map<String, Object>> channelBreakdown(Long brandId, Instant from, String engine) {
        List<Citation> list = citations.findByBrandIdAndCollectedAtAfter(brandId, from);
        if (engine != null && !engine.isBlank()) {
            list = list.stream().filter(c -> engine.equals(c.engine)).toList();
        }

        Map<String, Long> byType = list.stream()
                .collect(Collectors.groupingBy(c -> c.channelType == null ? "其他" : c.channelType,
                        Collectors.counting()));
        int total = list.size();

        List<Map<String, Object>> out = new ArrayList<>();
        byType.forEach((type, count) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("type", type);
            m.put("count", count);
            m.put("share", total == 0 ? 0 : round(count * 100.0 / total));
            out.add(m);
        });
        out.sort(Comparator.comparingLong((Map<String, Object> m) -> (long) m.get("count")).reversed());
        return out;
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
