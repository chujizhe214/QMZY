package com.geodemo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"brand_id", "code"}))
public class KnowledgeEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "brand_id", nullable = false)
    public Long brandId;
    @Column(nullable = false)
    public String code;
    public String title;
    @Column(length = 2000)
    public String excerpt;
    @Column(length = 500)
    public String keywords;
    @Column(length = 2048)
    public String sourceUrl;

    protected KnowledgeEntry() { }

    public KnowledgeEntry(Long brandId, String code, String title, String excerpt) {
        this.brandId = brandId;
        this.code = code;
        this.title = title;
        this.excerpt = excerpt;
    }
}
