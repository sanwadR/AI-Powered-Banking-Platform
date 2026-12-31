package com.bank.ai.tools;

import com.bank.model.*;
import com.bank.repository.AccountRepository;
import com.bank.repository.FraudCaseRepository;
import com.bank.repository.FraudEvaluationRepository;
import com.bank.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * FraudInvestigationTools — safe, read-only database lookup methods that
 * ground the GenAI Fraud Investigation Assistant in verified live facts.
 *
 * The AI NEVER executes SQL or mutates data directly — it can only read
 * structured maps produced by these pre-approved methods.
 */
@Component
@RequiredArgsConstructor
public class FraudInvestigationTools {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final FraudEvaluationRepository fraudEvaluationRepository;
    private final FraudCaseRepository fraudCaseRepository;

    /**
     * Tool 1: Fetches safe, read-only details for a single transaction.
     * Converts the JPA entity to a plain Map so only approved fields are shared with the LLM.
     */
    @Transactional(readOnly = true)
    public Optional<Map<String, Object>> getTransaction(Long transactionId) {
        return transactionRepository.findById(transactionId).map(txn -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", txn.getId());
            m.put("referenceId", txn.getReferenceId().toString());
            m.put("type", txn.getTransactionType().name());
            m.put("status", txn.getStatus().name());
            m.put("amount", txn.getAmount().toPlainString());
            m.put("currency", txn.getCurrency());
            m.put("sourceAccount", txn.getSourceAccount().getAccountNumber());
            m.put("sourceAccountStatus", txn.getSourceAccount().getStatus().name());
            m.put("targetAccount", txn.getTargetAccount().getAccountNumber());
            m.put("description", txn.getDescription() != null ? txn.getDescription() : "");
            m.put("createdAt", txn.getCreatedAt().toString());
            return m;
        });
    }

    /**
     * Tool 2: Fetches the fraud evaluation (ruleScore, mlScore, final riskScore,
     * modelVersion, riskLevel, actionTaken, and rulesTriggered) for a transaction.
     */
    @Transactional(readOnly = true)
    public Optional<Map<String, Object>> getFraudEvaluation(Long transactionId) {
        return transactionRepository.findById(transactionId)
                .flatMap(fraudEvaluationRepository::findByTransaction)
                .map(eval -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("finalRiskScore", eval.getRiskScore());
                    m.put("ruleScore", eval.getRuleScore());
                    m.put("mlScore", eval.getMlScore());
                    m.put("modelVersion", eval.getModelVersion());
                    m.put("riskLevel", eval.getRiskLevel().name());
                    m.put("actionTaken", eval.getActionTaken());
                    m.put("rulesTriggered", eval.getRulesTriggered() != null ? eval.getRulesTriggered() : List.of());
                    m.put("evaluatedAt", eval.getEvaluatedAt().toString());
                    return m;
                });
    }

    /**
     * Tool 3: Fetches up to 10 recent outgoing transactions for an account
     * over the last N days (used to spot bursts or unusual patterns).
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAccountHistory(String accountNumber, int days) {
        return accountRepository.findByAccountNumber(accountNumber)
                .map(account -> {
                    LocalDateTime since = LocalDateTime.now().minusDays(Math.max(days, 1));
                    List<Transaction> txns = transactionRepository.findRecentTransactionsFromAccount(account, since);
                    return txns.stream().limit(10).map(txn -> {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", txn.getId());
                        m.put("amount", txn.getAmount().toPlainString());
                        m.put("currency", txn.getCurrency());
                        m.put("targetAccount", txn.getTargetAccount().getAccountNumber());
                        m.put("status", txn.getStatus().name());
                        m.put("createdAt", txn.getCreatedAt().toString());
                        return m;
                    }).toList();
                })
                .orElse(List.of());
    }

    /**
     * Tool 4: Fetches up to 5 recent fraud cases with the same RiskLevel
     * so the analyst/AI can compare against similar past incidents.
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getSimilarCases(RiskLevel riskLevel) {
        List<FraudCase> cases = fraudCaseRepository.findByRiskLevelOrderByCreatedAtDesc(
                riskLevel, PageRequest.of(0, 5));
        return cases.stream().map(c -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("caseId", c.getId());
            m.put("transactionId", c.getTransaction().getId());
            m.put("status", c.getStatus().name());
            m.put("riskScore", c.getEvaluation().getRiskScore());
            m.put("riskLevel", c.getEvaluation().getRiskLevel().name());
            m.put("rulesTriggered", c.getEvaluation().getRulesTriggered() != null
                    ? c.getEvaluation().getRulesTriggered() : List.of());
            m.put("createdAt", c.getCreatedAt().toString());
            return m;
        }).toList();
    }

    @Transactional(readOnly = true)
    public Optional<Transaction> findTransactionEntity(Long transactionId) {
        return transactionRepository.findById(transactionId);
    }
}
