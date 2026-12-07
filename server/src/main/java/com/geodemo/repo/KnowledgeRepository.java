package com.geodemo.repo;

import com.geodemo.domain.KnowledgeEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface KnowledgeRepository extends JpaRepository<KnowledgeEntry, Long> {
    Optional<KnowledgeEntry> findByBrandIdAndCode(Long brandId, String code);
}
