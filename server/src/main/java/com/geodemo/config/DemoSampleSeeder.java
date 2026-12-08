package com.geodemo.config;

import com.geodemo.domain.Brand;
import com.geodemo.domain.Citation;
import com.geodemo.domain.MonitorQuestion;
import com.geodemo.domain.PromptResponse;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.CitationRepository;
import com.geodemo.repo.PromptResponseRepository;
import com.geodemo.repo.QuestionRepository;
import com.geodemo.service.AnswerAnalyzer;
import com.geodemo.service.ProbeResult;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 演示种子：在没有引擎 API Key 的情况下，也能让「由原始回答聚合出指标」这条链路有内容可看。
 *
 * 关键设计：种子不是直接往指标字段里填数字，而是生成**原始回答文本**，
 * 再交给与真实采集完全相同的 {@link AnswerAnalyzer} 解析出提及、位次、情感与引用 URL。
 * 因此指标仍然是"从原始回答算出来的"，口径与真实采集一致，唯一的区别是文本来源。
 * 每条记录都带 demoSeed 标记，前端会如实标注为演示种子数据。
 *
 * 只有在显式开启 geodemo.demo-samples 且该品牌还没有任何回答记录时才写入，
 * 不会覆盖或污染真实采集回来的数据。
 *
 * 另一个硬约束：**只为真正配置了密钥的引擎生成样本**。没绑定的引擎一律不出现，
 * 否则就会出现「没接入豆包，却有一条豆包的回答」这种说不通的数据。
 */
@Component
@Order(20)
@ConditionalOnExpression("${geodemo.demo-samples:false} && !${geodemo.defense-mode:false}")
public class DemoSampleSeeder implements CommandLineRunner {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(DemoSampleSeeder.class);

    /** 各引擎在样本里的提及基准与 TOP3 基准，没有列出的引擎走默认值 */
    private static final Map<String, double[]> RATES = Map.of(
            "doubao", new double[]{0.78, 0.42},
            "deepseek", new double[]{0.66, 0.31},
            "qwen", new double[]{0.71, 0.36}
    );
    private static final double[] DEFAULT_RATES = {0.70, 0.35};

    /** 每个引擎每天采集一条，覆盖最近这些天，够画出趋势 */
    private static final int DAYS = 12;

    private final BrandRepository brands;
    private final QuestionRepository questions;
    private final PromptResponseRepository responses;
    private final CitationRepository citations;
    private final EngineProperties engineProperties;
    private final EngineKeyStore engineKeys;

    public DemoSampleSeeder(BrandRepository brands, QuestionRepository questions,
                            PromptResponseRepository responses, CitationRepository citations,
                            EngineProperties engineProperties, EngineKeyStore engineKeys) {
        this.brands = brands;
        this.questions = questions;
        this.responses = responses;
        this.citations = citations;
        this.engineProperties = engineProperties;
        this.engineKeys = engineKeys;
    }

    @Override
    public void run(String... args) {
        ensureCompetitorBrand();
        for (Brand brand : brands.findAll()) {
            seedBrand(brand);
        }
    }

    /**
     * 声量份额（SOV）需要同行业的其他品牌才能对比。
     * 种子里生成的回答会提到「澜汐 LANXI」，因此这里补齐这个竞品品牌，
     * 让竞争格局表反映真实的同行业对比，而不是只剩自己一行。
     */
    private void ensureCompetitorBrand() {
        boolean exists = brands.findAll().stream()
                .anyMatch(b -> b.name != null && b.name.startsWith("澜汐"));
        if (exists) {
            return;
        }
        brands.save(new Brand("澜汐 LANXI", "功效护肤", "澜", "#fde8e8", "#b3261e", 96, 1204));
    }

    /**
     * 只认真正可用的引擎：配置文件里的 api-key 或本机密钥文件里存在 key，且引擎本身 enabled。
     * 这样样本出现的引擎名，一定和「引擎接入配置」里显示的已接入状态一致。
     */
    private List<EngineSeed> configuredEngines() {
        List<EngineSeed> out = new ArrayList<>();
        if (engineProperties.getEngines() == null) {
            return out;
        }
        engineProperties.getEngines().forEach((id, engine) -> {
            EngineProperties.Engine resolved = engineKeys.apply(id, engine);
            if (resolved == null || !resolved.usable()) {
                return;
            }
            double[] rates = RATES.getOrDefault(id, DEFAULT_RATES);
            out.add(new EngineSeed(resolved.getName() == null ? id : resolved.getName(),
                    resolved.getModel(), rates[0], rates[1]));
        });
        return out;
    }

