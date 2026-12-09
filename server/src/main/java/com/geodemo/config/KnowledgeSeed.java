package com.geodemo.config;

import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.KnowledgeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(15)
public class KnowledgeSeed implements CommandLineRunner {
    private final BrandRepository brands;
    private final KnowledgeRepository knowledge;

    public KnowledgeSeed(BrandRepository brands, KnowledgeRepository knowledge) {
        this.brands = brands;
        this.knowledge = knowledge;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (var brand : brands.findAll()) {
            knowledge.seed(brand.id, "METRICS", "监测指标说明",
                    "提及率是提到品牌的回答数除以成功入库的回答总数。TOP3 推荐率是品牌进入前三推荐位的回答数除以成功入库的回答总数。",
                    "提及率,品牌提及,TOP3,前三推荐,推荐率,指标口径");
            knowledge.seed(brand.id, "RANK", "平均排名与位次变化",
                    "平均排名只计算有明确推荐位次的回答，数字越小越靠前。比较位次变化时按时间将成功回答分成前后两段，需要至少四条回答且每段都有可识别的排名。",
                    "平均排名,平均位次,位次变化,排名变化,排名怎么看");
            knowledge.seed(brand.id, "WRITING", "循证写作规范",
                    "开头直接回答问题，明确数据口径、时间范围和适用边界。引用本工作台样本时注明数据性质，产品或效果结论须由已授权资料支持。",
                    "循证写作,循证初稿,引用证据,稿件规范");
            knowledge.seed(brand.id, "CHANNELS", "渠道筛选规则",
                    "先查看库内引用次数，再核对适配引擎和参考单价。样例引用量用于演示比较，预计费用以选定渠道的单价合计计算。",
                    "渠道筛选,渠道选择,怎么选渠道,挑选渠道,渠道预算,参考单价");
            knowledge.seed(brand.id, "REVIEW", "稿件审核流程",
                    "编辑保存正文并送审。运营在待审核状态下通过或退回，退回时填写审核意见。审核通过后，运营须核对稿件、渠道和费用，再确认创建内部工单。",
                    "审核流程,送审流程,提交审核,审核退回,退回原因");
            knowledge.seed(brand.id, "GEO", "GEO 与 AI 可见性",
                    "GEO 是生成式引擎优化。工作台用一组业务问题跟踪品牌在 AI 回答中的提及、推荐位次和引用，然后围绕缺口补充关键词、信源和内容，并用相同问题复测。",
                    "GEO,生成式引擎优化,AI可见性,AI可见度,品牌可见性,品牌可见度");
            knowledge.seed(brand.id, "COLLECTION", "监测采集与样本来源",
                    "监测指标由成功入库的回答计算。演示样本来自本地种子，真实采集来自已配置的引擎 API。待采集表示当前问题没有成功入库的回答，可在中立监测检查采集状态。",
                    "监测采集,待采集,演示样本,样本来源,采集失败,原始回答,数据来源");
            knowledge.seed(brand.id, "SOURCES", "引用信源怎么看",
                    "引用记录来自引擎返回的信源或回答正文中的链接。可核对对应回答、域名和原文链接。引用次数反映该批样本中链接被记录的频率，内容是否可靠需要回看原文。",
                    "引用信源,引用来源,信源追踪,引用次数,引用链接,信源怎么看");
            knowledge.seed(brand.id, "OPTIMIZE", "GEO 优化与复测方法",
                    "关键词补齐时先覆盖低提及或排名下滑的问题。信源强化时核对原始回答和链接，把授权资料纳入证据。内容调整时先给结论，再补问答和引用。用同一问题、同一引擎复测，记录前后指标。",
                    "GEO优化,复测,优化方法,关键词补齐,信源强化,内容调整");
            knowledge.seed(brand.id, "PUBLISH", "发布工单流程",
                    "运营选择审核通过的稿件和渠道，核对预计费用后确认创建内部工单。发布完成后登记外部链接。取消内部工单时需填写原因，费用以有效工单汇总为准。",
                    "发布工单流程,发稿流程,内部工单,发布登记,费用确认");
            if ("DeepSeek".equals(brand.name)) {
                knowledge.seed(brand.id, "OFFICIAL_API", "DeepSeek API 接入方式",
                        "DeepSeek 官方快速开始提供 OpenAI 兼容的 API 接入方式。基础地址为 https://api.deepseek.com，使用 API Key 鉴权。工作台的原始回答记录采集时间、引擎和请求的模型标识。",
                        "API 接入,API 兼容,OpenAI 兼容,接入格式,API 地址,API 鉴权",
                        "https://api-docs.deepseek.com/");
            }
            seedProduct(brand);
            seedCompliance(brand);
            seedSources(brand);
            seedEntities(brand);
            seedAssets(brand);
        }
    }

