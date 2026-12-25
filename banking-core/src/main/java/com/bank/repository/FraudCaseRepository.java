package com.bank.repository;

import com.bank.model.FraudCase;
import com.bank.model.FraudCaseStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudCaseRepository extends JpaRepository<FraudCase, Long> {

    /** Get all cases with a given status (paginated) — used by admin dashboard */
    Page<FraudCase> findByStatusOrderByCreatedAtDesc(FraudCaseStatus status, Pageable pageable);

    /** Count open cases — used for admin summary stats */
    long countByStatus(FraudCaseStatus status);
}
