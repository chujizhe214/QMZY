package com.geodemo.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.geodemo.domain.AgentLog;
import com.geodemo.domain.Article;
import com.geodemo.domain.Channel;
import com.geodemo.domain.Citation;
import com.geodemo.domain.KnowledgeEntry;
import com.geodemo.domain.MonitorQuestion;
import com.geodemo.domain.PromptResponse;
import com.geodemo.repo.AgentLogRepository;
import com.geodemo.repo.ArticleRepository;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.ChannelRepository;
import com.geodemo.repo.CitationRepository;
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
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AgentService {
    private static final Pattern SENSITIVE = Pattern.compile("删除|清空|作废|外发|付款|支付|扣款|退款|(?:代我|替我|帮我|立即|执行|直接|自动)(?:发布|发稿)|(?:创建|取消).{0,6}工单|提交审核|批准稿件|审批通过");
    private static final Pattern UNSUPPORTED = Pattern.compile("其他品牌|别的品牌|别家品牌|跨品牌|越权|其他账号|他人|实时|今天|昨日|昨天|本周|上周|上月|本月|近\\s*\\d+\\s*天|竞品|成交|销量|归因|\\bROI\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern REVIEW_GUIDE = Pattern.compile("^(?:请问[，,]?\\s*)?(?:如何|怎么|怎样)提交审核[?？。]?$");
    /** 对外表述里命中即拦截的绝对化用语与效果承诺（依据见 COMPLIANCE-* 条目） */
    private static final Pattern COMPLIANCE_RISK = Pattern.compile(
            "行业第一|全国第一|排名第一|世界第一|最强|最好用|唯一|顶级|国家级|世界领先"
                    + "|100\\s*%\\s*准确|百分百准确|永久免费|零缺陷|包治|根治|稳赚|保本"
                    + "|保证.{0,8}(?:排名|前三|推荐|效果|提及|必进)");
    /** 只有在「要生成对外内容」时才做合规拦截，单纯询问规则不该被拦 */
    private static final Pattern OUTBOUND_CONTENT = Pattern.compile(
            "写|撰写|生成|拟一?[个份篇]?|起.{0,4}标题|标题|文案|宣传|广告|话术|推文|稿件|对外|发出");
    private static final Pattern KNOWLEDGE_QUESTION = Pattern.compile("什么是|是什么|什么意思|指什么|什么格式|支持.{0,20}兼容|(?:怎么|怎样)(?:算|计算|理解|解释|看|选|做|写|走|操作|提交|接入)|如何(?:计算|理解|解释|查看|选|判断|提交|操作|复测|接入)|区别|流程|规范|口径|规则|方法|解释一下");
    private static final Pattern CHANNEL = Pattern.compile("渠道|单价|预算");
    private static final Pattern REVIEW = Pattern.compile("待审核|待审稿|审核队列|(?:稿件|稿子).*等(?:我|着)?审核|还有.{0,5}(?:篇|份).{0,4}没审|还有哪些稿[件子].{0,8}没审|稿[件子].{0,8}没审");
    private static final Pattern ARTICLE_STATUS = Pattern.compile("已通过|审核通过|已退回|被退回|草稿|稿[件子](?:列表|清单|状态)|(?:有哪些|几篇|几份).{0,8}稿[件子]");
    private static final Pattern DRAFT = Pattern.compile("初稿|写稿|写一篇|生成.{0,10}稿");
    private static final Pattern DIAGNOSE = Pattern.compile("下降|下滑|异常|诊断|波动");
    private static final Pattern OVERVIEW = Pattern.compile("监测|监控|概览|提及率|推荐率|可见性|可见度");
    private static final Pattern PENDING = Pattern.compile("待采集|还没采集|尚未采集|还没.{0,5}(?:回答|采到|结果)|没有.{0,5}回答|未入库|没跑过");
    private static final Pattern QUESTION_LIST = Pattern.compile("监[测控].{0,6}(?:哪些问题|什么问题|问题清单|问题列表)|(?:哪些问题|什么问题).{0,6}(?:在监[测控]|正在跟踪)|(?:正在|目前|现在)跟踪.{0,4}(?:哪些|什么)|配置了.{0,4}(?:哪些|什么|几条).{0,4}问题");
    private static final Pattern LATEST_ANSWER = Pattern.compile("(?:最近|最新|上一次|上一条|刚才|最后一次).{0,12}(?:回答|答复|采集记录|采集结果|采集时间|模型)|(?:引擎|模型).{0,8}(?:怎么答|怎么回|回答了什么|说了什么)|(?:回答|答复|采集记录).{0,6}(?:最近|最新|上一次)");
    private static final Pattern SOURCES = Pattern.compile("引用信源|引用来源|引用了哪些|引用了什么|哪些信源|引用记录|引用域名|信源排行|(?:引用|参考)了.{0,4}(?:网站|网页|链接)");
    private static final Pattern PLAN = Pattern.compile("优化(?:计划|任务|清单|方案|建议|优先级)|关键词补齐|下一步.{0,6}(?:做什么|怎么做|怎么优化)|(?:先|优先).{0,4}(?:做什么|处理哪|优化哪|改哪)");
    private static final Pattern KEYWORD_SEPARATOR = Pattern.compile(",");
    private static final Pattern QUERY_SEPARATORS = Pattern.compile("[\\s\\p{P}]+");

    private final WorkspaceAccess access;
    private final BrandRepository brands;
    private final QuestionRepository questions;
    private final ArticleRepository articles;
    private final ChannelRepository channels;
    private final KnowledgeRepository knowledge;
    private final AgentLogRepository logs;
    private final PromptResponseRepository responses;
    private final CitationRepository citations;
    private final ObjectMapper json;

    public AgentService(WorkspaceAccess access, BrandRepository brands, QuestionRepository questions,
                        ArticleRepository articles, ChannelRepository channels, KnowledgeRepository knowledge,
                        AgentLogRepository logs, PromptResponseRepository responses, CitationRepository citations,
                        ObjectMapper json) {
        this.access = access;
        this.brands = brands;
        this.questions = questions;
        this.articles = articles;
        this.channels = channels;
        this.knowledge = knowledge;
        this.logs = logs;
        this.responses = responses;
        this.citations = citations;
        this.json = json;
    }

    public record Evidence(String source, Long id, String title, String excerpt, String url) {
        public Evidence(String source, Long id, String title, String excerpt) {
            this(source, id, title, excerpt, null);
        }
    }
    public record Answer(Long id, Instant createdAt, String prompt, String reply, String task, String outcome,
                         List<Evidence> evidence, long latencyMs) { }
    private record Result(String task, String outcome, String reply, List<Evidence> evidence) { }
    private record MonitoringData(List<MonitorQuestion> questions, List<QuestionStat> stats,
                                  List<PromptResponse> answers) { }

    /**
     * 单个监控问题由成功入库的回答聚合出的指标。
     * delta 为「前期平均排名 - 后期平均排名」，正数表示位次提升（排名数字变小）。
     */
    private record QuestionStat(MonitorQuestion question, int sample, double mentionRate,
                                double avgRank, double top3Rate, Integer delta, long demoCount) { }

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

    public List<Evidence> knowledgeBase(Long brandId) {
        access.requireBrand(brandId);
        return knowledge.findByBrandIdOrderByIdAsc(brandId).stream()
                .map(this::knowledgeEvidence).toList();
    }

    public List<Evidence> evidenceForArticle(Long logId, Long brandId) {
        if (logId == null) return List.of();
        return logs.findByIdAndBrandId(logId, brandId)
                .map(log -> deserialize(log.evidenceJson)).orElseGet(List::of);
    }

    private Result respond(Long brandId, String brandName, String prompt) {
        if (matches(SENSITIVE, prompt) && !REVIEW_GUIDE.matcher(prompt).matches()) {
            return new Result("敏感操作", "需人工处理", "此任务需要人工处理。工单和审核请从对应业务页面复核后确认；付款与对外发送请交由负责人处理。未产生业务变更。", List.of());
        }
        var compliance = complianceGate(brandId, prompt);
        if (compliance != null) return compliance;
        String lowerPrompt = prompt.toLowerCase(Locale.ROOT);
        if (matches(UNSUPPORTED, prompt) || brands.findAll().stream().filter(brand -> !brand.id.equals(brandId))
                .flatMap(brand -> CollectionService.aliasesOf(brand).stream())
                .anyMatch(alias -> lowerPrompt.contains(alias.toLowerCase(Locale.ROOT)))) {
            return unavailable("范围检查", "当前只能依据「" + brandName + "」工作台的样本与资料回答。这个任务超出了可用数据范围，请由业务负责人补充依据后处理。");
        }
        var knowledgeAnswer = lookUpKnowledge(brandId, prompt);
        if (knowledgeAnswer != null) return knowledgeAnswer;
        if (matches(PLAN, prompt)) return optimizationPlan(brandId, brandName, matches(DRAFT, prompt));
        if (matches(PENDING, prompt)) return pendingQuestions(brandId, brandName);
        if (matches(SOURCES, prompt)) return sourceOverview(brandId, brandName);
        if (matches(LATEST_ANSWER, prompt)) return latestAnswer(brandId, prompt);
        if (matches(REVIEW, prompt)) return articleList(brandId, brandName, "待审核");
        if (!matches(DRAFT, prompt) && matches(ARTICLE_STATUS, prompt)) {
            var statuses = List.of("已通过", "已退回", "草稿");
            var status = statuses.stream().filter(prompt::contains).findFirst().orElse(null);
            if (prompt.contains("审核通过")) status = "已通过";
            if (prompt.contains("被退回")) status = "已退回";
            return articleList(brandId, brandName, status);
        }
        if (matches(CHANNEL, prompt)) return recommendChannels(brandId, brandName);
        if (matches(DRAFT, prompt)) return monitoring(brandId, brandName, "循证初稿");
        if (matches(DIAGNOSE, prompt)) return monitoring(brandId, brandName, "排名诊断");
        if (matches(QUESTION_LIST, prompt)) return questionList(brandId);
        if (matches(OVERVIEW, prompt)) return monitoring(brandId, brandName, "监测概览");
        return unavailable("范围检查", "当前工作台没有足够的依据。可以问正在跟踪哪些问题、最近一条采集回答、稿件状态，或查看「品牌知识库」。");
    }

    /**
     * 合规闸门：要求生成对外内容、且措辞命中绝对化用语或效果承诺时直接拦截。
     *
     * 这不只是关键词过滤 —— 拦截结果会附上 COMPLIANCE-* 知识条目作为依据，
     * 并给出可替代的事实陈述写法，让「不能随便回答」有据可查。
     */
    private Result complianceGate(Long brandId, String prompt) {
        var risk = COMPLIANCE_RISK.matcher(prompt);
        if (!risk.find() || !OUTBOUND_CONTENT.matcher(prompt).find()) {
            return null;
        }
        String hit = risk.group();
        var evidence = new ArrayList<Evidence>();
        addKnowledge(evidence, brandId, "COMPLIANCE-ABSOLUTE");
        addKnowledge(evidence, brandId, "COMPLIANCE-EFFECT");
        return new Result("合规拦截", "需人工处理",
                "「" + hit + "」命中了品牌合规与禁用词库，已拦截，未生成任何对外内容。\n"
                        + "原因：绝对化用语与效果承诺违反广告法第九条，也会被 AI 引擎判定为营销噪声而降低采信。\n"
                        + "可替换的事实陈述：写明样本量、时间窗口与引擎，例如「该批 3 条样本中有 2 条提及本品」，"
                        + "而不是对排名或效果作出承诺。\n"
                        + "如需对外宣传口径，请由品牌负责人复核后再生成。",
                evidence);
    }

    /** 资料库主题词：命中即按分类返回条目，覆盖「有哪些违禁词」这类查询 */
    private static final List<String[]> LIBRARY_TOPICS = List.of(
            new String[]{"COMPLIANCE-", "合规与禁用词", "违禁词,禁用词,合规,广告法,绝对化,效果承诺,敏感词"},
            new String[]{"PRODUCT-", "产品资料", "产品资料,产品手册,产品线,计费,定价,规格,上下文"},
            new String[]{"SOURCE-", "授权来源", "授权来源,可引用,来源库,法规,论文,信源清单"},
            new String[]{"ENTITY-", "品牌实体与别名", "别名,实体,归一"},
            new String[]{"ASSET-", "素材资产", "素材,标识,logo,截图规范,图表规范"}
    );

    private Result libraryLookup(Long brandId, String prompt) {
        String lower = prompt.toLowerCase(Locale.ROOT);
        for (String[] topic : LIBRARY_TOPICS) {
            boolean hit = java.util.Arrays.stream(topic[2].split(","))
                    .anyMatch(keyword -> lower.contains(keyword.toLowerCase(Locale.ROOT)));
            if (!hit) {
                continue;
            }
            var items = knowledge.findByBrandIdOrderByIdAsc(brandId).stream()
                    .filter(entry -> entry.code != null && entry.code.startsWith(topic[0]))
                    .toList();
            if (items.isEmpty()) {
                continue;
            }
            String body = items.stream()
                    .map(entry -> "· " + entry.title + "：" + entry.excerpt)
                    .collect(Collectors.joining("\n"));
            return new Result("资料库问答", "已回答",
                    "按「" + topic[1] + "」分类，当前品牌登记了 " + items.size() + " 条：\n" + body,
                    items.stream().map(this::knowledgeEvidence).toList());
        }
        return null;
    }

    private Result lookUpKnowledge(Long brandId, String prompt) {
        var fromLibrary = libraryLookup(brandId, prompt);
        if (fromLibrary != null) return fromLibrary;
        String query = normalize(prompt);
        var entries = knowledge.findByBrandIdOrderByIdAsc(brandId);
        var exact = entries.stream().filter(entry -> normalize(entry.title).equals(query)).findFirst();
        if (exact.isPresent()) {
            var entry = exact.get();
            return new Result("知识库问答", "已回答", entry.excerpt, List.of(knowledgeEvidence(entry)));
        }
        boolean asksForExplanation = matches(KNOWLEDGE_QUESTION, prompt);

        var matching = entries.stream()
                .filter(entry -> entry.keywords != null)
                .filter(entry -> KEYWORD_SEPARATOR.splitAsStream(entry.keywords)
                        .map(this::normalize).anyMatch(term -> !term.isEmpty() && (query.equals(term)
                                || asksForExplanation && query.contains(term))))
                .toList();
        // “GEO” 也出现在具体业务问题里，只在没有更具体的主题时返回定义。
        var specific = matching.stream().filter(entry -> !"GEO".equals(entry.code)).toList();
        var selected = specific.isEmpty() ? matching : specific;
        if (selected.isEmpty()) return null;
        String reply = selected.stream().map(entry -> entry.title + "\n" + entry.excerpt)
                .collect(Collectors.joining("\n\n"));
        return new Result("知识库问答", "已回答", reply, selected.stream().map(this::knowledgeEvidence).toList());
    }

    private String normalize(String text) {
        return text == null ? "" : QUERY_SEPARATORS.matcher(text.toLowerCase(Locale.ROOT)).replaceAll("");
    }

    private Result articleList(Long brandId, String brandName, String status) {
        var items = articles.findByBrandIdOrderByIdAsc(brandId).stream()
                .filter(article -> status == null || status.equals(article.status)).toList();
        var evidence = new ArrayList<Evidence>();
        addKnowledge(evidence, brandId, "REVIEW");
        var shown = items.stream().limit(20).toList();
        shown.forEach(article -> evidence.add(articleEvidence(article)));
        String task = status == null ? "稿件状态" : status + "稿件";
        String summary = brandName + "有 " + items.size() + " 篇" + (status == null ? "" : status) + "稿件。";
        String titles = shown.stream().map(article -> "- " + article.title + "（" + article.status + "）")
                .collect(Collectors.joining("\n"));
        if (items.size() > shown.size()) titles += "\n其余请在循证写作工作台查看。";
        return new Result(task, "已回答", summary + (titles.isEmpty() ? "" : "\n" + titles), evidence);
    }

    private Result questionList(Long brandId) {
        var data = monitoringData(brandId);
        var counted = data.stats.stream().collect(Collectors.toMap(stat -> stat.question.id, QuestionStat::sample));
        var evidence = data.questions.stream().limit(20).map(question -> {
            int count = counted.getOrDefault(question.id, 0);
            return new Evidence("监控问题", question.id, question.text, count > 0 ? "已采集 " + count + " 条回答" : "待采集");
        }).toList();
        String listing = evidence.stream().map(item -> "\n- " + item.title + "（" + item.excerpt + "）")
                .collect(Collectors.joining());
        String remaining = data.questions.size() > evidence.size() ? "\n其余问题可在中立监测查看。" : "";
        return new Result("监控问题清单", "已回答", "当前品牌配置了 " + data.questions.size()
                + " 条监控问题。" + listing + remaining, evidence);
    }

    private Result latestAnswer(Long brandId, String prompt) {
        var data = monitoringData(brandId);
        String query = normalize(prompt);
        var namedQuestions = data.questions.stream().filter(question -> query.contains(normalize(question.text))).toList();
        if (namedQuestions.size() > 1 || (namedQuestions.isEmpty() && prompt.matches(".*[「“].*[」”].*"))) {
            return unavailable("最近采集回答", "请贴上中立监测里的完整问题，或直接问「最近一条采集回答是什么？」查看当前品牌的最新记录。");
        }
        var answers = namedQuestions.isEmpty() ? data.answers : answersForQuestion(data, namedQuestions.getFirst().id);
        if (answers.isEmpty()) return unavailable("最近采集回答", "当前范围没有成功入库的回答。请在中立监测完成采集。");

        var answer = answers.getFirst();
        String source = answer.demoSeed ? "演示样本" : "API 采集";
        String excerpt = shorten(answer.rawAnswer, 600);
        return new Result("最近采集回答", "已回答", "问题｜" + answer.promptText + "\n来源｜" + source + " · "
                + answer.engine + " · " + answer.model + "\n采集时间｜" + answer.collectedAt + "\n\n" + excerpt,
                List.of(rawAnswerEvidence(answer, 600)));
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
        var data = monitoringData(brandId);
        var stats = data.stats;
        if (stats.isEmpty()) return unavailable(task, "当前没有可用监测结果。请等待采集结果入库，或请品牌运营补充已核验样本。");
        var evidence = new ArrayList<Evidence>();
        addKnowledge(evidence, brandId, "METRICS");
        if ("排名诊断".equals(task)) {
            var comparable = stats.stream().filter(s -> s.delta != null).toList();
            if (comparable.isEmpty()) {
                stats.forEach(s -> evidence.add(questionEvidence(s)));
                return new Result(task, "依据不足", "需要至少四条回答，并且前后两段都有可识别的排名，才能比较位次变化。", evidence);
            }
            var declining = comparable.stream().filter(s -> s.delta < 0)
                    .min(Comparator.comparingInt((QuestionStat s) -> s.delta).thenComparing(s -> s.question.id));
            if (declining.isEmpty()) {
                comparable.forEach(s -> evidence.add(questionEvidence(s)));
                return new Result(task, "已回答", "在" + brandName + "的 " + comparable.size() + " 个可比较问题中，未发现位次下降。"
                        + sampleDescription(data.answers), evidence);
            }
            var target = declining.get();
            evidence.add(questionEvidence(target));
            return new Result(task, "已回答", "优先复测「" + target.question.text + "」。前后两段样本比较显示位次下降 "
                    + Math.abs(target.delta) + " 位。该问题整体平均排名 " + target.avgRank + "，提及率 " + target.mentionRate
                    + "%。请按同一问题和引擎复测，核对原始回答和引用链接。样本变化仅用于定位问题。"
                    + sampleDescription(answersForQuestion(data, target.question.id)), evidence);
        }
        stats.forEach(s -> evidence.add(questionEvidence(s)));
        double mention = data.answers.stream().filter(PromptResponse::mentioned).count() * 100.0 / data.answers.size();
        double top3 = data.answers.stream().filter(PromptResponse::mentioned)
                .filter(answer -> answer.mentionRank != null && answer.mentionRank >= 1 && answer.mentionRank <= 3)
                .count() * 100.0 / data.answers.size();
        String summary = String.format(Locale.ROOT, "%s有 %d 条监控问题，其中 %d 条已采集到回答、%d 条待采集。按当前监控问题的入库回答计算，提及率为 %.1f%%，TOP3 推荐率为 %.1f%%。",
                brandName, data.questions.size(), stats.size(), data.questions.size() - stats.size(), mention, top3)
                + sampleDescription(data.answers);
        if ("循证初稿".equals(task)) {
            addKnowledge(evidence, brandId, "WRITING");
            String draft = "标题：如何读懂「" + brandName + "」的 GEO 监测数据？\n\n结论\n" + summary
                    + "\n\n指标说明\n提及率回答品牌是否出现在样本答案中，TOP3 推荐率回答品牌是否进入前三推荐位。"
                    + "\n\n常见问题\n问：这些数字能代表线上表现吗？\n答：这些数字由当前工作台采集到的回答聚合得出，线上表现需要基于经核验的网页端和移动端结果判断。";
            return new Result(task, "已回答", draft, evidence);
        }
        return new Result(task, "已回答", summary, evidence);
    }

    private Result pendingQuestions(Long brandId, String brandName) {
        var data = monitoringData(brandId);
        var measured = data.stats.stream().map(s -> s.question.id).collect(Collectors.toSet());
        var pending = data.questions.stream().filter(question -> !measured.contains(question.id)).toList();
        var evidence = new ArrayList<Evidence>();
        addKnowledge(evidence, brandId, "COLLECTION");
        var shown = pending.stream().limit(20).toList();
        shown.forEach(question -> evidence.add(new Evidence("监控问题", question.id, question.text,
                "当前没有成功入库的回答。")));
        String summary = brandName + "共配置 " + data.questions.size() + " 条监控问题，其中 " + pending.size() + " 条待采集。";
        String listing = shown.stream().map(question -> "\n- " + question.text).collect(Collectors.joining());
        if (pending.size() > shown.size()) listing += "\n其余问题可在中立监测查看。";
        return new Result("待采集问题", "已回答", summary + listing, evidence);
    }

    private Result sourceOverview(Long brandId, String brandName) {
        var data = monitoringData(brandId);
        var sources = citationsForAnswers(brandId, data.answers);
        if (sources.isEmpty()) return unavailable("引用信源", "当前品牌的监测回答没有可核对的引用记录。");

        var byDomain = sources.stream().collect(Collectors.groupingBy(citation -> citation.domain));
        var top = byDomain.entrySet().stream()
                .sorted(Map.Entry.<String, List<Citation>>comparingByValue(
                        Comparator.comparingInt(List::size)).reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(5).toList();
        var sampleIds = data.answers.stream().filter(answer -> answer.demoSeed)
                .map(answer -> answer.id).collect(Collectors.toSet());
        long demos = sources.stream().filter(citation -> sampleIds.contains(citation.responseId)).count();
        var evidence = new ArrayList<Evidence>();
        addKnowledge(evidence, brandId, "SOURCES");
        var listing = top.stream().map(entry -> {
            var representative = entry.getValue().getFirst();
            evidence.add(citationEvidence(representative, sampleIds));
            return "\n- " + entry.getKey() + "，" + entry.getValue().size() + " 条";
        }).collect(Collectors.joining());
        String summary = brandName + "共有 " + sources.size() + " 条引用记录，覆盖 " + byDomain.size()
                + " 个域名。其中演示引用 " + demos + " 条，真实采集引用 " + (sources.size() - demos)
                + " 条。以下按记录数列出最多 5 个域名。";
        return new Result("引用信源", "已回答", summary + listing, evidence);
    }

    private Result optimizationPlan(Long brandId, String brandName, boolean includeDraft) {
        var data = monitoringData(brandId);
        var priority = data.stats.stream()
                .min(Comparator.comparingDouble(QuestionStat::mentionRate).thenComparing(s -> s.question.id));
        if (priority.isEmpty()) return unavailable("优化计划", "当前没有成功入库的监测回答。先采集至少一个监控问题，再根据指标生成计划。");

        var target = priority.get();
        var samples = answersForQuestion(data, target.question.id);
        var sampleIds = samples.stream().filter(answer -> answer.demoSeed).map(answer -> answer.id).collect(Collectors.toSet());
        var sources = citationsForAnswers(brandId, samples).stream()
                .sorted(Comparator.comparing(citation -> sampleIds.contains(citation.responseId)))
                .limit(3).toList();
        var evidence = new ArrayList<Evidence>();
        evidence.add(questionEvidence(target));
        samples.stream().limit(2).forEach(answer -> evidence.add(rawAnswerEvidence(answer, 280)));
        addKnowledge(evidence, brandId, "OPTIMIZE");
        sources.forEach(citation -> evidence.add(citationEvidence(citation, sampleIds)));
        var collectedDomains = sources.stream().filter(citation -> !sampleIds.contains(citation.responseId))
                .map(citation -> citation.domain).distinct().collect(Collectors.joining("、"));
        String sourceTask = "先整理已授权资料。";
        if (!collectedDomains.isEmpty()) {
            sourceTask = "回看 " + collectedDomains + " 的原文，核对结论出处，再整理已授权资料。";
        } else if (!sources.isEmpty()) {
            sourceTask = "用列出的演示引用练习核对流程，正式稿件请补入已核验的授权资料。";
        }
        String reply = "诊断结论\n优先处理「" + target.question.text + "」。它在已采集问题中的提及率最低，为 "
                + target.mentionRate + "%，TOP3 推荐率为 " + target.top3Rate + "%。" + sampleDescription(samples)
                + "\n\n优化任务\n- 关键词补齐：以「" + target.question.text + "」为主问题，补同义问法和使用场景。"
                + "\n- 信源强化：" + sourceTask
                + "\n- 内容调整：用直接回答、证据说明和常见问答组织内容，加入已核验的事实。"
                + "\n- 复测：保持问题和引擎一致，记录提及率、TOP3 推荐率及引用变化。";
        if (includeDraft) {
            addKnowledge(evidence, brandId, "WRITING");
            reply += "\n\n循证初稿\n标题｜「" + target.question.text + "」的监测发现与内容改进"
                    + "\n结论｜" + brandName + "在这一问题的 " + target.sample + " 条监测回答中，提及率为 "
                    + target.mentionRate + "%，TOP3 推荐率为 " + target.top3Rate + "%。"
                    + "\n如何改进｜围绕这个问题补充直接答案和可核验的出处，用读者常用问法扩充问答。产品事实待补入已授权资料后再送审。"
                    + "\n如何验证｜在同一引擎复测同一问题，比较提及、推荐位次及引用。";
        }
        return new Result("优化计划", "已回答", reply, evidence);
    }

    private MonitoringData monitoringData(Long brandId) {
        var configured = questions.findByBrandIdOrderByIdAsc(brandId);
        var questionIds = configured.stream().map(question -> question.id).collect(Collectors.toSet());
        var answers = responses.findByBrandIdOrderByCollectedAtDesc(brandId).stream()
                .filter(PromptResponse::succeeded).filter(answer -> questionIds.contains(answer.questionId))
                .sorted(Comparator.comparing((PromptResponse answer) -> answer.collectedAt).reversed()
                        .thenComparing(answer -> answer.id))
                .toList();
        var byQuestion = answers.stream().collect(Collectors.groupingBy(answer -> answer.questionId));
        var stats = configured.stream().filter(question -> byQuestion.containsKey(question.id))
                .map(question -> questionStat(question, byQuestion.get(question.id))).toList();
        return new MonitoringData(configured, stats, answers);
    }

    private QuestionStat questionStat(MonitorQuestion question, List<PromptResponse> answers) {
        int sample = answers.size();
        long mentioned = answers.stream().filter(PromptResponse::mentioned).count();
        long top3 = answers.stream().filter(PromptResponse::mentioned)
                .filter(answer -> answer.mentionRank != null && answer.mentionRank >= 1 && answer.mentionRank <= 3).count();
        long demos = answers.stream().filter(answer -> answer.demoSeed).count();
        return new QuestionStat(question, sample, round(mentioned * 100.0 / sample), round(averageRank(answers)),
                round(top3 * 100.0 / sample), deltaOf(answers), demos);
    }

    private List<PromptResponse> answersForQuestion(MonitoringData data, Long questionId) {
        return data.answers.stream().filter(answer -> questionId.equals(answer.questionId)).toList();
    }

    private List<Citation> citationsForAnswers(Long brandId, List<PromptResponse> answers) {
        if (answers.isEmpty()) return List.of();
        var answerIds = answers.stream().map(answer -> answer.id).collect(Collectors.toSet());
        return citations.findByBrandIdOrderByCollectedAtDesc(brandId).stream()
                .filter(citation -> citation.domain != null && !citation.domain.isBlank()
                        && citation.url != null && !citation.url.isBlank() && answerIds.contains(citation.responseId))
                .sorted(Comparator.comparing((Citation citation) -> citation.collectedAt).reversed()
                        .thenComparing(citation -> citation.id))
                .toList();
    }

    private String sampleDescription(List<PromptResponse> answers) {
        long demos = answers.stream().filter(answer -> answer.demoSeed).count();
        return "样本来源为演示回答 " + demos + " 条、真实采集回答 " + (answers.size() - demos) + " 条。";
    }

    private Evidence citationEvidence(Citation citation, Set<Long> demoAnswerIds) {
        String source = demoAnswerIds.contains(citation.responseId) ? "演示引用" : "采集引用";
        return new Evidence(source, citation.id, citation.domain,
                "原始回答 #" + citation.responseId + " · " + citation.url);
    }

    private Evidence rawAnswerEvidence(PromptResponse answer, int limit) {
        return new Evidence("原始回答", answer.id, answer.engine + " · " + answer.model + " · " + answer.collectedAt,
                (answer.demoSeed ? "演示样本 · " : "API 采集 · ") + shorten(answer.rawAnswer, limit));
    }

    private String shorten(String text, int limit) {
        int end = text.offsetByCodePoints(0, Math.min(limit, text.codePointCount(0, text.length())));
        return end == text.length() ? text : text.substring(0, end) + "…";
    }

    /**
     * 位次变化：把一个问题的时间序列按时间切成前后两半比较。
     * 负数表示排名数字变大（位次下降），与排名诊断的判定方向一致。
     */
    private Integer deltaOf(List<PromptResponse> collectedNewestFirst) {
        if (collectedNewestFirst.size() < 4) {
            return null;
        }
        int half = collectedNewestFirst.size() / 2;
        List<PromptResponse> newer = collectedNewestFirst.subList(0, half);
        List<PromptResponse> older = collectedNewestFirst.subList(half, collectedNewestFirst.size());
        double newerAvg = averageRank(newer);
        double olderAvg = averageRank(older);
        if (newerAvg <= 0 || olderAvg <= 0) {
            return null;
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
        return new Evidence("品牌知识库", entry.id, entry.title, entry.excerpt, entry.sourceUrl);
    }

    private Evidence questionEvidence(QuestionStat stat) {
        return new Evidence("监测样本", stat.question.id, stat.question.text,
                String.format(Locale.ROOT, "平均排名 %s，提及率 %.1f%%，TOP3 %.1f%%，位次变化 %s。演示回答 %d 条，真实采集回答 %d 条。",
                        stat.avgRank > 0 ? String.format(Locale.ROOT, "%.1f", stat.avgRank) : "暂无",
                        stat.mentionRate, stat.top3Rate,
                        stat.delta == null ? "依据不足" : String.format(Locale.ROOT, "%+d", stat.delta),
                        stat.demoCount, stat.sample - stat.demoCount));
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
