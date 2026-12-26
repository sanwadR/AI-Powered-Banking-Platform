package com.bank.kafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * KafkaTopicConfig — defines all Kafka topics used in Phase 4.
 *
 * When the application starts and Kafka is running, Spring automatically
 * creates these topics if they don't already exist.
 *
 * Think of each topic as a separate "mailbox" for a specific kind of event.
 */
@Configuration
public class KafkaTopicConfig {

    // Topic names as constants so producers and consumers never have typos
    public static final String PAYMENT_INITIATED  = "payment.initiated";
    public static final String PAYMENT_COMPLETED  = "payment.completed";
    public static final String PAYMENT_FAILED     = "payment.failed";
    public static final String FRAUD_DETECTED     = "fraud.detected";
    public static final String FRAUD_CASE_CREATED = "fraud.case.created";
    public static final String PAYMENT_EVENTS_DLQ = "payment.events.dlq";

    @Bean
    public NewTopic paymentInitiatedTopic() {
        return TopicBuilder.name(PAYMENT_INITIATED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic paymentCompletedTopic() {
        return TopicBuilder.name(PAYMENT_COMPLETED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic paymentFailedTopic() {
        return TopicBuilder.name(PAYMENT_FAILED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic fraudDetectedTopic() {
        return TopicBuilder.name(FRAUD_DETECTED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic fraudCaseCreatedTopic() {
        return TopicBuilder.name(FRAUD_CASE_CREATED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic paymentEventsDlqTopic() {
        return TopicBuilder.name(PAYMENT_EVENTS_DLQ).partitions(1).replicas(1).build();
    }
}
