package com.bank.kafka.consumer;

import com.bank.kafka.config.KafkaTopicConfig;
import com.bank.kafka.event.FraudEvent;
import com.bank.kafka.event.PaymentEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * NotificationEventConsumer — listens for payment and fraud events
 * and triggers customer/admin notifications.
 *
 * Right now this logs the notifications; later you can plug in real
 * email (SendGrid/SES), SMS (Twilio), or push notifications here without
 * touching TransferService at all.
 */
@Slf4j
@Component
public class NotificationEventConsumer {

    @KafkaListener(topics = KafkaTopicConfig.PAYMENT_COMPLETED, groupId = "notification-group")
    public void onPaymentCompleted(PaymentEvent event) {
        log.info("[NOTIFICATION] Payment completed email/SMS queued for {} — {} {} transferred (ref: {})",
                event.getUserEmail(), event.getAmount(), event.getCurrency(), event.getReferenceId());
    }

    @KafkaListener(topics = KafkaTopicConfig.PAYMENT_FAILED, groupId = "notification-group")
    public void onPaymentFailed(PaymentEvent event) {
        log.warn("[NOTIFICATION] Payment failed alert for {} — ref: {}, reason: {}",
                event.getUserEmail(), event.getReferenceId(), event.getReason());
    }

    @KafkaListener(topics = KafkaTopicConfig.FRAUD_DETECTED, groupId = "notification-group")
    public void onFraudDetected(FraudEvent event) {
        log.warn("[NOTIFICATION] Fraud alert ({}) for {} — ref: {}, score: {}, rules: {}",
                event.getRiskLevel(), event.getUserEmail(), event.getReferenceId(),
                event.getRiskScore(), event.getRulesTriggered());
    }

    @KafkaListener(topics = KafkaTopicConfig.FRAUD_CASE_CREATED, groupId = "notification-group")
    public void onFraudCaseCreated(FraudEvent event) {
        log.warn("[NOTIFICATION] Admin alert: Fraud case #{} opened for ref: {} (risk: {})",
                event.getCaseId(), event.getReferenceId(), event.getRiskLevel());
    }
}