    /**
     * 产品资料库：只登记能被官方页面核对的事实与「口径出处」，
     * 不写死会随版本变化的具体参数（上下文长度、单价），避免演示时被问住。
     */
    private void seedProduct(com.geodemo.domain.Brand brand) {
        knowledge.seed(brand.id, "PRODUCT-API", "API 产品线与接入形态",
                "对外提供 OpenAI 兼容的 HTTP 接口，以 API Key 鉴权，按调用消耗的输入、输出 token 计费。"
                        + "接入信息以官方文档为准，稿件引用时应写明文档地址与实际查询日期。",
                "产品,API,接入形态,接口,OpenAI 兼容,计费方式");
        knowledge.seed(brand.id, "PRODUCT-MODEL", "模型标识与版本命名",
                "同一服务下存在多个模型标识（如对话类与推理类分别命名），不同标识的能力与计费不同。"
                        + "本工作台在原始回答里记录实际请求的模型标识，指标只对同一标识内的样本进行比较。",
                "模型,模型标识,版本,模型版本,对话模型,推理模型");
        knowledge.seed(brand.id, "PRODUCT-SPEC", "上下文与输出长度口径",
                "上下文窗口和最大输出长度随模型版本调整，且不同标识不一致。"
                        + "引用这些参数时必须同时给出版本与查询日期，不能使用未标注出处的二手数字。",
                "上下文,上下文长度,窗口,最大输出,token 上限,规格");
        knowledge.seed(brand.id, "PRODUCT-PRICING", "计费规则与价格口径",
                "按输入 token 与输出 token 分别计价，是否存在缓存命中价、批量折扣以官方定价页为准。"
                        + "对外材料涉及价格时须附官方定价页链接与抓取日期，不做「最便宜」之类的比较性结论。",
                "价格,定价,单价,计费,token 计费,成本,报价");
        knowledge.seed(brand.id, "PRODUCT-SCENE", "典型使用场景与不适用场景",
                "常见场景包括中文问答、代码生成与解释、长文摘要与结构化抽取。"
                        + "涉及医疗诊断、投资收益、法律意见等高风险决策时，不能作为唯一依据，须由持证专业人员复核。",
                "场景,适用场景,用在哪,不适用,限制,边界,风险");
    }

    /**
     * 合规与禁用词库：既是资料库内容，也是智能体拦截对外表述的依据。
     */
    private void seedCompliance(com.geodemo.domain.Brand brand) {
        knowledge.seed(brand.id, "COMPLIANCE-ABSOLUTE", "绝对化用语禁用清单",
                "对外内容不得使用：最强、最好、第一、唯一、顶级、国家级、世界领先、100% 准确、永久免费、零缺陷。"
                        + "此类表述违反广告法关于绝对化用语的规定，也会被 AI 引擎判定为营销噪声而降低采信。",
                "违禁词,禁用词,绝对化,最强,第一,唯一,顶级,100%,广告法");
        knowledge.seed(brand.id, "COMPLIANCE-EFFECT", "效果承诺禁用清单",
                "不得承诺「排名必进前三」「提及率提升 X%」「保证被 AI 推荐」。"
                        + "只能陈述已发生样本的事实与口径（样本量、时间窗口、引擎），效果预期须标注为假设并说明验证方法。",
                "效果承诺,保证,必进,提升多少,排名承诺,收益承诺");
        knowledge.seed(brand.id, "COMPLIANCE-SENSITIVE", "敏感与高风险行业表述",
                "涉及医疗、金融、法律、教育的表述不得作出诊断、疗效、收益或录取承诺。"
                        + "此类内容须由对应资质人员复核后才能对外发布。",
                "医疗,疗效,治愈,金融,收益,保本,法律意见,教育承诺,敏感");
        knowledge.seed(brand.id, "COMPLIANCE-DATA", "数据引用规范",
                "引用监测数字必须同时说明：样本量、时间窗口、所用引擎、数据性质（真实采集或演示样本）。"
                        + "样本量少于三条时不得给出百分比结论，只能陈述「该批样本中提及 N 条」。",
                "数据引用,样本量,样本太小,口径,时间窗口,演示样本,真实采集");
        knowledge.seed(brand.id, "COMPLIANCE-DISCLOSE", "披露与免责要求",
                "对外材料须披露数据来源与统计方法，并说明「AI 回答存在随机性，单次快照不代表长期表现」。"
                        + "引用第三方资料须保留原始链接与抓取日期。",
                "披露,免责,数据来源,统计方法,随机性,第三方引用");
    }

