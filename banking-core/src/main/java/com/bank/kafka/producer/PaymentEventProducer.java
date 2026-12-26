package com.bank.kafka.producer;

import com.bank.kafka.config.KafkaTopicConfig;
import com.bank.kafka.event.FraudEvent;
import com.bank.kafka.event.PaymentEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * PaymentEventProducer — sends payment and fraud events to Apache Kafka.
 *
 * We use the transaction's referenceId as the Kafka message key so that
 * all events for the same transaction go to the same partition (preserving order).
 *
 * Sends are asynchronous (non-blocking), so the HTTP response to the user
 * isn't slowed down by downstream notification or analytics work.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishPaymentInitiated(PaymentEvent event) {
        send(KafkaTopicConfig.PAYMENT_INITIATED, event.getReferenceId(), event);
    }

    public void publishPaymentCompleted(PaymentEvent event) {
        send(KafkaTopicConfig.PAYMENT_COMPLETED, event.getReferenceId(), event);
    }

    public void publishPaymentFailed(PaymentEvent event) {
        send(KafkaTopicConfig.PAYMENT_FAILED, event.getReferenceId(), event);
    }

    public void publishFraudDetected(FraudEvent event) {
        send(KafkaTopicConfig.FRAUD_DETECTED, event.getReferenceId(), event);
    }

    public void publishFraudCaseCreated(FraudEvent event) {
        send(KafkaTopicConfig.FRAUD_CASE_CREATED, event.getReferenceId(), event);
    }

    private void send(String topic, String key, Object payload) {
        try {
            kafkaTemplate.send(topic, key, payload)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish event to topic '{}' with key '{}': {}",
                                    topic, key, ex.getMessage());
                        } else {
                            log.info("Published event to topic '{}' [partition={}, offset={}, key={}]",
                                    topic,
                                    result.getRecordMetadata().partition(),
                                    result.getRecordMetadata().offset(),
                                    key);
                        }
                    });
        } catch (Exception e) {
            log.error("Kafka unavailable when sending to topic '{}' with key '{}': {}",
                    topic, key, e.getMessage());
        }
    }
}
