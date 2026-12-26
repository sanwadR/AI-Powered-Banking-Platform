package com.bank.kafka.consumer;

import com.bank.kafka.config.KafkaTopicConfig;
import com.bank.kafka.event.PaymentEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * AnalyticsEventConsumer — demonstrates Kafka's pub-sub fan-out.
 *
 * Because this listener uses a DIFFERENT groupId ("analytics-group") than
 * NotificationEventConsumer ("notification-group"), BOTH consumers receive
 * every single payment.completed event independently.
 */
@Slf4j
@Component
public class AnalyticsEventConsumer {

    @KafkaListener(topics = KafkaTopicConfig.PAYMENT_COMPLETED, groupId = "analytics-group")
    public void onPaymentCompleted(PaymentEvent event) {
        log.info("[ANALYTICS] Recorded transfer volume: {} {} (from {} to {}, ref: {})",
                event.getAmount(), event.getCurrency(),
                event.getSourceAccountNumber(), event.getTargetAccountNumber(),
                event.getReferenceId());
    }
}