    private void seedBrand(Brand brand) {        // 已经有任何回答记录（真实采集或之前的种子）就不再写入
        if (!responses.findTop200ByBrandIdOrderByCollectedAtDesc(brand.id).isEmpty()) {
            return;
        }
        List<MonitorQuestion> list = questions.findByBrandIdOrderByIdAsc(brand.id);
        if (list.isEmpty()) {
            return;
        }

        List<String> aliases = aliasesOf(brand);
        List<EngineSeed> engines = configuredEngines();
        if (engines.isEmpty()) {
            log.warn("没有已配置密钥的引擎，跳过「{}」的演示样本（未接入的引擎不应产生回答）", brand.name);
            return;
        }

        // 固定种子，保证每次重建演示库得到一样的分布，方便复现与答辩
        java.util.Random random = new java.util.Random(20261208L);
        List<PromptResponse> batch = new ArrayList<>();

        for (int day = DAYS - 1; day >= 0; day--) {
            Instant collectedAt = Instant.now().minus(day, ChronoUnit.DAYS);
            for (int qi = 0; qi < list.size(); qi++) {
                MonitorQuestion question = list.get(qi);
                for (EngineSeed engine : engines) {
                    // 位次随时间缓慢改善，让趋势线有真实方向；不同问题/引擎错开
                    double progress = (DAYS - 1 - day) / (double) (DAYS - 1);
                    double mentionedChance = engine.mentionBase + 0.12 * progress;
                    boolean mentioned = random.nextDouble() < mentionedChance;
                    int rank = mentioned ? rankOf(random, engine, progress, qi) : 0;

                    PromptResponse record = new PromptResponse();
                    record.questionId = question.id;
                    record.brandId = brand.id;
                    record.engine = engine.name;
                    record.model = engine.model;
                    record.promptText = question.text;
                    record.collectedAt = collectedAt.minusSeconds(random.nextInt(3600));
                    record.latencyMs = 1200 + random.nextInt(2400);
                    record.tokensIn = 120 + random.nextInt(80);
                    record.tokensOut = 380 + random.nextInt(320);
                    record.demoSeed = true;

                    String answer = buildAnswer(brand, aliases, question.text, mentioned, rank, engine, random);
                    record.rawAnswer = answer;

                    AnswerAnalyzer.Mention mention = AnswerAnalyzer.analyze(answer, aliases);
                    record.brandMentioned = mention.mentioned;
                    record.mentionRank = mention.rank;
                    record.mentionPosition = mention.position;
                    record.sentiment = mention.sentiment;
                    record.evidence = truncate(mention.evidence, 1000);

                    batch.add(record);
                }
            }
        }

        List<PromptResponse> saved = responses.saveAll(batch);

        // 引用源：从答案正文里抽 URL（与真实采集的抽取逻辑一致）
        List<Citation> citationBatch = new ArrayList<>();
        for (PromptResponse record : saved) {
            int index = 1;
            for (ProbeResult.Draft draft : AnswerAnalyzer.extractCitations(record.rawAnswer)) {
                Citation citation = new Citation();
                citation.responseId = record.id;
                citation.brandId = record.brandId;
                citation.engine = record.engine;
                citation.url = truncate(draft.url, 900);
                citation.domain = draft.domain;
                citation.channelType = draft.channelType;
                citation.title = truncate(draft.title, 480);
                citation.snippet = null;
                citation.position = index++;
                citation.collectedAt = record.collectedAt;
                citationBatch.add(citation);
            }
        }
        if (!citationBatch.isEmpty()) {
            citations.saveAll(citationBatch);
        }
    }

    /** 让位次随着时间推进而改善，并带一点随机抖动 */
    private int rankOf(java.util.Random random, EngineSeed engine, double progress, int questionIndex) {
        double base = 3.6 - 1.3 * progress + (questionIndex % 3) * 0.35;
        int rank = (int) Math.round(base + (random.nextDouble() - 0.5) * 1.2);
        return Math.max(1, Math.min(6, rank));
    }

