package com.bank.exception;

import com.bank.model.RiskLevel;
import lombok.Getter;

import java.util.List;

/**
 * TransactionBlockedException — thrown when a transaction is blocked by the fraud engine.
 *
 * Only thrown for CRITICAL risk level (score 81+).
 * The GlobalExceptionHandler catches this and returns a 422 HTTP response
 * with the reason why the transaction was blocked.
 *
 * Extends RuntimeException so it can propagate without being declared on every method.
 */
@Getter
public class TransactionBlockedException extends RuntimeException {

    private final int riskScore;
    private final RiskLevel riskLevel;
    private final List<String> rulesTriggered;

    public TransactionBlockedException(int riskScore, RiskLevel riskLevel, List<String> rulesTriggered) {
        super("Transaction blocked by fraud detection. Risk score: " + riskScore
              + " (" + riskLevel + "). Rules triggered: " + rulesTriggered);
        this.riskScore = riskScore;
        this.riskLevel = riskLevel;
        this.rulesTriggered = rulesTriggered;
    }
}
