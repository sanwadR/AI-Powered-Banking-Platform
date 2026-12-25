package com.bank.fraud;

/**
 * RuleResult — what a fraud rule returns after evaluating a transaction.
 *
 * This is a Java Record. Records are a feature added in Java 16.
 * A record is a class that:
 *   - Holds data (immutable)
 *   - Automatically generates constructor, getters, equals, hashCode, toString
 *   - Is written in one line instead of a full class with boilerplate
 *
 * Example usage:
 *   RuleResult result = new RuleResult(true, 30, "Amount exceeds $10,000 threshold");
 *   result.triggered()  → true
 *   result.score()      → 30
 *   result.reason()     → "Amount exceeds $10,000 threshold"
 *
 * Fields:
 *   triggered → did this rule fire? true/false
 *   score     → how many risk points this rule adds (0 if not triggered)
 *   reason    → human-readable explanation (stored in logs, shown to admins)
 */
public record RuleResult(boolean triggered, int score, String reason) {

    /**
     * Static factory method for a rule that did NOT fire.
     * Score is always 0 when a rule doesn't trigger.
     */
    public static RuleResult notTriggered() {
        return new RuleResult(false, 0, "Rule did not trigger");
    }

    /**
     * Static factory method for a rule that DID fire.
     *
     * @param score  how many points to add
     * @param reason why this rule fired (for logs and admin review)
     */
    public static RuleResult triggered(int score, String reason) {
        return new RuleResult(true, score, reason);
    }
}