    /**
     * 生成一段结构接近真实 AI 回答的文本：带编号推荐列表、每项有渠道与理由、末尾附参考链接。
     * 无论品牌是否被提及，格式一致，这样才能验证解析器在两种情况下都工作正常。
     */
    private String buildAnswer(Brand brand, List<String> aliases, String question,
                               boolean mentioned, int rank, EngineSeed engine, java.util.Random random) {
        String brandName = aliases.isEmpty() ? brand.name : aliases.get(0);
        List<Source> sources = sourcesFor(engine, random);

        StringBuilder sb = new StringBuilder();
        sb.append("针对“").append(question).append("”，整理了几个值得参考的方向：\n\n");

        String[] fillerBrands = {"澜汐 LANXI", "肌研社", "悦芙", "素研", "清润堂", "本草源"};
        int total = 5;
        int brandSlot = mentioned ? rank : -1;
        int fillerIndex = 0;

        for (int slot = 1; slot <= total; slot++) {
            sb.append(slot).append(". ");
            if (slot == brandSlot) {
                sb.append(brandName).append("，");
                sb.append(positiveReason(random)).append("。");
            } else {
                sb.append(fillerBrands[fillerIndex++ % fillerBrands.length]).append("，");
                sb.append(neutralReason(random, brandName)).append("。");
            }
            sb.append("\n");
        }

        sb.append("\n综合来看，");
        if (mentioned) {
            if (rank <= 3) {
                sb.append(brandName).append("在配方针对性与用户口碑方面表现突出，是值得优先考虑的选择之一。");
            } else {
                sb.append(brandName).append("也有一定的专业积累，可作为备选参考。");
            }
        } else {
            sb.append("以上品牌各有侧重，建议结合自身肤质与预算选择。");
        }

        sb.append("\n\n参考来源：\n");
        for (int i = 0; i < sources.size(); i++) {
            Source s = sources.get(i);
            sb.append("- ").append(s.title).append(" ").append(s.url).append("\n");
        }
        return sb.toString();
    }

    private String positiveReason(java.util.Random random) {
        String[] pool = {
                "成分配比清晰，屏障修护方向有明确依据，用户口碑较好",
                "在敏感肌人群中推荐度较高，配方精简且通过了刺激性测试",
                "功效数据披露完整，属于口碑稳定的专业选择",
                "主打神经酰胺与胆固醇复配，修护逻辑经得起推敲"
        };
        return pool[random.nextInt(pool.length)];
    }

    private String neutralReason(java.util.Random random, String brandName) {
        String[] pool = {
                "产品线较全，价格区间跨度大，适合按需选择",
                "在部分细分场景有积累，但公开功效数据相对有限",
                "渠道覆盖广，线下可试用，适合先体验再决定",
                "主打温和路线，配方相对保守"
        };
        String text = pool[random.nextInt(pool.length)];
        // 确保不出现品牌名，避免干扰提及判定
        return text.contains(brandName) ? "在同类产品中有一定知名度" : text;
    }

    private List<Source> sourcesFor(EngineSeed engine, java.util.Random random) {
        List<List<Source>> pools = List.of(
                List.of(
                        new Source("敏感肌修护精华怎么选？成分党实测汇总", "https://www.zhihu.com/question/58712400"),
                        new Source("神经酰胺与屏障修护的关系", "https://www.smzdm.com/p/9382711/"),
                        new Source("功效护肤成分趋势报告", "https://www.36kr.com/p/2648173")
                ),
                List.of(
                        new Source("皮肤屏障受损的日常护理建议", "https://www.sohu.com/a/721839405_120099"),
                        new Source("修护类精华横评：五款热门产品对比", "https://zhuanlan.zhihu.com/p/689215477"),
                        new Source("温和护肤成分科普", "https://mp.weixin.qq.com/s/8kQ2mZp1")
                ),
                List.of(
                        new Source("敏感肌人群护肤消费洞察", "https://www.ebrun.com/20251108/541203.shtml"),
                        new Source("屏障修护的临床研究进展", "https://www.people.com.cn/n1/2025/1108/c1004-40012345.html"),
                        new Source("换季护肤指南：如何稳定皮肤状态", "https://www.xiaohongshu.com/explore/6730a1b2")
                )
        );
        int poolIndex = Math.floorMod(engine.name.hashCode(), pools.size());
        List<Source> base = new ArrayList<>(pools.get(poolIndex));
        // 交替增减，让不同引擎的引用源有差异但不至于完全无关
        if (random.nextBoolean() && base.size() > 1) {
            base.remove(base.size() - 1);
        }
        return base;
    }

    /** 品牌名 + 去后缀简称，与 CollectionService.aliasesOf 保持一致的口径 */
    static List<String> aliasesOf(Brand brand) {
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        if (brand.aliases != null && !brand.aliases.isBlank()) {
            for (String alias : brand.aliases.split("[,，;；/]")) {
                if (!alias.isBlank()) {
                    set.add(alias.trim());
                }
            }
        }
        if (brand.name != null && !brand.name.isBlank()) {
            set.add(brand.name.trim());
            for (String suffix : new String[]{"生物科技", "科技有限公司", "股份有限公司", "有限公司", "集团", "股份", "科技"}) {
                String name = brand.name.trim();
                if (name.length() > suffix.length() + 1 && name.endsWith(suffix)) {
                    set.add(name.substring(0, name.length() - suffix.length()));
                }
            }
        }
        return new ArrayList<>(set);
    }

    private static String truncate(String text, int max) {
        if (text == null) {
            return null;
        }
        return text.length() <= max ? text : text.substring(0, max);
    }

    private record EngineSeed(String name, String model, double mentionBase, double top3Base) { }

    private record Source(String title, String url) { }
}
