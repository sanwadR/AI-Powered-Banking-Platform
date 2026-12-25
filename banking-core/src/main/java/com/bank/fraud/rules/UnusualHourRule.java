package com.bank.fraud.rules;

import com.bank.fraud.FraudRule;
import com.bank.fraud.RuleResult;
import com.bank.model.Transaction;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

/**
 * UnusualHourRule — flags transactions made between 1:00 AM and 5:00 AM.
 *
 * Why suspicious: Most unauthorized account access and fraudulent transfers
 * happen at night when victims are asleep and less likely to notice immediately.
 *
 * Score: +20 points
 */
@Component
public class UnusualHourRule implements FraudRule {

    private static final LocalTime START = LocalTime.of(1, 0);  // 1:00 AM
    private static final LocalTime END   = LocalTime.of(5, 0);  // 5:00 AM
    private static final int SCORE = 20;

    @Override
    public RuleResult evaluate(Transaction transaction) {
        LocalTime txnTime = transaction.getCreatedAt().toLocalTime();

        // Is the time between 1:00 AM and 5:00 AM?
        if (!txnTime.isBefore(START) && txnTime.isBefore(END)) {
            return RuleResult.triggered(SCORE,
                "Transaction created at unusual hour: " + txnTime
                + " (suspicious window: 01:00–05:00)");
        }
        return RuleResult.notTriggered();
    }

    @Override
    public String getRuleName() {
        return "UNUSUAL_HOUR";
    }
}
