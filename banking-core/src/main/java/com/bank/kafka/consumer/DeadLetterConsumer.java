package com.bank.kafka.consumer;

import com.bank.kafka.config.KafkaTopicConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * DeadLetterConsumer — monitors the Dead Letter Queue (DLQ).
 *
 * In event-driven systems, messages that repeatedly fail processing are
 * routed to a DLQ so they don't block the main queue and can be inspected later.
 */
@Slf4j
@Component
public class DeadLetterConsumer {

    @KafkaListener(topics = KafkaTopicConfig.PAYMENT_EVENTS_DLQ, groupId = "dlq-monitor-group")
    public void onDeadLetter(String message) {
        log.error("[DLQ] Received failed event for manual inspection: {}", message);
    }
}
