package com.bank.model;

/**
 * TransactionStatus — the full lifecycle of a transaction in Phase 2.
 *
 * State Machine (how a transaction moves through states):
 *
 *   INITIATED ──► PROCESSING ──► COMPLETED
 *                     │
 *                     └──► FAILED ──► REFUNDED
 *
 * PENDING     → Phase 1 legacy status (kept for backward compatibility)
 * INITIATED   → Transaction created, not yet being processed
 * PROCESSING  → Money movement is actively happening
 * COMPLETED   → Money moved successfully to both accounts
 * FAILED      → Something went wrong — money was NOT moved (or rolled back)
 * REFUNDED    → Failed AFTER deducting from source — money returned to sender
 */
public enum TransactionStatus {
    PENDING,       // Phase 1 legacy — same meaning as INITIATED
    INITIATED,     // Phase 2: transaction created, not yet in progress
    PROCESSING,    // Phase 2: money movement actively happening
    COMPLETED,     // Money moved successfully
    FAILED,        // Something went wrong, money NOT moved
    REFUNDED       // Failed after deduction, source account refunded
}
