package com.geodemo.repo;

import com.geodemo.domain.CreditLedger;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditLedgerRepository extends JpaRepository<CreditLedger, Long> {

    List<CreditLedger> findTop30ByAccountIdOrderByIdDesc(Long accountId);

    List<CreditLedger> findTop50ByAccountIdOrderByIdDesc(Long accountId);
}
