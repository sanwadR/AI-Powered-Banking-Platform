package com.bank.dto.response;

import com.bank.model.FraudEvaluation;
import com.bank.model.RiskLevel;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class FraudEvaluationResponse {

    private Long id;
    private Long transactionId;
    private String transactionReferenceId;
    private Integer riskScore;
    private Integer ruleScore;
    private Integer mlScore;
    private String modelVersion;
    private RiskLevel riskLevel;
    private List<String> rulesTriggered;
    private String actionTaken;
    private LocalDateTime evaluatedAt;

    public static FraudEvaluationResponse from(FraudEvaluation evaluation) {
        List<String> rules = evaluation.getRulesTriggered() == null
                ? List.of()
                : evaluation.getRulesTriggered();

        return FraudEvaluationResponse.builder()
                .id(evaluation.getId())
                .transactionId(evaluation.getTransaction().getId())
                .transactionReferenceId(evaluation.getTransaction().getReferenceId().toString())
                .riskScore(evaluation.getRiskScore())
                .ruleScore(evaluation.getRuleScore())
                .mlScore(evaluation.getMlScore())
                .modelVersion(evaluation.getModelVersion())
                .riskLevel(evaluation.getRiskLevel())
                .rulesTriggered(rules)
                .actionTaken(evaluation.getActionTaken())
                .evaluatedAt(evaluation.getEvaluatedAt())
                .build();
    }
}
