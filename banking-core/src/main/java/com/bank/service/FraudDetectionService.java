package com.bank.service;

import com.bank.exception.TransactionBlockedException;
import com.bank.fraud.FraudRule;
import com.bank.fraud.RuleResult;
import com.bank.kafka.event.FraudEvent;
import com.bank.kafka.producer.PaymentEventProducer;
import com.bank.model.*;
import com.bank.repository.FraudEvaluationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * FraudDetectionService — the orchestrator of the fraud rules engine.
 *
 * This service:
 *   1. Receives a transaction
 *   2. Runs every fraud rule against it (via the FraudRule interface)
 *   3. Totals the risk score
 *   4. Classifies the risk level (LOW / MEDIUM / HIGH / CRITICAL)
 *   5. Saves the evaluation result to the database
 *   6. Returns the evaluation so TransferService can act on it
 *   7. If CRITICAL → throws TransactionBlockedException to stop the transfer
 *
 * Why does this service receive a List<FraudRule>?
 *
 *   Spring automatically finds every class annotated with @Component that
 *   implements FraudRule and injects them all into this list.
 *   We never hardcode the rules — Spring discovers them automatically.
 *
 *   This means: to add a new rule in the future, just create a new class
 *   with @Component implementing FraudRule. This service picks it up automatically.
 *   This is called "Open/Closed Principle" — open for extension, closed for modification.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FraudDetectionService {

    private final List<FraudRule> fraudRules;   // Spring injects all 7 rules automatically
    private final FraudEvaluationRepository fraudEvaluationRepository;
    private final AlertService alertService;
    private final FraudCaseService fraudCaseService;
    private final PaymentEventProducer eventProducer;   // Phase 4

    // ── Risk Level Thresholds ──────────────────────────────────────────────────
    private static final int MEDIUM_THRESHOLD   = 31;
    private static final int HIGH_THRESHOLD     = 61;
    private static final int CRITICAL_THRESHOLD = 81;

    // ── Main Entry Point ──────────────────────────────────────────────────────

    /**
     * Evaluate a transaction against all fraud rules and take appropriate action.
     *
     * Called by TransferService BEFORE money moves.
     *
     * @param transaction the transaction to evaluate (already saved in PROCESSING state)
     * @param accountOwner the user who initiated the transfer (for alerts)
     * @throws TransactionBlockedException if risk is CRITICAL
     */
    @Transactional
    public FraudEvaluation evaluate(Transaction transaction, User accountOwner) {
        log.info("Fraud evaluation starting for TXN {}", transaction.getReferenceId());

        // ── 1. Run all rules ──────────────────────────────────────────────────
        List<String> triggeredRuleNames = new ArrayList<>();
        int totalScore = 0;

        for (FraudRule rule : fraudRules) {
            RuleResult result = rule.evaluate(transaction);

            if (result.triggered()) {
                triggeredRuleNames.add(rule.getRuleName());
                totalScore += result.score();
                log.info("Rule {} triggered for TXN {} | Score: +{} | Reason: {}",
                        rule.getRuleName(), transaction.getReferenceId(),
                        result.score(), result.reason());
            }
        }

        // Cap score at 100 for readability (multiple rules can exceed 100 combined)
        totalScore = Math.min(totalScore, 100);

        // ── 2. Classify risk level ────────────────────────────────────────────
        RiskLevel riskLevel = classifyRisk(totalScore);

        log.info("TXN {} | Score: {} | Risk: {} | Rules: {}",
                transaction.getReferenceId(), totalScore, riskLevel, triggeredRuleNames);

        // ── 3. Determine action ───────────────────────────────────────────────
        String actionTaken = determineAction(riskLevel);

        // ── 4. Save the evaluation ────────────────────────────────────────────
        FraudEvaluation evaluation = FraudEvaluation.builder()
                .transaction(transaction)
                .riskScore(totalScore)
                .riskLevel(riskLevel)
                .rulesTriggered(triggeredRuleNames)
                .actionTaken(actionTaken)
                .build();

        evaluation = fraudEvaluationRepository.save(evaluation);

        // ── 5. Take action based on risk level ────────────────────────────────
        switch (riskLevel) {
            case LOW -> {
                // Nothing extra needed
                log.info("TXN {} → LOW risk. Proceeding normally.", transaction.getReferenceId());
            }
            case MEDIUM -> {
                // Alert the user, but let the transfer proceed
                alertService.createAlert(
                        transaction, accountOwner, AlertType.MEDIUM_RISK,
                        "Your transfer of " + transaction.getAmount() + " "
                        + transaction.getCurrency() + " was flagged as medium risk. "
                        + "Rules triggered: " + String.join(", ", triggeredRuleNames));
                log.info("TXN {} → MEDIUM risk. Alert created.", transaction.getReferenceId());
                eventProducer.publishFraudDetected(buildFraudEvent(
                        transaction, accountOwner, totalScore, riskLevel, actionTaken, triggeredRuleNames, null));
            }
            case HIGH -> {
                // Alert the user AND open a fraud case for admin review
                alertService.createAlert(
                        transaction, accountOwner, AlertType.HIGH_RISK,
                        "Your transfer of " + transaction.getAmount() + " "
                        + transaction.getCurrency() + " was flagged as high risk "
                        + "and is under review. Rules triggered: "
                        + String.join(", ", triggeredRuleNames));
                FraudCase fraudCase = fraudCaseService.openCase(transaction, evaluation);
                FraudEvent fraudEvent = buildFraudEvent(
                        transaction, accountOwner, totalScore, riskLevel, actionTaken, triggeredRuleNames, fraudCase.getId());
                eventProducer.publishFraudDetected(fraudEvent);
                eventProducer.publishFraudCaseCreated(fraudEvent);
                log.warn("TXN {} → HIGH risk. Alert + fraud case created.", transaction.getReferenceId());
            }
            case CRITICAL -> {
                // Alert AND block — throw exception to stop the transfer
                alertService.createAlert(
                        transaction, accountOwner, AlertType.TRANSACTION_BLOCKED,
                        "Your transfer of " + transaction.getAmount() + " "
                        + transaction.getCurrency() + " was BLOCKED due to high fraud risk. "
                        + "Contact support if this was a legitimate transaction. "
                        + "Rules triggered: " + String.join(", ", triggeredRuleNames));
                eventProducer.publishFraudDetected(buildFraudEvent(
                        transaction, accountOwner, totalScore, riskLevel, actionTaken, triggeredRuleNames, null));
                log.warn("TXN {} → CRITICAL risk. Transfer BLOCKED.", transaction.getReferenceId());
                throw new TransactionBlockedException(totalScore, riskLevel, triggeredRuleNames);
            }
        }

        return evaluation;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private FraudEvent buildFraudEvent(
            Transaction transaction,
            User accountOwner,
            int score,
            RiskLevel riskLevel,
            String actionTaken,
            List<String> triggeredRules,
            Long caseId) {
        return FraudEvent.builder()
                .transactionId(transaction.getId())
                .referenceId(transaction.getReferenceId().toString())
                .userId(accountOwner.getId())
                .userEmail(accountOwner.getEmail())
                .riskScore(score)
                .riskLevel(riskLevel.name())
                .actionTaken(actionTaken)
                .rulesTriggered(triggeredRules)
                .caseId(caseId)
                .timestamp(LocalDateTime.now())
                .build();
    }

    private RiskLevel classifyRisk(int score) {
        if (score >= CRITICAL_THRESHOLD) return RiskLevel.CRITICAL;
        if (score >= HIGH_THRESHOLD)     return RiskLevel.HIGH;
        if (score >= MEDIUM_THRESHOLD)   return RiskLevel.MEDIUM;
        return RiskLevel.LOW;
    }

    private String determineAction(RiskLevel riskLevel) {
        return switch (riskLevel) {
            case LOW      -> "APPROVED";
            case MEDIUM,
                 HIGH     -> "FLAGGED";
            case CRITICAL -> "BLOCKED";
        };
    }
}
