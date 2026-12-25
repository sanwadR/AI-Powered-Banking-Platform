package com.bank.dto.response;

import com.bank.model.FraudCase;
import com.bank.model.FraudCaseStatus;
import com.bank.model.RiskLevel;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Getter
@Builder
public class FraudCaseResponse {

    private Long id;
    private Long transactionId;
    private String transactionReferenceId;
    private Integer riskScore;
    private RiskLevel riskLevel;
    private List<String> rulesTriggered;
    private FraudCaseStatus status;
    private String assignedToEmail;
    private String investigatorNotes;
    private LocalDateTime createdAt;
    private LocalDateTime resolvedAt;

    public static FraudCaseResponse from(FraudCase fraudCase) {
        List<String> rules = fraudCase.getEvaluation().getRulesTriggered() == null
                || fraudCase.getEvaluation().getRulesTriggered().isBlank()
                ? List.of()
                : Arrays.asList(fraudCase.getEvaluation().getRulesTriggered().split(","));

        return FraudCaseResponse.builder()
                .id(fraudCase.getId())
                .transactionId(fraudCase.getTransaction().getId())
                .transactionReferenceId(fraudCase.getTransaction().getReferenceId().toString())
                .riskScore(fraudCase.getEvaluation().getRiskScore())
                .riskLevel(fraudCase.getEvaluation().getRiskLevel())
                .rulesTriggered(rules)
                .status(fraudCase.getStatus())
                .assignedToEmail(fraudCase.getAssignedTo() != null
                        ? fraudCase.getAssignedTo().getEmail() : null)
                .investigatorNotes(fraudCase.getInvestigatorNotes())
                .createdAt(fraudCase.getCreatedAt())
                .resolvedAt(fraudCase.getResolvedAt())
                .build();
    }
}
