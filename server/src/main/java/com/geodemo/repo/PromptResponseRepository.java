package com.geodemo.repo;

import com.geodemo.domain.PromptResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface PromptResponseRepository extends JpaRepository<PromptResponse, Long> {

    List<PromptResponse> findByBrandIdOrderByCollectedAtDesc(Long brandId);

    List<PromptResponse> findByBrandIdAndCollectedAtAfterOrderByCollectedAtAsc(Long brandId, Instant after);

    List<PromptResponse> findByBrandIdAndEngineAndCollectedAtAfterOrderByCollectedAtAsc(
            Long brandId, String engine, Instant after);

    List<PromptResponse> findByQuestionIdOrderByCollectedAtDesc(Long questionId);

    List<PromptResponse> findTop200ByBrandIdOrderByCollectedAtDesc(Long brandId);

    List<PromptResponse> findByBrandIdAndQuestionIdOrderByCollectedAtDesc(Long brandId, Long questionId, Pageable page);

    long countByBrandId(Long brandId);

    List<PromptResponse> findByDemoSeedTrue();

    List<PromptResponse> findByBrandIdAndDemoSeedTrue(Long brandId);

    long countByDemoSeedTrue();
}
