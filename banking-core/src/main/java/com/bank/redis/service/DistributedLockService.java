package com.bank.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

/**
 * DistributedLockService — Redis distributed lock using SET NX PX + safe Lua unlock.
 *
 * Key format: lock:account:{accountNumber}
 * Value:      random UUID representing the lock owner
 * TTL:        5000 ms (auto-expires if the server crashes, preventing deadlocks)
 *
 * On release, a Lua script atomically checks that the stored value matches our
 * owner UUID before deleting the key — so we never accidentally release another
 * request's lock if ours expired.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DistributedLockService {

    private static final String KEY_PREFIX = "lock:account:";

    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
            "  return redis.call('del', KEYS[1]) " +
            "else " +
            "  return 0 " +
            "end",
            Long.class
    );

    private final StringRedisTemplate redisTemplate;

    @Value("${app.redis.account-lock-ttl-ms:5000}")
    private long lockTtlMs;

    /**
     * Try to acquire a lock for an account.
     *
     * @return the owner UUID token if acquired, or null if the lock is currently held by another request.
     *         If Redis is unavailable, returns "REDIS_UNAVAILABLE" so callers proceed using DB optimistic locking.
     */
    public String acquireAccountLock(String accountNumber) {
        String key = KEY_PREFIX + accountNumber;
        String ownerToken = UUID.randomUUID().toString();
        try {
            Boolean acquired = redisTemplate.opsForValue()
                    .setIfAbsent(key, ownerToken, Duration.ofMillis(lockTtlMs));
            if (Boolean.TRUE.equals(acquired)) {
                log.debug("Acquired distributed lock {} (owner={})", key, ownerToken);
                return ownerToken;
            }
            log.warn("Could not acquire distributed lock {} (currently held)", key);
            return null;
        } catch (Exception e) {
            log.warn("Redis unavailable while acquiring lock {}: {}", key, e.getMessage());
            return "REDIS_UNAVAILABLE";
        }
    }

    public void releaseAccountLock(String accountNumber, String ownerToken) {
        if (ownerToken == null || "REDIS_UNAVAILABLE".equals(ownerToken)) {
            return;
        }
        String key = KEY_PREFIX + accountNumber;
        try {
            redisTemplate.execute(RELEASE_SCRIPT, Collections.singletonList(key), ownerToken);
            log.debug("Released distributed lock {} (owner={})", key, ownerToken);
        } catch (Exception e) {
            log.warn("Redis unavailable while releasing lock {}: {}", key, e.getMessage());
        }
    }
}
