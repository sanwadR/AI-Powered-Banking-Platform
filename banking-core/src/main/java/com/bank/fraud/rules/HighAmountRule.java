package com.bank.fraud.rules;

import com.bank.fraud.FraudRule;
import com.bank.fraud.RuleResult;
import com.bank.model.Transaction;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * HighAmountRule — flags transactions above $10,000.
 *
 * Why suspicious: Large amounts are used in money laundering.
 * Regulators (e.g., FinCEN in the US) require banks to report transactions
 * above $10,000 — this is called a CTR (Currency Transaction Report).
 *
 * Score: +30 points
 */
@Component
public class HighAmountRule implements FraudRule {

    private static final BigDecimal THRESHOLD = new BigDecimal("10000.00");
    private static final int SCORE = 30;

    @Override
    public RuleResult evaluate(Transaction transaction) {
        if (transaction.getAmount().compareTo(THRESHOLD) > 0) {
            return RuleResult.triggered(SCORE,
                "Amount " + transaction.getAmount() + " exceeds threshold of " + THRESHOLD);
        }
        return RuleResult.notTriggered();
    }

    @Override
    public String getRuleName() {
        return "HIGH_AMOUNT";
    }
}
