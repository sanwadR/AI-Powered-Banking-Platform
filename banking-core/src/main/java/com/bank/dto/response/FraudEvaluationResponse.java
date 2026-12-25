package com.bank.dto.response;

import com.bank.model.FraudEvaluation;
import com.bank.model.RiskLevel;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Getter
@Builder
public class FraudEvaluationResponse {

    private Long id;
    private Long transactionId;
    private String transactionReferenceId;
    private Integer riskScore;
    private RiskLevel riskLevel;
    private List<String> rulesTriggered;
    private String actionTaken;
    private LocalDateTime evaluatedAt;

    public static FraudEvaluationResponse from(FraudEvaluation evaluation) {
        // Convert stored comma-separated string back to a list
        List<String> rules = evaluation.getRulesTriggered() == null
                || evaluation.getRulesTriggered().isBlank()
                ? List.of()
                : Arrays.asList(evaluation.getRulesTriggered().split(","));

        return FraudEvaluationResponse.builder()
                .id(evaluation.getId())
                .transactionId(evaluation.getTransaction().getId())
                .transactionReferenceId(evaluation.getTransaction().getReferenceId().toString())
                .riskScore(evaluation.getRiskScore())
                .riskLevel(evaluation.getRiskLevel())
                .rulesTriggered(rules)
                .actionTaken(evaluation.getActionTaken())
                .evaluatedAt(evaluation.getEvaluatedAt())
                .build();
    }
}
