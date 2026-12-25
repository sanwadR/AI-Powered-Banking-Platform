package com.bank.fraud;

import com.bank.model.Transaction;

/**
 * FraudRule — the interface (contract) that every fraud rule must implement.
 *
 * An interface in Java is like a job description:
 *   "Anyone who wants to be a FraudRule MUST be able to evaluate a transaction."
 *
 * Why use an interface here?
 *
 *   We have 7 rules. Instead of writing 7 separate "if" checks in the service,
 *   we make each rule a class that implements this interface.
 *   The FraudDetectionService can then hold a List<FraudRule> and run them all
 *   in a loop — without knowing or caring which specific rules are in the list.
 *
 *   This is called the Strategy Pattern:
 *     "Define a family of algorithms (rules), encapsulate each one, and make
 *      them interchangeable."
 *
 *   In Phase 5 (ML), we can add an ML-based rule class that also implements
 *   FraudRule — the FraudDetectionService doesn't need to change at all.
 */
public interface FraudRule {

    /**
     * Evaluate this rule against the given transaction.
     *
     * @param transaction the transaction being checked
     * @return a RuleResult containing: did it trigger? what score? what reason?
     */
    RuleResult evaluate(Transaction transaction);

    /**
     * The unique name of this rule.
     * Used for logging and storing which rules fired.
     * Example: "HIGH_AMOUNT", "UNUSUAL_HOUR"
     */
    String getRuleName();
}
