package com.geodemo.repo;

import com.geodemo.domain.Brand;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BrandRepository extends JpaRepository<Brand, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select brand from Brand brand where brand.id = :id")
    Optional<Brand> findForUpdate(@Param("id") Long id);
}
