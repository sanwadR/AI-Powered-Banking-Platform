package com.bank.service;

import com.bank.dto.request.TransferRequest;
import com.bank.dto.response.TransactionResponse;
import com.bank.exception.AccountOperationException;
import com.bank.exception.InsufficientFundsException;
import com.bank.exception.TransactionBlockedException;
import com.bank.kafka.event.PaymentEvent;
import com.bank.kafka.producer.PaymentEventProducer;
import com.bank.model.*;
import com.bank.redis.service.BalanceCacheService;
import com.bank.redis.service.DistributedLockService;
import com.bank.redis.service.RateLimiterService;
import com.bank.repository.AccountRepository;
import com.bank.repository.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * TransferService — Phase 2 version with production reliability.
 *
 * What's new vs Phase 1:
 *
 *  1. IDEMPOTENCY
 *     Before processing, check if this exact request was seen before.
 *     If yes → return the stored result. Alice clicks "Pay" 10 times → charged once.
 *
 *  2. STATE MACHINE
 *     Transfer goes through INITIATED → PROCESSING → COMPLETED.
 *     Every step is recorded in the audit trail.
 *
 *  3. AUTO-RETRY (@Retryable)
 *     If two users transfer FROM the same account at the exact same millisecond,
 *     one will get an OptimisticLockingFailureException (the @Version field on Account).
 *     @Retryable catches it and automatically retries after a short delay.
 *     The user never sees an error — it just works.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransferService {

    private final AccountService accountService;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionStateMachineService stateMachine;
    private final IdempotencyService idempotencyService;
    private final FraudDetectionService fraudDetectionService;  // Phase 3
    private final PaymentEventProducer eventProducer;           // Phase 4
    private final BalanceCacheService balanceCacheService;      // Phase 5
    private final RateLimiterService rateLimiterService;        // Phase 5
    private final DistributedLockService distributedLockService;// Phase 5

    // ── TRANSFER ──────────────────────────────────────────────────────────────

    /**
     * @Retryable: If an OptimisticLockingFailureException is thrown
     * (two threads update the same account simultaneously), Spring waits
     * a random 100–200ms and retries this method up to 3 times total.
     *
     * The user never sees a failure from concurrent requests.
     */
    @Retryable(
        retryFor  = ObjectOptimisticLockingFailureException.class,
        maxAttempts = 3,
        backoff   = @Backoff(delay = 100, multiplier = 2, random = true)
    )
    @Transactional
    public TransactionResponse transfer(
            TransferRequest request,
            User requestingUser,
            String idempotencyKey,
            String requestPath) {

        // ─── 1. IDEMPOTENCY CHECK ─────────────────────────────────────────
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            var stored = idempotencyService.findStoredResponse(idempotencyKey, requestingUser);
            if (stored.isPresent()) {
                log.info("Duplicate request detected. Key: {}. Returning stored result.", idempotencyKey);
                try {
                    return deserializeResponse(stored.get());
                } catch (Exception e) {
                    log.warn("Could not parse stored response, reprocessing. Key: {}", idempotencyKey);
                }
            }
        }

        // ─── 1b. RATE LIMIT CHECK (Phase 5: Redis) ────────────────────────
        rateLimiterService.checkTransferRateLimit(requestingUser.getId());

        // ─── 1c. DISTRIBUTED LOCK (Phase 5: Redis) ────────────────────────
        String lockToken = distributedLockService.acquireAccountLock(request.getSourceAccountNumber());
        if (lockToken == null) {
            throw new AccountOperationException(
                    "Another transfer is currently in progress for account: "
                    + request.getSourceAccountNumber() + ". Please retry in a moment.");
        }

        try {

        // ─── 2. LOAD AND VALIDATE ─────────────────────────────────────────
        Account sourceAccount = accountService.findAccountByNumber(request.getSourceAccountNumber());
        Account targetAccount = accountService.findAccountByNumber(request.getTargetAccountNumber());

        if (!sourceAccount.getOwner().getId().equals(requestingUser.getId())) {
            throw new AccountOperationException(
                "You don't have permission to transfer from: " + request.getSourceAccountNumber());
        }
        if (sourceAccount.getId().equals(targetAccount.getId())) {
            throw new AccountOperationException("Source and target account must be different");
        }
        if (sourceAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountOperationException("Source account is not ACTIVE: " + sourceAccount.getStatus());
        }
        if (targetAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountOperationException("Target account is not ACTIVE: " + targetAccount.getStatus());
        }
        if (sourceAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new InsufficientFundsException(
                "Insufficient funds. Available: " + sourceAccount.getBalance()
                + ", Requested: " + request.getAmount());
        }

        // ─── 3. CREATE TRANSACTION IN PENDING STATE ───────────────────────
        Transaction transaction = Transaction.builder()
                .sourceAccount(sourceAccount)
                .targetAccount(targetAccount)
                .amount(request.getAmount())
                .currency(sourceAccount.getCurrency())
                .status(TransactionStatus.PENDING)
                .transactionType(TransactionType.TRANSFER)
                .description(request.getDescription())
                .build();

        transaction = transactionRepository.save(transaction);

        // Record first event: PENDING → INITIATED
        transaction = stateMachine.transition(transaction, TransactionStatus.INITIATED,
                "Transfer initiated by: " + requestingUser.getEmail());

        // Phase 4: publish payment.initiated event to Kafka
        eventProducer.publishPaymentInitiated(buildPaymentEvent(transaction, requestingUser, "Transfer initiated"));

        // ─── 4. MOVE TO PROCESSING ────────────────────────────────────────
        transaction = stateMachine.transition(transaction, TransactionStatus.PROCESSING,
                "Processing: deducting from source account");

        // ─── 4b. FRAUD DETECTION CHECK ────────────────────────────────────
        // Phase 3: evaluate the transaction against all fraud rules.
        // If CRITICAL → throws TransactionBlockedException → transfer stops HERE.
        // If LOW/MEDIUM/HIGH → evaluation saved, transfer continues.
        try {
            fraudDetectionService.evaluate(transaction, requestingUser);
        } catch (TransactionBlockedException e) {
            eventProducer.publishPaymentFailed(
                    buildPaymentEvent(transaction, requestingUser, "Blocked by fraud detection: " + e.getMessage()));
            throw e;
        }

        // ─── 5. MOVE MONEY ────────────────────────────────────────────────
        // If @Version detects a conflict here, @Retryable retries the whole method
        sourceAccount.setBalance(sourceAccount.getBalance().subtract(request.getAmount()));
        accountRepository.save(sourceAccount);

        targetAccount.setBalance(targetAccount.getBalance().add(request.getAmount()));
        accountRepository.save(targetAccount);

        // ─── 6. COMPLETE ──────────────────────────────────────────────────
        transaction.setCompletedAt(LocalDateTime.now());
        transaction = transactionRepository.save(transaction);
        transaction = stateMachine.transition(transaction, TransactionStatus.COMPLETED,
                "Transfer completed successfully");

        // Phase 4: publish payment.completed event to Kafka
        eventProducer.publishPaymentCompleted(buildPaymentEvent(transaction, requestingUser, "Transfer completed successfully"));

        // Phase 5: invalidate cached balances for both accounts
        balanceCacheService.evictBalance(sourceAccount.getAccountNumber());
        balanceCacheService.evictBalance(targetAccount.getAccountNumber());

        log.info("Transfer {} COMPLETED. {} {} from {} to {}",
                transaction.getReferenceId(), request.getAmount(), transaction.getCurrency(),
                sourceAccount.getAccountNumber(), targetAccount.getAccountNumber());

        TransactionResponse response = TransactionResponse.from(transaction);

        // ─── 7. STORE FOR IDEMPOTENCY ─────────────────────────────────────
        idempotencyService.storeResponse(idempotencyKey, requestingUser, requestPath, response);

        return response;
        } finally {
            distributedLockService.releaseAccountLock(request.getSourceAccountNumber(), lockToken);
        }
    }

    // ── QUERY METHODS ─────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactionHistory(
            String accountNumber, User requestingUser, Pageable pageable) {

        Account account = accountService.findAccountByNumber(accountNumber);
        if (!account.getOwner().getId().equals(requestingUser.getId())) {
            throw new AccountOperationException("You don't have access to this account");
        }
        return transactionRepository.findByAccount(account, pageable).map(TransactionResponse::from);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(Long id, User requestingUser) {
        Transaction txn = transactionRepository.findById(id)
                .orElseThrow(() -> new AccountOperationException("Transaction not found: " + id));

        boolean isOwner =
            txn.getSourceAccount().getOwner().getId().equals(requestingUser.getId())
         || txn.getTargetAccount().getOwner().getId().equals(requestingUser.getId());

        if (!isOwner) throw new AccountOperationException("You don't have access to this transaction");
        return TransactionResponse.from(txn);
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────

    private PaymentEvent buildPaymentEvent(Transaction txn, User user, String reason) {
        return PaymentEvent.builder()
                .transactionId(txn.getId())
                .referenceId(txn.getReferenceId().toString())
                .sourceAccountNumber(txn.getSourceAccount().getAccountNumber())
                .targetAccountNumber(txn.getTargetAccount().getAccountNumber())
                .amount(txn.getAmount())
                .currency(txn.getCurrency())
                .status(txn.getStatus().name())
                .userId(user.getId())
                .userEmail(user.getEmail())
                .reason(reason)
                .timestamp(LocalDateTime.now())
                .build();
    }

    private TransactionResponse deserializeResponse(String json) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper.readValue(json, TransactionResponse.class);
    }
}
