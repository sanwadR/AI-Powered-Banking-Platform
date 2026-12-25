package com.bank.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * FraudEvaluation — stores the result of the fraud engine for one transaction.
 *
 * One row is created for every transfer that goes through fraud detection.
 * This row is permanent — it's the official record of what the fraud engine decided
 * and why.
 *
 * Fields explained:
 *   riskScore      → total points from all rules that fired (e.g., 45)
 *   riskLevel      → LOW / MEDIUM / HIGH / CRITICAL
 *   rulesTriggered → which rules fired, stored as comma-separated text
 *                    e.g., "UNUSUAL_HOUR,NEW_ACCOUNT,ROUND_AMOUNT"
 *   actionTaken    → what the engine did: APPROVED, FLAGGED, or BLOCKED
 */
@Entity
@Table(name = "fraud_evaluations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false, unique = true)
    private Transaction transaction;

    @Column(name = "risk_score", nullable = false)
    private Integer riskScore;

    @Column(name = "risk_level", nullable = false)
    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    /**
     * Rule names that fired, stored as a comma-separated string.
     * We convert to/from List<String> in the service layer.
     * Example: "HIGH_AMOUNT,UNUSUAL_HOUR"
     *
     * Note: The DB column is JSONB (V6 migration), but we map it as TEXT here
     * for simplicity — Hibernate will write the string directly.
     * In Phase 5 we can add proper JSONB mapping.
     */
    @Column(name = "rules_triggered", nullable = false, columnDefinition = "jsonb")
    private String rulesTriggered;

    /**
     * What the fraud engine did:
     *   APPROVED → LOW risk, transfer completed normally
     *   FLAGGED  → MEDIUM or HIGH risk, transfer completed with alert/case
     *   BLOCKED  → CRITICAL risk, transfer was stopped
     */
    @Column(name = "action_taken", nullable = false)
    private String actionTaken;

    @Column(name = "evaluated_at", updatable = false, nullable = false)
    private LocalDateTime evaluatedAt;

    @PrePersist
    protected void onCreate() {
        evaluatedAt = LocalDateTime.now();
    }
}
