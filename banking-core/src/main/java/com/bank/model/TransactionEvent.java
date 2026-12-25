package com.bank.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * TransactionEvent — one row per state change. The audit trail.
 *
 * Append-only: events are NEVER updated or deleted.
 *
 * Example events for a successful $500 transfer:
 *
 *  from_status | to_status  | reason                          | created_at
 * -------------+------------+---------------------------------+-----------
 *  NULL        | INITIATED  | Transfer initiated by alice@... | 14:00:00
 *  INITIATED   | PROCESSING | Processing started              | 14:00:00
 *  PROCESSING  | COMPLETED  | Both accounts updated           | 14:00:00
 *
 * Example events for a recovered failed transfer:
 *
 *  NULL        | INITIATED  | Transfer initiated by alice@... | 14:05:00
 *  INITIATED   | PROCESSING | Processing started              | 14:05:00
 *  PROCESSING  | FAILED     | Stuck for 5+ minutes            | 14:10:00
 *  FAILED      | REFUNDED   | Refunded to source account      | 14:10:00
 */
@Entity
@Table(name = "transaction_events")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    /** NULL for the very first event (no previous status) */
    @Column(name = "from_status")
    @Enumerated(EnumType.STRING)
    private TransactionStatus fromStatus;

    @Column(name = "to_status", nullable = false)
    @Enumerated(EnumType.STRING)
    private TransactionStatus toStatus;

    /** Human-readable explanation of why this change happened */
    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
