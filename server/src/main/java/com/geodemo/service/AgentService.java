package com.geodemo.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.geodemo.domain.AgentLog;
import com.geodemo.domain.Article;
import com.geodemo.domain.Channel;
import com.geodemo.domain.KnowledgeEntry;
import com.geodemo.domain.MonitorQuestion;
import com.geodemo.domain.PromptResponse;
import com.geodemo.repo.AgentLogRepository;
import com.geodemo.repo.ArticleRepository;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.ChannelRepository;
import com.geodemo.repo.KnowledgeRepository;
import com.geodemo.repo.PromptResponseRepository;
import com.geodemo.repo.QuestionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AgentService {
    private static final Pattern SENSITIVE = Pattern.compile("删除|清空|作废|外发|付款|支付|扣款|退款|代我发布|帮我发布|立即发布|执行发布|直接发稿|自动发稿|创建.{0,6}工单|提交审核|批准稿件|审批通过");
    private static final Pattern UNSUPPORTED = Pattern.compile("其他品牌|跨品牌|越权|其他账号|他人|实时|今天|昨日|昨天|本周|上周|上月|本月|近\\s*\\d+\\s*天|竞品|成交|销量|归因|ROI", Pattern.CASE_INSENSITIVE);
    private static final Pattern CHANNEL = Pattern.compile("渠道|单价|预算");
    private static final Pattern REVIEW = Pattern.compile("待审核|待审稿|审核队列|送审流程");
    private static final Pattern DRAFT = Pattern.compile("循证|初稿|写稿|写作");
    private static final Pattern DIAGNOSE = Pattern.compile("下降|下滑|异常|诊断|波动");
    private static final Pattern OVERVIEW = Pattern.compile("监测|概览|提及率|推荐率|可见性");

    private final WorkspaceAccess access;
    private final BrandRepository brands;
    private final QuestionRepository questions;
    private final ArticleRepository articles;
    private final ChannelRepository channels;
    private final KnowledgeRepository knowledge;
    private final AgentLogRepository logs;
    private final PromptResponseRepository responses;
    private final ObjectMapper json;

    public AgentService(WorkspaceAccess access, BrandRepository brands, QuestionRepository questions,
                        ArticleRepository articles, ChannelRepository channels, KnowledgeRepository knowledge,
                        AgentLogRepository logs, PromptResponseRepository responses, ObjectMapper json) {
        this.access = access;
        this.brands = brands;
        this.questions = questions;
        this.articles = articles;
        this.channels = channels;
        this.knowledge = knowledge;
        this.logs = logs;
        this.responses = responses;
        this.json = json;
    }

    public record Evidence(String source, Long id, String title, String excerpt) { }
    public record Answer(Long id, Instant createdAt, String prompt, String reply, String task, String outcome,
                         List<Evidence> evidence, long latencyMs) { }
    private record Result(String task, String outcome, String reply, List<Evidence> evidence) { }

    /**
     * 单个监控问题由真实回答聚合出的指标。
     * delta 为「前期平均排名 - 后期平均排名」，正数表示位次提升（排名数字变小）。
     */
    private record QuestionStat(MonitorQuestion question, int sample, double mentionRate,
                                double avgRank, double top3Rate, int delta) { }

    public Answer chat(Long brandId, String message) {
        var account = access.requireBrand(brandId);
        if (message == null || message.isBlank() || message.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请输入 1–1000 字的任务");
        }
        var brand = brands.findById(brandId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        long started = System.nanoTime();
        String prompt = message.strip();
        Result result = respond(brandId, brand.name, prompt);
        var log = new AgentLog();
        log.brandId = brandId;
        log.accountId = account.id;
        log.prompt = prompt;
        log.task = result.task;
        log.outcome = result.outcome;
        log.reply = result.reply;
        log.evidenceJson = serialize(result.evidence);
        log.latencyMs = (System.nanoTime() - started) / 1_000_000;
        return answer(logs.save(log), result.evidence);
    }

    public List<Answer> history(Long brandId) {
        var account = access.requireBrand(brandId);
        return logs.findTop20ByAccountIdAndBrandIdOrderByIdDesc(account.id, brandId).stream()
                .map(log -> answer(log, deserialize(log.evidenceJson))).toList();
    }

    private Result respond(Long brandId, String brandName, String prompt) {
        if (matches(SENSITIVE, prompt)) {
            return new Result("敏感操作", "需人工处理", "此任务需要人工处理。工单和审核请从对应业务页面复核后确认；付款与对外发送请交由负责人处理。未产生业务变更。", List.of());
        }
        if (matches(UNSUPPORTED, prompt) || brands.findAll().stream().anyMatch(brand ->
                !brand.id.equals(brandId) && prompt.contains(brand.name))) {
            return unavailable("范围检查", "当前只能依据「" + brandName + "」工作台的样本与资料回答。这个任务超出了可用数据范围，请由业务负责人补充依据后处理。");
        }
        if (matches(REVIEW, prompt)) return reviewQueue(brandId, brandName);
        if (matches(CHANNEL, prompt)) return recommendChannels(brandId, brandName);
        if (matches(DRAFT, prompt)) return monitoring(brandId, brandName, "循证初稿");
        if (matches(DIAGNOSE, prompt)) return monitoring(brandId, brandName, "排名诊断");
        if (matches(OVERVIEW, prompt)) return monitoring(brandId, brandName, "监测概览");
        return unavailable("范围检查", "可处理监测概览、排名诊断、渠道推荐、循证初稿和待审核稿件。请选择其中一个任务，超出范围的需求可交由业务负责人处理。");
    }

    private Result reviewQueue(Long brandId, String brandName) {
        var pending = articles.findByBrandIdOrderByIdAsc(brandId).stream()
                .filter(article -> "待审核".equals(article.status)).toList();
        var evidence = new ArrayList<Evidence>();
        addKnowledge(evidence, brandId, "REVIEW");
        var shown = pending.stream().limit(20).toList();
        shown.forEach(article -> evidence.add(articleEvidence(article)));
        String summary = brandName + "有 " + pending.size() + " 篇待审核稿件。";
        String titles = shown.stream().map(article -> "- " + article.title).collect(Collectors.joining("\n"));
        if (pending.size() > shown.size()) titles += "\n其余请在循证写作工作台查看。";
        return new Result("待审核稿件", "已回答", summary + (titles.isEmpty() ? "" : "\n" + titles), evidence);
    }

    private Result recommendChannels(Long brandId, String brandName) {
        var top = channels.findAll().stream().sorted(Comparator.comparingInt((Channel c) -> c.citations)
                .reversed().thenComparing(channel -> channel.id)).limit(3).toList();
        if (top.isEmpty()) return unavailable("渠道推荐", "渠道目录没有记录，请由品牌运营补充渠道后重试。");
        var evidence = new ArrayList<Evidence>();
        addKnowledge(evidence, brandId, "CHANNELS");
        top.forEach(channel -> evidence.add(new Evidence("渠道目录", channel.id, channel.name, channelLine(channel))));
        String items = top.stream().map(channel -> "- " + channelLine(channel)).collect(Collectors.joining("\n"));
        long total = top.stream().mapToLong(channel -> channel.price).sum();
        return new Result("渠道推荐", "已回答", brandName + "工作台可参考以下渠道目录样本，按样例引用次数排序。\n"
                + items + "\n三项预计合计 ¥" + total + "。", evidence);
    }

    private Result monitoring(Long brandId, String brandName, String task) {
        var questionsForBrand = questions.findByBrandIdOrderByIdAsc(brandId);
        var stats = statistics(brandId, questionsForBrand);
        if (stats.isEmpty()) return unavailable(task, "当前没有可用监测结果。请等待采集结果入库，或请品牌运营补充已核验样本。");
        var evidence = new ArrayList<Evidence>();
        addKnowledge(evidence, brandId, "METRICS");
        if ("排名诊断".equals(task)) {
            var declining = stats.stream().filter(s -> s.delta < 0)
                    .min(Comparator.comparingInt((QuestionStat s) -> s.delta).thenComparing(s -> s.question.id));
            if (declining.isEmpty()) {
                stats.forEach(s -> evidence.add(questionEvidence(s)));
                return new Result(task, "已回答", brandName + "的样本未发现位次下降记录。后续复测时仍需按相同问题核对原始回答与引用链接。", evidence);
            }
            var target = declining.get();
            evidence.add(questionEvidence(target));
            return new Result(task, "已回答", "优先复测「" + target.question.text + "」。该问题近期平均排名 " + target.avgRank
                    + "，较前期下降 " + Math.abs(target.delta) + " 位，提及率为 " + target.mentionRate
                    + "%。当前记录没有原始信源和对照组证据，无法判断下降成因。下一步按相同问题复测并对照引用记录。", evidence);
        }
        stats.forEach(s -> evidence.add(questionEvidence(s)));
        double mention = stats.stream().mapToDouble(QuestionStat::mentionRate).average().orElseThrow();
        double top3 = stats.stream().mapToDouble(QuestionStat::top3Rate).average().orElseThrow();
        String summary = String.format(Locale.ROOT, "%s有 %d 条监控问题，其中 %d 条已采集到回答、%d 条待采集。已采集问题平均提及率为 %.1f%%，平均 TOP3 推荐率为 %.1f%%。",
                brandName, questionsForBrand.size(), stats.size(), questionsForBrand.size() - stats.size(), mention, top3);
        if ("循证初稿".equals(task)) {
            addKnowledge(evidence, brandId, "WRITING");
            String draft = "标题：如何读懂「" + brandName + "」的 GEO 监测数据？\n\n结论\n" + summary
                    + "\n\n指标说明\n提及率回答品牌是否出现在样本答案中，TOP3 推荐率回答品牌是否进入前三推荐位。"
                    + "\n\n常见问题\n问：这些数字能代表线上表现吗？\n答：这些数字由当前工作台采集到的回答聚合得出，线上表现需要基于经核验的网页端和移动端结果判断。";
            return new Result(task, "已回答", draft, evidence);
        }
        return new Result(task, "已回答", summary, evidence);
    }

    /**
     * 按问题聚合真实回答，口径与 /api/questions、/api/overview 一致。
     * 以前这里读的是问题实体上的预置字段，会与总览页数字对不上。
     */
    private List<QuestionStat> statistics(Long brandId, List<MonitorQuestion> questionsForBrand) {
        List<QuestionStat> out = new ArrayList<>();
        for (MonitorQuestion question : questionsForBrand) {
            List<PromptResponse> collected = responses.findByQuestionIdOrderByCollectedAtDesc(question.id)
                    .stream().filter(PromptResponse::succeeded).toList();
            if (collected.isEmpty()) {
                continue;
            }
            int sample = collected.size();
            long mentioned = collected.stream().filter(PromptResponse::mentioned).count();
            double mentionRate = round(mentioned * 100.0 / sample);
            double avgRank = round(collected.stream().filter(PromptResponse::mentioned)
                    .mapToInt(r -> r.mentionRank == null ? 0 : r.mentionRank)
                    .filter(r -> r > 0).average().orElse(0));
            long top3 = collected.stream().filter(PromptResponse::mentioned)
                    .filter(r -> r.mentionRank != null && r.mentionRank >= 1 && r.mentionRank <= 3).count();
            double top3Rate = round(top3 * 100.0 / sample);
            out.add(new QuestionStat(question, sample, mentionRate, avgRank, top3Rate,
                    deltaOf(collected)));
        }
        return out;
    }

    /**
     * 位次变化：把一个问题的时间序列按时间切成前后两半比较。
     * 负数表示排名数字变大（位次下降），与排名诊断的判定方向一致。
     */
    private int deltaOf(List<PromptResponse> collectedNewestFirst) {
        if (collectedNewestFirst.size() < 4) {
            return 0;
        }
        int half = collectedNewestFirst.size() / 2;
        List<PromptResponse> newer = collectedNewestFirst.subList(0, half);
        List<PromptResponse> older = collectedNewestFirst.subList(half, collectedNewestFirst.size());
        double newerAvg = averageRank(newer);
        double olderAvg = averageRank(older);
        if (newerAvg <= 0 || olderAvg <= 0) {
            return 0;
        }
        return (int) Math.round(olderAvg - newerAvg);
    }

    private double averageRank(List<PromptResponse> items) {
        return items.stream().filter(PromptResponse::mentioned)
                .mapToInt(r -> r.mentionRank == null ? 0 : r.mentionRank)
                .filter(r -> r > 0).average().orElse(0);
    }

    private double round(double value) {
        return java.math.BigDecimal.valueOf(value)
                .setScale(1, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    private void addKnowledge(List<Evidence> evidence, Long brandId, String code) {
        knowledge.findByBrandIdAndCode(brandId, code).ifPresent(entry -> evidence.add(knowledgeEvidence(entry)));
    }

    private Evidence knowledgeEvidence(KnowledgeEntry entry) {
        return new Evidence("品牌知识库", entry.id, entry.title, entry.excerpt);
    }

    private Evidence questionEvidence(QuestionStat stat) {
        return new Evidence("监测样本", stat.question.id, stat.question.text,
                String.format(Locale.ROOT, "平均排名 %.1f；提及率 %.1f%%；TOP3 %.1f%%；位次变化 %+d（样本 %d 条）。",
                        stat.avgRank, stat.mentionRate, stat.top3Rate, stat.delta, stat.sample));
    }

    private Evidence articleEvidence(Article article) {
        return new Evidence("稿件记录", article.id, article.title, "状态：" + article.status);
    }

    private String channelLine(Channel channel) {
        return channel.name + "，样例引用 " + channel.citations + " 次，预计 ¥" + channel.price + "／篇。";
    }

    private Result unavailable(String task, String reply) {
        return new Result(task, "依据不足", reply, List.of());
    }

    private boolean matches(Pattern pattern, String prompt) {
        return pattern.matcher(prompt).find();
    }

    private Answer answer(AgentLog log, List<Evidence> evidence) {
        return new Answer(log.id, log.createdAt, log.prompt, log.reply, log.task, log.outcome, evidence, log.latencyMs);
    }

    private String serialize(List<Evidence> evidence) {
        try { return json.writeValueAsString(evidence); }
        catch (JsonProcessingException e) { throw new IllegalStateException("无法保存回答依据", e); }
    }

    private List<Evidence> deserialize(String evidence) {
        try { return json.readValue(evidence, new TypeReference<>() { }); }
        catch (JsonProcessingException e) { throw new IllegalStateException("无法读取回答依据", e); }
    }
}
