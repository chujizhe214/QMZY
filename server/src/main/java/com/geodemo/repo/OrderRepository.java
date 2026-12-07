package com.geodemo.repo;

import com.geodemo.domain.PublishOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<PublishOrder, Long> {
    List<PublishOrder> findByBrandIdOrderByIdDesc(Long brandId);

    boolean existsByArticleIdAndChannelIdInAndStatusNot(Long articleId, Collection<Long> channelIds, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PublishOrder o where o.id = :id and o.brandId = :brandId")
    Optional<PublishOrder> findForUpdate(@Param("id") Long id, @Param("brandId") Long brandId);
}
