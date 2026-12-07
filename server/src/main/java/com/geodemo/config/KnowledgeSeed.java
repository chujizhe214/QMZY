package com.geodemo.config;

import com.geodemo.domain.KnowledgeEntry;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.KnowledgeRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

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
    public void run(String... args) {
        for (var brand : brands.findAll()) {
            add(brand.id, "METRICS", "监测指标说明",
                    "提及率表示监控答案中出现该品牌的比例；TOP3 推荐率表示进入前三推荐位的比例。待采集问题没有指标。本期演示样本不能说明线上实际表现。");
            add(brand.id, "WRITING", "循证写作规范",
                    "开头直接回答问题，明确数据口径、时间范围和适用边界。引用本工作台样本时注明数据性质，产品或效果结论须由已授权资料支持。");
            add(brand.id, "CHANNELS", "渠道筛选规则",
                    "先查看库内引用次数，再核对适配引擎和参考单价。样例引用量用于演示比较，预计费用以选定渠道的单价合计计算。");
            add(brand.id, "REVIEW", "稿件审核流程",
                    "编辑保存正文并送审。运营在待审核状态下通过或退回，退回时填写审核意见。审核通过后，运营须核对稿件、渠道和费用，再确认创建内部工单。");
        }
    }

    private void add(Long brandId, String code, String title, String excerpt) {
        if (knowledge.findByBrandIdAndCode(brandId, code).isEmpty()) {
            knowledge.save(new KnowledgeEntry(brandId, code, title, excerpt));
        }
    }
}
