package com.bank.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * PaymentEvent — the JSON message published to Kafka whenever a payment
 * is initiated, completed, or fails.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentEvent {

    private Long transactionId;
    private String referenceId;
    private String sourceAccountNumber;
    private String targetAccountNumber;
    private BigDecimal amount;
    private String currency;
    private String status;
    private Long userId;
    private String userEmail;
    private String reason;
    private LocalDateTime timestamp;
}
