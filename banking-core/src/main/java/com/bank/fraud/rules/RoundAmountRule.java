package com.bank.fraud.rules;

import com.bank.fraud.FraudRule;
import com.bank.fraud.RuleResult;
import com.bank.model.Transaction;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * RoundAmountRule — flags transfers with perfectly round amounts.
 *
 * Why suspicious: Real-world purchases and bills almost always have odd amounts
 * ($47.83 for groceries, $123.45 for a bill). Round numbers like $500.00 or
 * $1000.00 suggest the amount was chosen deliberately.
 *
 * This is a known pattern in:
 *   - "Structuring" (money laundering in round amounts to avoid detection)
 *   - Card testing (fraudsters test stolen cards with round amounts first)
 *
 * We check: if amount % 10 == 0 (divisible by 10 with no remainder), it's round.
 * Examples: $500, $1000, $250 → flagged
 *           $483.72, $67.50  → not flagged
 *
 * Score: +10 points (lowest weight — round amounts alone aren't very suspicious)
 */
@Component
public class RoundAmountRule implements FraudRule {

    private static final int SCORE = 10;

    @Override
    public RuleResult evaluate(Transaction transaction) {
        BigDecimal amount = transaction.getAmount();

        // Check if the amount is divisible by 10 with no decimal remainder
        // stripTrailingZeros().scale() <= 0 means it's a whole number
        // Then check divisible by 10
        BigDecimal stripped = amount.stripTrailingZeros();
        boolean isRound = stripped.scale() <= 0
                && stripped.toBigInteger().mod(java.math.BigInteger.TEN)
                           .equals(java.math.BigInteger.ZERO);

        if (isRound) {
            return RuleResult.triggered(SCORE,
                "Amount " + amount + " is a suspiciously round number");
        }
        return RuleResult.notTriggered();
    }

    @Override
    public String getRuleName() {
        return "ROUND_AMOUNT";
    }
}
