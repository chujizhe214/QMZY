package com.geodemo.repo;

import com.geodemo.domain.Citation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface CitationRepository extends JpaRepository<Citation, Long> {

    List<Citation> findByResponseId(Long responseId);

    List<Citation> findByBrandIdAndCollectedAtAfter(Long brandId, Instant after);

    List<Citation> findByBrandIdOrderByCollectedAtDesc(Long brandId);

    long countByBrandId(Long brandId);
}
