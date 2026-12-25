package com.bank.model;

/**
 * RiskLevel — the classification of how suspicious a transaction is.
 *
 * Determined by the total fraud score from all rules combined:
 *
 *   Score  0 – 30  → LOW      → Auto-approve, no action
 *   Score 31 – 60  → MEDIUM   → Approve + create an alert
 *   Score 61 – 80  → HIGH     → Approve + open a fraud case for admin review
 *   Score 81+      → CRITICAL → Block the transfer entirely
 */
public enum RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}
