package com.bank.repository;

import com.bank.model.FraudCase;
import com.bank.model.FraudCaseStatus;
import com.bank.model.RiskLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FraudCaseRepository extends JpaRepository<FraudCase, Long> {

    /** Get all cases with a given status (paginated) — used by admin dashboard */
    Page<FraudCase> findByStatusOrderByCreatedAtDesc(FraudCaseStatus status, Pageable pageable);

    /** Count open cases — used for admin summary stats */
    long countByStatus(FraudCaseStatus status);

    /** Phase 7 — Find recent fraud cases matching a given risk level */
    @Query("""
        SELECT c FROM FraudCase c
        JOIN FETCH c.evaluation e
        JOIN FETCH c.transaction t
        WHERE e.riskLevel = :riskLevel
        ORDER BY c.createdAt DESC
        """)
    List<FraudCase> findByRiskLevelOrderByCreatedAtDesc(@Param("riskLevel") RiskLevel riskLevel, Pageable pageable);
}
