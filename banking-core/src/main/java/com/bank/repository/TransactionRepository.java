package com.bank.repository;

import com.bank.model.Account;
import com.bank.model.Transaction;
import com.bank.model.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByReferenceId(UUID referenceId);

    @Query("""
        SELECT t FROM Transaction t
        WHERE t.sourceAccount = :account OR t.targetAccount = :account
        ORDER BY t.createdAt DESC
        """)
    Page<Transaction> findByAccount(Account account, Pageable pageable);

    List<Transaction> findBySourceAccountOrderByCreatedAtDesc(Account sourceAccount);

    List<Transaction> findByStatus(TransactionStatus status);

    /**
     * Phase 2 — Find transactions stuck in PROCESSING or INITIATED
     * beyond a given time threshold.
     *
     * Called every 60 seconds by StuckTransactionRecoveryService.
     * Any normal transfer completes in milliseconds; 5+ minutes = something went wrong.
     */
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.status IN ('PROCESSING', 'INITIATED')
          AND t.createdAt < :threshold
        ORDER BY t.createdAt ASC
        """)
    List<Transaction> findStuckTransactions(@Param("threshold") LocalDateTime threshold);

    /**
     * Phase 3 — Find recent transactions FROM a specific source account
     * after a given time. Used by RapidSuccessionRule and DormantReactivationRule.
     *
     * RapidSuccession: looks for 3+ transfers in last 5 minutes
     * DormantReactivation: looks for any activity in last 90 days
     */
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.sourceAccount = :account
          AND t.createdAt >= :since
        ORDER BY t.createdAt DESC
        """)
    List<Transaction> findRecentTransactionsFromAccount(
            @Param("account") com.bank.model.Account account,
            @Param("since") LocalDateTime since);

    // ── Phase 6: ML Feature Engineering Queries ───────────────────────────────

    @Query("""
        SELECT t.amount FROM Transaction t
        WHERE t.sourceAccount = :account
          AND t.id <> :excludeId
          AND t.status = 'COMPLETED'
        """)
    List<BigDecimal> findCompletedAmountsFromAccount(
            @Param("account") Account account,
            @Param("excludeId") Long excludeId);

    @Query("""
        SELECT COUNT(t) FROM Transaction t
        WHERE t.sourceAccount = :account
          AND t.createdAt >= :since
          AND t.id <> :excludeId
        """)
    long countRecentFromAccountExcluding(
            @Param("account") Account account,
            @Param("since") LocalDateTime since,
            @Param("excludeId") Long excludeId);

    @Query("""
        SELECT COUNT(t) > 0 FROM Transaction t
        WHERE t.sourceAccount = :source
          AND t.targetAccount = :target
          AND t.id <> :excludeId
          AND t.status = 'COMPLETED'
        """)
    boolean existsCompletedTransferBetween(
            @Param("source") Account source,
            @Param("target") Account target,
            @Param("excludeId") Long excludeId);
}