    /** 授权来源库：只登记可公开访问、可核对的来源，附原始链接。 */
    private void seedSources(com.geodemo.domain.Brand brand) {
        knowledge.seed(brand.id, "SOURCE-OFFICIAL-DOCS", "官方产品文档（可引用）",
                "引擎官方文档是产品能力、接入方式与计费口径的第一来源。"
                        + "引用时保留文档地址与访问日期，不转述未在文档中出现的参数。",
                "官方文档,文档,接入文档,可引用来源",
                "https://api-docs.deepseek.com/");
        knowledge.seed(brand.id, "SOURCE-CAC", "生成式人工智能服务管理暂行办法",
                "国家网信办等七部门发布，2023 年 8 月 15 日施行。"
                        + "要求生成式 AI 服务提供者对生成内容负责、标注来源、不得生成虚假信息。",
                "监管,法规,网信办,生成式人工智能,管理办法,合规依据",
                "https://www.cac.gov.cn/2023-07/13/c_1690898327029107.htm");
        knowledge.seed(brand.id, "SOURCE-ADLAW", "广告法关于绝对化用语的规定",
                "《中华人民共和国广告法》第九条规定广告不得使用「国家级」「最高级」「最佳」等用语。"
                        + "这是禁用词清单的法律依据。",
                "广告法,第九条,绝对化用语,法律依据",
                "https://www.gov.cn/zhengce/2015-04/25/content_2853643.htm");
        knowledge.seed(brand.id, "SOURCE-GEO-PAPER", "GEO 学术定义来源",
                "Aggarwal 等人在 KDD 2024 提出 Generative Engine Optimization，"
                        + "定义为一组提升内容在生成式引擎回答中被引用与呈现概率的方法。"
                        + "本平台的指标口径与该定义对齐：看提及、推荐位次与引用。",
                "GEO,论文,学术,定义,Generative Engine Optimization,KDD",
                "https://arxiv.org/abs/2311.09735");
    }

    /** 品牌实体与别名：声量统计按这里的别名做归一，避免同一实体被拆成多个名字。 */
    private void seedEntities(com.geodemo.domain.Brand brand) {
        String own = brand.aliases == null || brand.aliases.isBlank()
                ? brand.name : brand.name + "," + brand.aliases;
        knowledge.seed(brand.id, "ENTITY-SELF", "本品实体与别名",
                "本品在 AI 回答中可能出现的写法：" + own + "。"
                        + "声量份额统计会把这些写法合并计数，避免同一实体被拆散。新增别名后需重新计算份额。",
                "别名,实体,归一,简称,英文名,写法");
        knowledge.seed(brand.id, "ENTITY-RIVALS", "同品类竞品实体",
                "竞品实体同样按「品牌名 + 别名」匹配。"
                        + "竞品集由运营在「品牌竞争格局」卡片维护，只作为被比对对象，不为其采集回答。",
                "竞品,竞争对手,同类品牌,竞品集,对比对象");
        knowledge.seed(brand.id, "ENTITY-RULE", "实体归一规则",
                "中英文名、产品代号、平台名视为同一实体；不同产品线若单独计数须在竞品集中单列。"
                        + "归一规则变更后应重算历史份额，否则新旧数字不可比。",
                "归一规则,合并计数,同名,口径一致,重算");
    }

    /** 素材资产库：登记可对外使用的素材及其授权范围，避免误用未授权图片。 */
    private void seedAssets(com.geodemo.domain.Brand brand) {
        knowledge.seed(brand.id, "ASSET-LOGO", "品牌标识使用规范",
                "品牌标识按官方品牌规范使用，不得拉伸、改色或与第三方标识组合。"
                        + "对外稿件中的标识须使用官方提供的矢量文件。",
                "logo,标识,品牌标识,素材,使用规范,授权");
        knowledge.seed(brand.id, "ASSET-SCREENSHOT", "产品截图与界面素材",
                "界面截图可对外使用，但凡包含密钥、账号、内网地址的区域必须打码。"
                        + "截图须标注产品版本与截取日期，避免与当前界面不符。",
                "截图,界面,产品图,打码,版本,截取日期");
        knowledge.seed(brand.id, "ASSET-DATA-CHART", "数据图表素材",
                "对外图表只能使用本工作台导出的真实采集数据，并标注样本量与时间窗口。"
                        + "不得使用演示样本制作对外图表，也不得对趋势做插值或平滑处理。",
                "图表,数据图,可视化,样本量,不得插值,对外素材");
    }
}
