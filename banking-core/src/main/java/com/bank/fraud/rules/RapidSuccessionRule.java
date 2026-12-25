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
 * RapidSuccessionRule — flags accounts that make 3 or more transfers within 5 minutes.
 *
 * Why suspicious: Fraudsters who gain control of an account try to drain it
 * as fast as possible before the victim notices and freezes it. Multiple
 * transfers in a very short window is a strong signal of account takeover.
 *
 * Score: +25 points
 */
@Component
@RequiredArgsConstructor
public class RapidSuccessionRule implements FraudRule {

    private final TransactionRepository transactionRepository;

    private static final int WINDOW_MINUTES = 5;
    private static final int TRANSFER_THRESHOLD = 3;
    private static final int SCORE = 25;

    @Override
    public RuleResult evaluate(Transaction transaction) {
        LocalDateTime windowStart = LocalDateTime.now().minusMinutes(WINDOW_MINUTES);

        // Get all recent transactions from this source account
        List<Transaction> recentTransactions = transactionRepository
                .findRecentTransactionsFromAccount(
                        transaction.getSourceAccount(),
                        windowStart);

        // Subtract 1 because the current transaction is already saved and included
        int recentCount = recentTransactions.size();

        if (recentCount >= TRANSFER_THRESHOLD) {
            return RuleResult.triggered(SCORE,
                recentCount + " transactions from account "
                + transaction.getSourceAccount().getAccountNumber()
                + " in the last " + WINDOW_MINUTES + " minutes");
        }
        return RuleResult.notTriggered();
    }

    @Override
    public String getRuleName() {
        return "RAPID_SUCCESSION";
    }
}
