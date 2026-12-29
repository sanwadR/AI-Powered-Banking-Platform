package com.bank.redis.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * TokenBlacklistService — stores revoked JWT tokens in Redis until they expire naturally.
 *
 * Key format: jwt_blacklist:{token}
 * Value:      "revoked"
 * TTL:        remaining lifetime of the JWT token
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String KEY_PREFIX = "jwt_blacklist:";

    private final StringRedisTemplate redisTemplate;

    public void blacklistToken(String token, long remainingExpirationMs) {
        if (remainingExpirationMs <= 0) {
            return; // Token is already expired — nothing to blacklist
        }
        String key = KEY_PREFIX + token;
        try {
            redisTemplate.opsForValue().set(key, "revoked", Duration.ofMillis(remainingExpirationMs));
            log.info("JWT token blacklisted (TTL: {} ms)", remainingExpirationMs);
        } catch (Exception e) {
            log.warn("Redis unavailable while blacklisting token: {}", e.getMessage());
        }
    }

    public boolean isBlacklisted(String token) {
        String key = KEY_PREFIX + token;
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.warn("Redis unavailable while checking token blacklist: {}", e.getMessage());
            return false;
        }
    }
}
