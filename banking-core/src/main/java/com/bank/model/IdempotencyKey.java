package com.bank.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * IdempotencyKey — prevents the same payment from being processed twice.
 *
 * When a client sends a payment request with an "Idempotency-Key" header:
 *   1. Check this table — has this key been seen for this user before?
 *   2. YES → Return the stored response immediately (don't process again)
 *   3. NO  → Process the payment, store the response here, return it
 *
 * Keys expire after 24 hours (industry standard — same as Stripe, PayPal).
 */
@Entity
@Table(name = "idempotency_keys")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IdempotencyKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The unique key the client generates (UUID recommended) */
    @Column(name = "idempotency_key", unique = true, nullable = false)
    private String idempotencyKey;

    /** Which user made this request */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Which API endpoint was called e.g. "/api/v1/transfers" */
    @Column(name = "request_path", nullable = false)
    private String requestPath;

    /** The original JSON response — returned as-is on duplicate requests */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String response;

    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (expiresAt == null) {
            expiresAt = createdAt.plusHours(24);
        }
    }
}
