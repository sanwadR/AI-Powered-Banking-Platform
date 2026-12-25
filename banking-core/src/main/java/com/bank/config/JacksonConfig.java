package com.bank.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * JacksonConfig — configures how Java objects become JSON strings.
 *
 * Problem: Java's LocalDateTime doesn't serialize properly by default.
 *   Without this → dates become arrays: [2024, 12, 1, 14, 30, 0]
 *   With this    → dates become strings: "2024-12-01T14:30:00"
 *
 * Used by IdempotencyService to store TransactionResponse as a JSON string.
 */
@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }
}
