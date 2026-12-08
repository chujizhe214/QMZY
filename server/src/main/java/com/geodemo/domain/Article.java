package com.geodemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "article")
public class Article {

    public static final String APPROVED = "已通过";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public Long brandId;

    public String title;
    public String status;

    @Column(name = "updated_at")
    public String updatedAt;

    @Column(length = 8000)
    public String content;
    public String contentFormat;
    public String createdBy;
    public Long agentLogId;
    public Instant submittedAt;
    public Instant reviewedAt;
    public String reviewedBy;

    @Column(length = 500)
    public String reviewNote;

    public Article() {
    }

    public Article(Long brandId, String title, String status, String updatedAt, String content) {
        this.brandId = brandId;
        this.title = title;
        this.status = status;
        this.updatedAt = updatedAt;
        this.content = content;
    }
}
