package com.bank.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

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

    /** Phase 6: score from the 7 deterministic rules (0–100) */
    @Column(name = "rule_score")
    private Integer ruleScore;

    /** Phase 6: score from the Python ML sidecar (0–100, null if unavailable) */
    @Column(name = "ml_score")
    private Integer mlScore;

    /** Phase 6: e.g. "rf-v1" or "FALLBACK_RULES_ONLY" */
    @Column(name = "model_version")
    private String modelVersion;

    @Column(name = "risk_level", nullable = false)
    @Enumerated(EnumType.STRING)
    private RiskLevel riskLevel;

    /**
     * Rule names that fired, stored as a JSONB array in PostgreSQL.
     * Example: ["DORMANT_REACTIVATION", "ROUND_AMOUNT"]
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "rules_triggered", nullable = false, columnDefinition = "jsonb")
    private List<String> rulesTriggered;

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
