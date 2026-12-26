package com.bank.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * FraudEvent — the JSON message published to Kafka when a transaction
 * is flagged as suspicious or a fraud case is opened.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudEvent {

    private Long transactionId;
    private String referenceId;
    private Long userId;
    private String userEmail;
    private int riskScore;
    private String riskLevel;
    private String actionTaken;
    private List<String> rulesTriggered;
    private Long caseId;
    private LocalDateTime timestamp;
}
