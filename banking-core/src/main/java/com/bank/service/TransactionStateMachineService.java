package com.bank.service;

import com.bank.model.Transaction;
import com.bank.model.TransactionEvent;
import com.bank.model.TransactionStatus;
import com.bank.repository.TransactionEventRepository;
import com.bank.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * TransactionStateMachineService — controls how a transaction moves between states.
 *
 * A State Machine = a system that defines valid states and valid transitions between them.
 *
 * This service does two things:
 *   1. Validates: "Is this transition allowed?"
 *      e.g. PROCESSING → COMPLETED is valid.
 *           COMPLETED → INITIATED is NOT valid (can't go backward).
 *
 *   2. Records: Saves every state change to transaction_events (the audit trail).
 *
 * Allowed transitions:
 *   (start)     → INITIATED    first event, nothing before
 *   INITIATED   → PROCESSING   transfer starts executing
 *   PROCESSING  → COMPLETED    both accounts updated successfully
 *   PROCESSING  → FAILED       something went wrong
 *   INITIATED   → FAILED       something went wrong before even starting
 *   FAILED      → REFUNDED     source account money returned
 *   PENDING     → anything     Phase 1 legacy compatibility
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionStateMachineService {

    private final TransactionRepository transactionRepository;
    private final TransactionEventRepository transactionEventRepository;

    /**
     * Transition a transaction to a new status and record it permanently.
     *
     * @param transaction the transaction to update
     * @param newStatus   the target status
     * @param reason      human-readable explanation (stored in audit trail)
     * @return the updated transaction
     */
    @Transactional
    public Transaction transition(Transaction transaction, TransactionStatus newStatus, String reason) {
        TransactionStatus oldStatus = transaction.getStatus();

        // Validate this transition is allowed
        validateTransition(oldStatus, newStatus, transaction.getId());

        // Record the event in the audit trail FIRST
        TransactionEvent event = TransactionEvent.builder()
                .transaction(transaction)
                .fromStatus(oldStatus)
                .toStatus(newStatus)
                .reason(reason)
                .build();
        transactionEventRepository.save(event);

        // Update the transaction status
        transaction.setStatus(newStatus);
        Transaction saved = transactionRepository.save(transaction);

        log.info("Transaction {} | {} → {} | {}",
                transaction.getReferenceId(), oldStatus, newStatus, reason);

        return saved;
    }

    /** Get the full state change history for a transaction, oldest first */
    @Transactional(readOnly = true)
    public List<TransactionEvent> getHistory(Transaction transaction) {
        return transactionEventRepository.findByTransactionOrderByCreatedAtAsc(transaction);
    }

    // ── Validation ─────────────────────────────────────────────────────────────

    private void validateTransition(TransactionStatus from, TransactionStatus to, Long txnId) {
        boolean valid = switch (to) {
            case INITIATED   -> from == null || from == TransactionStatus.PENDING;
            case PROCESSING  -> from == TransactionStatus.INITIATED || from == TransactionStatus.PENDING;
            case COMPLETED   -> from == TransactionStatus.PROCESSING || from == TransactionStatus.PENDING;
            case FAILED      -> from == TransactionStatus.PROCESSING
                             || from == TransactionStatus.INITIATED
                             || from == TransactionStatus.PENDING;
            case REFUNDED    -> from == TransactionStatus.FAILED;
            case PENDING     -> from == null;
        };

        if (!valid) {
            throw new IllegalStateException(String.format(
                "Invalid state transition for TXN-%d: %s → %s", txnId, from, to));
        }
    }
}
