package com.bank.fraud.rules;

import com.bank.fraud.FraudRule;
import com.bank.fraud.RuleResult;
import com.bank.model.Transaction;
import com.bank.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DormantReactivationRule — flags accounts that had no activity for 90+ days
 * and are now suddenly making transfers.
 *
 * Why suspicious: Fraudsters often target old, forgotten accounts that the
 * owner is no longer actively monitoring. A dormant account suddenly sending
 * money is a signal that the account may have been compromised.
 *
 * Score: +20 points
 */
@Component
@RequiredArgsConstructor
public class DormantReactivationRule implements FraudRule {

    private final TransactionRepository transactionRepository;

    private static final int DORMANT_DAYS = 90;
    private static final int SCORE = 20;

    @Override
    public RuleResult evaluate(Transaction transaction) {
        LocalDateTime ninetyDaysAgo = LocalDateTime.now().minusDays(DORMANT_DAYS);

        // Check if there were any transactions from this account in the last 90 days
        List<Transaction> recentActivity = transactionRepository
                .findRecentTransactionsFromAccount(
                        transaction.getSourceAccount(),
                        ninetyDaysAgo);

        // If no activity in 90 days (the current transaction would be the only one)
        // recentActivity will contain only the current transaction, so size <= 1 means dormant
        if (recentActivity.size() <= 1) {
            return RuleResult.triggered(SCORE,
                "Account " + transaction.getSourceAccount().getAccountNumber()
                + " had no activity for " + DORMANT_DAYS + "+ days before this transfer");
        }
        return RuleResult.notTriggered();
    }

    @Override
    public String getRuleName() {
        return "DORMANT_REACTIVATION";
    }
}
