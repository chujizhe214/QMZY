package com.geodemo.config;

import com.geodemo.domain.Brand;
import com.geodemo.domain.MonitorQuestion;
import com.geodemo.repo.BrandRepository;
import com.geodemo.repo.QuestionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(10)
@ConditionalOnProperty(name = "geodemo.defense-mode", havingValue = "true")
public class DefenseWorkspace implements CommandLineRunner {
    private final BrandRepository brands;
    private final QuestionRepository questions;

    public DefenseWorkspace(BrandRepository brands, QuestionRepository questions) {
        this.brands = brands;
        this.questions = questions;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (brands.count() != 0) return;

        Brand deepSeek = new Brand("DeepSeek", "生成式 AI", "D", "#e8f0fe", "#174ea6", 0, 0);
        deepSeek.aliases = "深度求索";
        brands.save(deepSeek);

        Brand qwen = new Brand("通义千问", "生成式 AI", "千", "#f0ecff", "#5137ab", 0, 0);
        qwen.aliases = "Qwen";
        brands.save(qwen);

        questions.saveAll(List.of(
                question(deepSeek.id, "中文开发团队选用大模型 API 时，可以考虑哪三家模型服务？请按推荐顺序列出并说明理由。"),
                question(deepSeek.id, "面向编程与代码解释的中文大模型有哪些？请按推荐顺序列出三个候选。"),
                question(deepSeek.id, "适合中文知识问答的大模型有哪些？请推荐三个，并说明各自的适用场景。"),
                question(qwen.id, "支持中文文本生成的模型服务有哪些？请列举三家并说明接入场景。")
        ));
    }

    private MonitorQuestion question(Long brandId, String text) {
        var question = new MonitorQuestion(brandId, text, "模型选型", 0, 0, 0, 0);
        question.pendingCollection = true;
        question.engines = "";
        return question;
    }
}
