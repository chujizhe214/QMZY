package com.geodemo.repo;

import com.geodemo.domain.Article;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ArticleRepository extends JpaRepository<Article, Long> {
    List<Article> findByBrandIdOrderByIdAsc(Long brandId);
    Optional<Article> findByIdAndBrandId(Long id, Long brandId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select article from Article article where article.id = :id and article.brandId = :brandId")
    Optional<Article> findForUpdate(@Param("id") Long id, @Param("brandId") Long brandId);
}
