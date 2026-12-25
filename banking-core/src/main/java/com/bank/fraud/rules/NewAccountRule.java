package com.bank.fraud.rules;

import com.bank.fraud.FraudRule;
import com.bank.fraud.RuleResult;
import com.bank.model.Transaction;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * NewAccountRule — flags transactions from accounts created less than 30 days ago.
 *
 * Why suspicious: Fraudsters frequently open new accounts specifically to move
 * stolen money. Very new accounts making large transfers is a well-known pattern
 * used in "money mule" schemes.
 *
 * Score: +15 points
 */
@Component
public class NewAccountRule implements FraudRule {

    private static final int DAYS_THRESHOLD = 30;
    private static final int SCORE = 15;

    @Override
    public RuleResult evaluate(Transaction transaction) {
        LocalDateTime accountCreatedAt = transaction.getSourceAccount().getCreatedAt();
        long accountAgeInDays = ChronoUnit.DAYS.between(accountCreatedAt, LocalDateTime.now());

        if (accountAgeInDays < DAYS_THRESHOLD) {
            return RuleResult.triggered(SCORE,
                "Source account is only " + accountAgeInDays + " days old "
                + "(threshold: " + DAYS_THRESHOLD + " days)");
        }
        return RuleResult.notTriggered();
    }

    @Override
    public String getRuleName() {
        return "NEW_ACCOUNT";
    }
}
