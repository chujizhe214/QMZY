package com.geodemo.repo;

import com.geodemo.domain.WorkspaceAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<WorkspaceAccount, Long> {
    Optional<WorkspaceAccount> findByUsername(String username);
}
