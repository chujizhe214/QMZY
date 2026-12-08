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
        }
    }
}
