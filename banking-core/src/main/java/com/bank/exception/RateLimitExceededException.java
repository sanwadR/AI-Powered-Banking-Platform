package com.bank.exception;

/**
 * Thrown when a user exceeds the allowed number of requests in a time window.
 * Handled by GlobalExceptionHandler → HTTP 429 Too Many Requests.
 */
public class RateLimitExceededException extends RuntimeException {
    public RateLimitExceededException(String message) {
        super(message);
    }
}
