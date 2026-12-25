package com.bank.model;

/**
 * FraudCaseStatus — lifecycle of a fraud investigation case.
 *
 * State machine:
 *   OPEN ──► UNDER_REVIEW ──► CONFIRMED_FRAUD
 *                   │
 *                   └──────► FALSE_POSITIVE
 *
 * OPEN             → Case created, no admin has looked at it yet
 * UNDER_REVIEW     → An admin is actively investigating
 * CONFIRMED_FRAUD  → Admin confirmed the transaction was fraudulent
 * FALSE_POSITIVE   → Admin confirmed the transaction was legitimate (closed)
 */
public enum FraudCaseStatus {
    OPEN,
    UNDER_REVIEW,
    CONFIRMED_FRAUD,
    FALSE_POSITIVE
}
