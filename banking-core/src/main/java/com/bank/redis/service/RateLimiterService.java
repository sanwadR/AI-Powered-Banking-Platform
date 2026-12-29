package com.bank.redis.service;

import com.bank.exception.RateLimitExceededException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * RateLimiterService — Fixed Window Counter using Redis atomic INCR + EXPIRE.
 *
 * Key format: rate_limit:user:{userId}:transfers:{yyyy-MM-ddTHH:mm}
 * Limit:      10 transfers per minute per user (configurable)
 * TTL:        60 seconds (key auto-deletes after the minute passes)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private static final DateTimeFormatter MINUTE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final StringRedisTemplate redisTemplate;

    @Value("${app.redis.transfer-rate-limit-per-minute:10}")
    private long maxTransfersPerMinute;

    public void checkTransferRateLimit(Long userId) {
        String minuteBucket = LocalDateTime.now().format(MINUTE_FORMAT);
        String key = "rate_limit:user:" + userId + ":transfers:" + minuteBucket;

        Long currentCount;
        try {
            currentCount = redisTemplate.opsForValue().increment(key);
            if (currentCount != null && currentCount == 1L) {
                redisTemplate.expire(key, Duration.ofSeconds(60));
            }
        } catch (Exception e) {
            // Fail-open for local dev convenience; in strict production consider fail-closed
            log.warn("Redis unavailable during rate limit check for user {}: {}", userId, e.getMessage());
            return;
        }

        if (currentCount != null && currentCount > maxTransfersPerMinute) {
            log.warn("Rate limit exceeded for user {} ({} / {} transfers in {})",
                    userId, currentCount, maxTransfersPerMinute, minuteBucket);
            throw new RateLimitExceededException(
                    "Rate limit exceeded: maximum " + maxTransfersPerMinute
                    + " transfers per minute allowed. Please try again shortly.");
        }
    }
}
