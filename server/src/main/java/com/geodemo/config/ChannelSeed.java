package com.geodemo.config;

import com.geodemo.domain.Channel;
import com.geodemo.repo.ChannelRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 渠道目录种子。
 *
 * 渠道与品牌无关，是全平台共用的资源目录，所以单独抽出来：
 * SeedData 只在非答辩模式运行（@ConditionalOnProperty defense-mode=false），
 * 答辩模式下若没有这一环，渠道表会是空的 ——「精准发稿」没有渠道可选，
 * 监测→写作→发稿→归因的闭环就断在这里。
 *
 * 目录里的引用次数与单价是样例值，用于演示渠道比较与预算测算，
 * 不代表真实媒体报价。
 */
@Component
@Order(11)
public class ChannelSeed implements CommandLineRunner {

    private final ChannelRepository channels;

    public ChannelSeed(ChannelRepository channels) {
        this.channels = channels;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (channels.count() > 0) {
            return;
        }
        channels.saveAll(List.of(
                new Channel("机器之心", "技术媒体", "机", 412, "94%", 680, true, "DeepSeek,通义千问,豆包"),
                new Channel("量子位", "技术媒体", "量", 356, "92%", 560, true, "DeepSeek,豆包,元宝"),
                new Channel("InfoQ 中文站", "开发者社区", "I", 298, "90%", 480, true, "DeepSeek,通义千问"),
                new Channel("掘金", "开发者社区", "掘", 264, "88%", 380, true, "DeepSeek,豆包"),
                new Channel("CSDN 技术博客", "开发者社区", "C", 231, "86%", 320, false, "DeepSeek,通义千问,豆包"),
                new Channel("开源中国", "开源社区", "开", 187, "83%", 260, false, "通义千问,豆包"),
                new Channel("虎嗅网", "综合媒体", "虎", 143, "80%", 520, false, "DeepSeek,元宝")
        ));
    }
}
