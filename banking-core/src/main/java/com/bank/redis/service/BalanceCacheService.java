package com.bank.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;

/**
 * BalanceCacheService — implements the Cache-Aside pattern for account balances.
 *
 * Key format: balance:{accountNumber}
 * Value:      plain decimal string (e.g. "4700.00")
 * TTL:        30 seconds (configurable via app.redis.balance-cache-ttl-seconds)
 *
 * Fails open: if Redis is temporarily unavailable, logs a warning and lets
 * the caller fall back to PostgreSQL.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BalanceCacheService {

    private static final String KEY_PREFIX = "balance:";

    private final StringRedisTemplate redisTemplate;

    @Value("${app.redis.balance-cache-ttl-seconds:30}")
    private long ttlSeconds;

    public Optional<BigDecimal> getBalance(String accountNumber) {
        String key = KEY_PREFIX + accountNumber;
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value != null) {
                log.info("CACHE HIT for {}", key);
                return Optional.of(new BigDecimal(value));
            }
            log.info("CACHE MISS for {}", key);
        } catch (Exception e) {
            log.warn("Redis unavailable during balance cache read for {}: {}", key, e.getMessage());
        }
        return Optional.empty();
    }

    public void cacheBalance(String accountNumber, BigDecimal balance) {
        String key = KEY_PREFIX + accountNumber;
        try {
            redisTemplate.opsForValue().set(key, balance.toPlainString(), Duration.ofSeconds(ttlSeconds));
            log.debug("Cached {} = {} (TTL: {}s)", key, balance.toPlainString(), ttlSeconds);
        } catch (Exception e) {
            log.warn("Redis unavailable during balance cache write for {}: {}", key, e.getMessage());
        }
    }

    public void evictBalance(String accountNumber) {
        String key = KEY_PREFIX + accountNumber;
        try {
            redisTemplate.delete(key);
            log.info("CACHE EVICT for {}", key);
        } catch (Exception e) {
            log.warn("Redis unavailable during balance cache eviction for {}: {}", key, e.getMessage());
        }
    }
}
