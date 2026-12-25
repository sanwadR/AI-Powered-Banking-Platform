package com.bank.model;

/**
 * AlertType — the category of fraud alert.
 *
 * MEDIUM_RISK          → Transaction scored 31–60. Flagged but allowed.
 * HIGH_RISK            → Transaction scored 61–80. Fraud case opened.
 * TRANSACTION_BLOCKED  → Transaction scored 81+. Transfer was blocked.
 */
public enum AlertType {
    MEDIUM_RISK,
    HIGH_RISK,
    TRANSACTION_BLOCKED
}
