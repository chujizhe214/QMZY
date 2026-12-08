package com.geodemo.repo;

import com.geodemo.domain.AgentLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgentLogRepository extends JpaRepository<AgentLog, Long> {
    List<AgentLog> findTop20ByAccountIdAndBrandIdOrderByIdDesc(Long accountId, Long brandId);
    Optional<AgentLog> findByIdAndAccountIdAndBrandId(Long id, Long accountId, Long brandId);
    Optional<AgentLog> findByIdAndBrandId(Long id, Long brandId);
}
