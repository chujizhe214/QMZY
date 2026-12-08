package com.geodemo.repo;

import com.geodemo.domain.KnowledgeEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface KnowledgeRepository extends JpaRepository<KnowledgeEntry, Long> {
    Optional<KnowledgeEntry> findByBrandIdAndCode(Long brandId, String code);

    List<KnowledgeEntry> findByBrandIdOrderByIdAsc(Long brandId);

    @Modifying
    @Query(value = """
            INSERT INTO knowledge_entry (brand_id, code, title, excerpt, keywords, source_url)
            VALUES (:brandId, :code, :title, :excerpt, :keywords, :sourceUrl)
            ON CONFLICT (brand_id, code) DO UPDATE SET
                keywords = COALESCE(knowledge_entry.keywords, EXCLUDED.keywords),
                source_url = COALESCE(knowledge_entry.source_url, EXCLUDED.source_url)
            WHERE knowledge_entry.keywords IS NULL
                OR (knowledge_entry.source_url IS NULL AND EXCLUDED.source_url IS NOT NULL)
            """, nativeQuery = true)
    void seed(Long brandId, String code, String title, String excerpt, String keywords, String sourceUrl);

    default void seed(Long brandId, String code, String title, String excerpt, String keywords) {
        seed(brandId, code, title, excerpt, keywords, null);
    }
}
