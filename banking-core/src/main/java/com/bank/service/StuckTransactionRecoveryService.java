package com.bank.service;

import com.bank.model.*;
import com.bank.repository.AccountRepository;
import com.bank.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * StuckTransactionRecoveryService — automatic safety net for failed payments.
 *
 * What problem does this solve?
 *
 *   1. Transfer starts → status = PROCESSING
 *   2. Source account is deducted ($500 gone)
 *   3. Server crashes or network fails
 *   4. Target account is NEVER credited
 *   5. Transaction stays PROCESSING forever — Alice lost $500
 *
 * This service runs every 60 seconds and:
 *   - Finds transactions stuck in PROCESSING or INITIATED for 5+ minutes
 *   - If stuck in INITIATED: nothing moved → just mark FAILED (safe)
 *   - If stuck in PROCESSING: money may have been deducted → refund + mark REFUNDED
 *
 * Real-world equivalent: how Stripe handles payment intents that don't complete,
 * or how banks handle ACH transfers that time out.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StuckTransactionRecoveryService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final TransactionStateMachineService stateMachine;

    private static final int STUCK_MINUTES = 5;

    /**
     * fixedDelay = 60_000ms = run 60 seconds after the previous run FINISHES.
     * (not fixedRate, which would run every 60s regardless of how long it takes)
     */
    @Scheduled(fixedDelay = 60_000)
    public void recoverStuckTransactions() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(STUCK_MINUTES);
        List<Transaction> stuck = transactionRepository.findStuckTransactions(threshold);

        if (stuck.isEmpty()) {
            log.debug("Recovery check: no stuck transactions.");
            return;
        }

        log.warn("Recovery: found {} stuck transaction(s). Recovering...", stuck.size());

        for (Transaction txn : stuck) {
            try {
                recover(txn);
            } catch (Exception e) {
                log.error("Recovery failed for TXN {}: {}", txn.getReferenceId(), e.getMessage());
                // Continue with next — one failure shouldn't block the others
            }
        }
    }

    @Transactional
    protected void recover(Transaction txn) {
        log.warn("Recovering TXN {} | status={} | age={}min",
                txn.getReferenceId(), txn.getStatus(), STUCK_MINUTES);

        if (txn.getStatus() == TransactionStatus.INITIATED) {
            // Nothing was moved yet — safe to just fail it
            stateMachine.transition(txn, TransactionStatus.FAILED,
                    "Auto-recovery: stuck in INITIATED for " + STUCK_MINUTES + "+ minutes. No money moved.");
            log.info("TXN {} marked FAILED (INITIATED, no money moved).", txn.getReferenceId());

        } else if (txn.getStatus() == TransactionStatus.PROCESSING) {
            // Money may have been deducted from source — we must refund it
            refundSourceAccount(txn);
        }
    }

    private void refundSourceAccount(Transaction txn) {
        Account source = txn.getSourceAccount();
        BigDecimal amount = txn.getAmount();

        // PROCESSING → FAILED
        txn = stateMachine.transition(txn, TransactionStatus.FAILED,
                "Auto-recovery: stuck in PROCESSING for " + STUCK_MINUTES + "+ minutes.");

        // Refund the source account
        source.setBalance(source.getBalance().add(amount));
        accountRepository.save(source);

        // FAILED → REFUNDED
        stateMachine.transition(txn, TransactionStatus.REFUNDED,
                "Auto-recovery: refunded " + amount + " " + txn.getCurrency()
                + " to " + source.getAccountNumber());

        log.info("TXN {} REFUNDED. {} {} returned to {}.",
                txn.getReferenceId(), amount, txn.getCurrency(), source.getAccountNumber());
    }

    /**
     * Daily summary log at 8:00 AM.
     * In Phase 4 (Kafka), this will be replaced by real-time metrics.
     */
    @Scheduled(cron = "0 0 8 * * *")
    @Transactional(readOnly = true)
    public void dailySummary() {
        long completed  = transactionRepository.findByStatus(TransactionStatus.COMPLETED).size();
        long failed     = transactionRepository.findByStatus(TransactionStatus.FAILED).size();
        long refunded   = transactionRepository.findByStatus(TransactionStatus.REFUNDED).size();
        long processing = transactionRepository.findByStatus(TransactionStatus.PROCESSING).size();
        long initiated  = transactionRepository.findByStatus(TransactionStatus.INITIATED).size();

        log.info("""
            ── Daily Transaction Summary ──────────────
            COMPLETED:  {}
            FAILED:     {}
            REFUNDED:   {}
            PROCESSING: {}  ← should be 0 (all recovered)
            INITIATED:  {}  ← should be 0 (all recovered)
            ───────────────────────────────────────────""",
            completed, failed, refunded, processing, initiated);
    }
}
