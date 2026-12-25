package com.bank.repository;

import com.bank.model.IdempotencyKey;
import com.bank.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {

    /**
     * Find a non-expired key for a specific user.
     * Two different users can use the same key without conflict.
     */
    @Query("""
        SELECT ik FROM IdempotencyKey ik
        WHERE ik.idempotencyKey = :key
          AND ik.user = :user
          AND ik.expiresAt > :now
        """)
    Optional<IdempotencyKey> findActiveKey(String key, User user, LocalDateTime now);

    /** Delete expired keys — called hourly to keep the table clean */
    void deleteByExpiresAtBefore(LocalDateTime cutoff);
}
