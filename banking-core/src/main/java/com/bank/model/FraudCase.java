package com.bank.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * FraudCase — an investigation record for HIGH or CRITICAL transactions.
 *
 * When the fraud engine scores a transaction 61+, a FraudCase is opened.
 * An admin must review it and either confirm fraud or mark it a false positive.
 *
 * Lifecycle:
 *   OPEN → UNDER_REVIEW → CONFIRMED_FRAUD
 *                │
 *                └──────► FALSE_POSITIVE
 */
@Entity
@Table(name = "fraud_cases")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The transaction that triggered this case */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    /** The fraud evaluation that led to this case being opened */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private FraudEvaluation evaluation;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private FraudCaseStatus status = FraudCaseStatus.OPEN;

    /**
     * The admin who is investigating this case.
     * NULL until an admin claims the case.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private User assignedTo;

    /** Notes added by the admin during investigation */
    @Column(name = "investigator_notes", columnDefinition = "TEXT")
    private String investigatorNotes;

    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    /** Set when the case is resolved (CONFIRMED_FRAUD or FALSE_POSITIVE) */
    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
