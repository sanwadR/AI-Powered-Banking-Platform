package com.bank.fraud.rules;

import com.bank.fraud.FraudRule;
import com.bank.fraud.RuleResult;
import com.bank.model.Transaction;
import org.springframework.stereotype.Component;

/**
 * CrossCurrencyRule — flags transfers between accounts with different currencies.
 *
 * Why suspicious: Cross-currency transfers are a common step in international
 * money laundering. The conversion adds complexity that makes tracing money harder.
 *
 * Score: +20 points
 */
@Component
public class CrossCurrencyRule implements FraudRule {

    private static final int SCORE = 20;

    @Override
    public RuleResult evaluate(Transaction transaction) {
        String sourceCurrency = transaction.getSourceAccount().getCurrency();
        String targetCurrency = transaction.getTargetAccount().getCurrency();

        if (!sourceCurrency.equalsIgnoreCase(targetCurrency)) {
            return RuleResult.triggered(SCORE,
                "Cross-currency transfer: " + sourceCurrency + " → " + targetCurrency);
        }
        return RuleResult.notTriggered();
    }

    @Override
    public String getRuleName() {
        return "CROSS_CURRENCY";
    }
}
