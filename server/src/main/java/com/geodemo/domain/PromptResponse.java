package com.geodemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 一次真实采集的原始回答快照。
 * 所有指标都由这张表聚合得出，不再单独存储算好的比率。
 */
@Entity
@Table(name = "prompt_response")
public class PromptResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long questionId;
    public Long brandId;
    /** 引擎标识：doubao / deepseek / qwen / wenxin / yuanbao */
    public String engine;
    /** 实际调用的模型名，例如 deepseek-chat */
    public String model;

    @Column(length = 500)
    public String promptText;

    @Column(columnDefinition = "text")
    public String rawAnswer;

    /** 回答中是否出现本品牌（含别名） */
    public Boolean brandMentioned = Boolean.FALSE;
    /** 推荐位次，1 为第一个被推荐；0 表示未提及 */
    public Integer mentionRank = 0;
    /** 品牌名首字符在原文中的偏移，便于定位原文证据 */
    public Integer mentionPosition = -1;
    /** positive / neutral / negative */
    public String sentiment = "neutral";
    /** 命中品牌的那一句原文，用于溯源展示 */
    @Column(columnDefinition = "text")
    public String evidence;

    public Integer latencyMs = 0;
    public Integer tokensIn = 0;
    public Integer tokensOut = 0;
    /** 采集失败时记录原因，rawAnswer 为空 */
    @Column(length = 500)
    public String errorMessage;

    public Instant collectedAt = Instant.now();

    /**
     * 是否由演示种子生成。
     * 演示种子仍然是完整走一遍 AnswerAnalyzer 的真实文本解析，
     * 指标聚合口径与真实采集完全一致；标记出来只为在前端如实区分来源。
     */
    public boolean demoSeed = false;

    public boolean succeeded() {
        return errorMessage == null && rawAnswer != null;
    }

    public boolean mentioned() {
        return Boolean.TRUE.equals(brandMentioned);
    }
}
