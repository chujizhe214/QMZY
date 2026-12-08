package com.geodemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 回答中出现的引用源。来源有两种：
 * 1. 引擎自带的联网检索结果（通义千问 enable_search 返回的 search_info）
 * 2. 从回答正文里抽取到的 URL
 */
@Entity
@Table(name = "citation")
public class Citation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long responseId;
    public Long brandId;
    /** 归属引擎，冗余存储以避免每次联表 */
    public String engine;

    public String url;
    public String domain;
    /** 渠道类型：官方网媒 / 综合门户 / 问答社区 / 行业媒体 / 垂直媒体 / 自媒体 / 其他 */
    public String channelType = "其他";
    @Column(length = 500)
    public String title;
    @Column(columnDefinition = "text")
    public String snippet;
    /** 在回答中的出现次序，从 1 开始 */
    public Integer position = 1;

    public Instant collectedAt = Instant.now();
}
