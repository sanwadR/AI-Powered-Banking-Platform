package com.bank.service;

import com.bank.model.IdempotencyKey;
import com.bank.model.User;
import com.bank.repository.IdempotencyKeyRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * IdempotencyService — prevents the same payment from being charged twice.
 *
 * Flow for every payment request:
 *
 *   Client sends: POST /transfers  Idempotency-Key: abc-123
 *                                                        │
 *   findStoredResponse("abc-123", user)                  │
 *        │                                               │
 *        ├── Found (not expired) ─────────────────► Return stored response
 *        │                                          (no processing)
 *        │
 *        └── Not found ──────────────────────────► Process the payment
 *                                                   storeResponse(...)
 *                                                   Return fresh response
 *
 * This is used by Stripe, PayPal, Razorpay, and every serious payment API.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper objectMapper;

    /**
     * Look up a previously stored response for this key + user combination.
     * Returns the stored JSON string if found and not yet expired.
     */
    @Transactional(readOnly = true)
    public Optional<String> findStoredResponse(String key, User user) {
        if (key == null || key.isBlank()) return Optional.empty();

        return idempotencyKeyRepository
                .findActiveKey(key, user, LocalDateTime.now())
                .map(IdempotencyKey::getResponse);
    }

    /**
     * Store the response of a successful payment so duplicates can return it.
     */
    @Transactional
    public void storeResponse(String key, User user, String requestPath, Object response) {
        if (key == null || key.isBlank()) return;

        try {
            String json = objectMapper.writeValueAsString(response);
            IdempotencyKey record = IdempotencyKey.builder()
                    .idempotencyKey(key)
                    .user(user)
                    .requestPath(requestPath)
                    .response(json)
                    .expiresAt(LocalDateTime.now().plusHours(24))
                    .build();
            idempotencyKeyRepository.save(record);
            log.debug("Stored idempotency key {} for {}", key, user.getEmail());
        } catch (Exception e) {
            // Don't fail the payment if storage fails — it already succeeded.
            // Worst case: the client might get charged twice if they retry.
            // In Phase 4 (Kafka) we'd emit an alert here.
            log.error("Failed to store idempotency key {}: {}", key, e.getMessage());
        }
    }

    /**
     * Delete expired keys every hour to keep the table clean.
     * "0 0 * * * *" = top of every hour (second=0, minute=0, any hour).
     */
    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void cleanupExpiredKeys() {
        idempotencyKeyRepository.deleteByExpiresAtBefore(LocalDateTime.now());
        log.info("Cleaned up expired idempotency keys");
    }
}
