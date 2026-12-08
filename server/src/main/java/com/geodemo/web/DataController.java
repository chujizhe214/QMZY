package com.geodemo.web;

import com.geodemo.domain.Article;
import com.geodemo.domain.Brand;
import com.geodemo.domain.Channel;
import com.geodemo.domain.MonitorQuestion;
import com.geodemo.domain.PromptResponse;
import com.geodemo.repo.ArticleRepository;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.ChannelRepository;
import com.geodemo.repo.PromptResponseRepository;
import com.geodemo.repo.QuestionRepository;
import com.geodemo.service.WorkspaceAccess;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class DataController {
    private final BrandRepository brands;
    private final QuestionRepository questions;
    private final ChannelRepository channels;
    private final ArticleRepository articles;
    private final PromptResponseRepository responses;
    private final WorkspaceAccess access;
    private final boolean defenseMode;

    public DataController(BrandRepository brands, QuestionRepository questions, ChannelRepository channels,
                          ArticleRepository articles, PromptResponseRepository responses,
                          WorkspaceAccess access, @Value("${geodemo.defense-mode:false}") boolean defenseMode) {
        this.brands = brands;
        this.questions = questions;
        this.channels = channels;
        this.articles = articles;
        this.responses = responses;
        this.access = access;
        this.defenseMode = defenseMode;
    }

    @GetMapping("/bootstrap")
    public Map<String, Object> bootstrap() {
        List<Brand> available = brands();
        return Map.of("brands", available, "channels", channels.findAll(), "defenseMode", defenseMode);
    }

    @GetMapping("/brands")
    public List<Brand> brands() {
        return brands.findAllById(access.account().brandIds).stream()
                .sorted(Comparator.comparing(brand -> brand.id)).toList();
    }

    @GetMapping("/channels")
    public List<Channel> channels() {
        return channels.findAll();
    }

    @GetMapping("/articles")
    public List<Article> articles(@RequestParam Long brandId) {
        access.requireBrand(brandId);
        return articles.findByBrandIdOrderByIdAsc(brandId);
    }

    /**
     * 问题的指标同样来自真实采集：有采集记录就用回答算出来，
     * 没有采集记录则标记为待采集，而不是继续展示预置数值。
     */
    @GetMapping("/questions")
    public List<Map<String, Object>> questions(@RequestParam Long brandId) {
        access.requireBrand(brandId);
        List<Map<String, Object>> out = new ArrayList<>();
        for (MonitorQuestion question : questions.findByBrandIdOrderByIdAsc(brandId)) {
            List<PromptResponse> collected = responses.findByQuestionIdOrderByCollectedAtDesc(question.id)
                    .stream()
                    .filter(PromptResponse::succeeded)
                    .toList();

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", question.id);
            item.put("brandId", question.brandId);
            item.put("text", question.text);
            item.put("category", question.category);

            if (collected.isEmpty()) {
                item.put("avgRank", 0.0);
                item.put("mentionRate", 0.0);
                item.put("top3Rate", 0.0);
                item.put("delta", 0);
                item.put("pendingCollection", Boolean.TRUE);
                item.put("engines", "");
                item.put("sampleSize", 0);
                item.put("hasRealData", Boolean.FALSE);
            } else {
                int sample = collected.size();
                long mentioned = collected.stream().filter(PromptResponse::mentioned).count();
                double mentionRate = round(mentioned * 100.0 / sample);
                double avgRank = collected.stream()
                        .filter(PromptResponse::mentioned)
                        .mapToInt(r -> r.mentionRank == null ? 0 : r.mentionRank)
                        .filter(r -> r > 0)
                        .average().orElse(0);
                long top3 = collected.stream()
                        .filter(PromptResponse::mentioned)
                        .filter(r -> r.mentionRank != null && r.mentionRank >= 1 && r.mentionRank <= 3)
                        .count();
                String engines = collected.stream()
                        .map(r -> r.engine)
                        .filter(Objects::nonNull)
                        .distinct()
                        .collect(java.util.stream.Collectors.joining(","));

                item.put("avgRank", round(avgRank));
                item.put("mentionRate", mentionRate);
                item.put("top3Rate", round(top3 * 100.0 / sample));
                item.put("delta", 0);
                item.put("pendingCollection", Boolean.FALSE);
                item.put("engines", engines);
                item.put("sampleSize", sample);
                item.put("hasRealData", Boolean.TRUE);
                // 如实区分样本来源：演示种子与真实采集各多少条
                long seeds = collected.stream().filter(r -> r.demoSeed).count();
                item.put("seedSample", seeds);
                item.put("realSample", sample - seeds);
            }
            out.add(item);
        }
        return out;
    }

    private double round(double value) {
        return java.math.BigDecimal.valueOf(value)
                .setScale(1, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    @PutMapping("/questions")
    @Transactional
    public Map<String, Object> saveQuestions(@RequestBody SaveQuestionsRequest request) {
        access.requireBrand(request.brandId());
        if (request.texts() == null || request.texts().size() > 100 || request.texts().stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入 1–100 条监控问题");
        }
        Set<String> texts = request.texts().stream().map(String::strip).filter(text -> !text.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (texts.isEmpty() || texts.stream().anyMatch(text -> text.length() > 250)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "至少填写一条问题，每条不超过 250 字");
        }

        brands.findForUpdate(request.brandId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<MonitorQuestion> existing = questions.findByBrandIdOrderByIdAsc(request.brandId());
        Set<String> retained = new LinkedHashSet<>();
        var removed = existing.stream().filter(question -> !texts.contains(question.text) || !retained.add(question.text)).toList();
        questions.deleteAll(removed);
        List<MonitorQuestion> added = texts.stream().filter(text -> !retained.contains(text)).map(text -> {
            var question = new MonitorQuestion(request.brandId(), text, "自定义", 0, 0, 0, 0);
            question.pendingCollection = true;
            return question;
        }).toList();
        questions.saveAll(added);
        return Map.of("saved", texts.size());
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    public record SaveQuestionsRequest(Long brandId, List<String> texts) { }
}
