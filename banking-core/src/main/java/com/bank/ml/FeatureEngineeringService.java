package com.bank.ml;

import com.bank.ml.dto.MlScoreRequest;
import com.bank.model.Account;
import com.bank.model.Transaction;
import com.bank.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * FeatureEngineeringService — converts a raw Transaction + account history
 * into the 8 numerical features expected by the Python ML fraud model.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeatureEngineeringService {

    private final TransactionRepository transactionRepository;

    public MlScoreRequest extractFeatures(Transaction transaction) {
        Account source = transaction.getSourceAccount();
        Account target = transaction.getTargetAccount();
        LocalDateTime now = transaction.getCreatedAt() != null
                ? transaction.getCreatedAt()
                : LocalDateTime.now();

        double amount = transaction.getAmount().doubleValue();

        // Historical outgoing amounts from this account (excluding the current transaction)
        List<BigDecimal> pastAmounts = transactionRepository.findCompletedAmountsFromAccount(source, transaction.getId());

        double avg = 0.0;
        double stdDev = 0.0;
        if (!pastAmounts.isEmpty()) {
            double sum = 0.0;
            for (BigDecimal a : pastAmounts) {
                sum += a.doubleValue();
            }
            avg = sum / pastAmounts.size();

            if (pastAmounts.size() >= 2) {
                double varianceSum = 0.0;
                for (BigDecimal a : pastAmounts) {
                    double diff = a.doubleValue() - avg;
                    varianceSum += diff * diff;
                }
                stdDev = Math.sqrt(varianceSum / pastAmounts.size());
            }
        }

        double amountZscore = stdDev > 0.0 ? (amount - avg) / stdDev : 0.0;
        double amountVsAvg  = avg > 0.0 ? amount / avg : 1.0;

        int hourOfDay = now.getHour();
        DayOfWeek day = now.getDayOfWeek();
        int isWeekend = (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) ? 1 : 0;

        long accountAgeDays = source.getCreatedAt() != null
                ? Math.max(0L, Duration.between(source.getCreatedAt(), now).toDays())
                : 0L;

        long txnCount1h = transactionRepository.countRecentFromAccountExcluding(
                source, now.minusHours(1), transaction.getId());
        long txnCount24h = transactionRepository.countRecentFromAccountExcluding(
                source, now.minusHours(24), transaction.getId());

        boolean seenBefore = transactionRepository.existsCompletedTransferBetween(
                source, target, transaction.getId());
        int recipientSeenBefore = seenBefore ? 1 : 0;

        MlScoreRequest request = MlScoreRequest.builder()
                .amountZscore(round2(amountZscore))
                .hourOfDay(hourOfDay)
                .isWeekend(isWeekend)
                .accountAgeDays(accountAgeDays)
                .txnCount1h(txnCount1h)
                .txnCount24h(txnCount24h)
                .amountVsAvg(round2(amountVsAvg))
                .recipientSeenBefore(recipientSeenBefore)
                .build();

        log.debug("Engineered ML features for TXN {}: {}", transaction.getReferenceId(), request);
        return request;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
