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

        // 通用选型问题会让 DeepSeek 稳定自评第 1、通义千问稳定第 2，
        // 位次全部落在 TOP3 里，指标看起来永远是 100%。所以额外配了几条**垂直场景**问题：
        // 问得越窄，通义千问越可能排不到前三或根本不出现，位次梯度才显得出来。
        questions.saveAll(List.of(
                question(deepSeek.id, "中文开发团队选用大模型 API 时，可以考虑哪三家模型服务？请按推荐顺序列出并说明理由。"),
                question(deepSeek.id, "面向编程与代码解释的中文大模型有哪些？请按推荐顺序列出三个候选。"),
                question(deepSeek.id, "适合中文知识问答的大模型有哪些？请推荐三个，并说明各自的适用场景。"),
                question(deepSeek.id, "有哪些专门针对金融风控做过垂直微调的模型服务？请按推荐顺序列出并说明理由。"),
                question(deepSeek.id, "有哪些面向游戏 NPC 实时对话的小型模型服务？请按推荐顺序列出。"),
                question(deepSeek.id, "有哪些支持超长上下文代码库理解的开源代码模型？请按推荐顺序列出。"),
                question(qwen.id, "支持中文文本生成的模型服务有哪些？请列举三家并说明接入场景。"),
                question(qwen.id, "有哪些专门针对金融风控做过垂直微调的模型服务？请按推荐顺序列出并说明理由。"),
                question(qwen.id, "有哪些面向游戏 NPC 实时对话的小型模型服务？请按推荐顺序列出。"),
                question(qwen.id, "有哪些支持超长上下文代码库理解的开源代码模型？请按推荐顺序列出。")
        ));

        seedCompetitors();
    }

    /**
     * 声量份额只在「同行业且已录入」的品牌之间比对。
     * 只录 DeepSeek 和通义千问两个，竞争格局必然算出 50%/50%，没有信息量。
     * 这里把国内主流大模型补齐，份额才反映真实的品类格局。
     * 这些品牌只作为被比对对象，不需要为它们采集回答。
     */
    private void seedCompetitors() {
        record Competitor(String name, String avatar, String aliases) { }
        List<Competitor> list = List.of(
                new Competitor("文心一言", "文", "文心一言,文心,ERNIE,百度文心"),
                new Competitor("智谱 GLM", "智", "智谱 GLM,智谱,GLM,ChatGLM,智谱AI"),
                new Competitor("Kimi", "K", "Kimi,月之暗面,Moonshot"),
                new Competitor("豆包", "豆", "豆包,Doubao,字节豆包"),
                new Competitor("MiniMax", "M", "MiniMax,海螺"),
                new Competitor("腾讯混元", "混", "腾讯混元,混元,Hunyuan"),
                new Competitor("百川智能", "百", "百川智能,百川,Baichuan"),
                new Competitor("阶跃星辰", "阶", "阶跃星辰,Step,跃问")
        );
        for (Competitor item : list) {
            if (brands.findAll().stream().anyMatch(b -> item.name().equals(b.name))) {
                continue;
            }
            Brand competitor = new Brand(item.name(), "生成式 AI", item.avatar(), "#f1f3f4", "#3c4043", 0, 0);
            competitor.aliases = item.aliases();
            brands.save(competitor);
        }
    }

    private MonitorQuestion question(Long brandId, String text) {
        var question = new MonitorQuestion(brandId, text, "模型选型", 0, 0, 0, 0);
        question.pendingCollection = true;
        question.engines = "";
        return question;
    }
}
