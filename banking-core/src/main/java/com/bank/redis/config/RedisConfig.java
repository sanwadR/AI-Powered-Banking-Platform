package com.bank.redis.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * RedisConfig — configures StringRedisTemplate for Phase 5.
 *
 * We use StringRedisTemplate so every key and value stored in Redis is
 * plain UTF-8 text — easy to inspect with:
 *   docker exec -it banking_redis redis-cli KEYS "*"
 */
@Configuration
public class RedisConfig {

    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        return new StringRedisTemplate(connectionFactory);
    }
}
