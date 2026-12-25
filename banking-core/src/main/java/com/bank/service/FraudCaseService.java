package com.bank.service;

import com.bank.dto.request.UpdateFraudCaseRequest;
import com.bank.exception.AccountOperationException;
import com.bank.model.*;
import com.bank.repository.FraudCaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * FraudCaseService — manages the lifecycle of fraud investigation cases.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FraudCaseService {

    private final FraudCaseRepository fraudCaseRepository;

    @Transactional
    public FraudCase openCase(Transaction transaction, FraudEvaluation evaluation) {
        FraudCase fraudCase = FraudCase.builder()
                .transaction(transaction)
                .evaluation(evaluation)
                .status(FraudCaseStatus.OPEN)
                .build();

        FraudCase saved = fraudCaseRepository.save(fraudCase);
        log.warn("Fraud case #{} opened for TXN {} | Score: {} | Level: {}",
                saved.getId(), transaction.getReferenceId(),
                evaluation.getRiskScore(), evaluation.getRiskLevel());
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<FraudCase> getCasesByStatus(FraudCaseStatus status, Pageable pageable) {
        return fraudCaseRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
    }

    @Transactional(readOnly = true)
    public FraudCase getCaseById(Long id) {
        return fraudCaseRepository.findById(id)
                .orElseThrow(() -> new AccountOperationException("Fraud case not found: " + id));
    }

    @Transactional
    public FraudCase updateCase(Long id, UpdateFraudCaseRequest request, User admin) {
        FraudCase fraudCase = getCaseById(id);

        fraudCase.setStatus(request.getStatus());
        fraudCase.setAssignedTo(admin);

        if (request.getNotes() != null) {
            fraudCase.setInvestigatorNotes(request.getNotes());
        }

        // If resolved, set resolution timestamp
        if (request.getStatus() == FraudCaseStatus.CONFIRMED_FRAUD
                || request.getStatus() == FraudCaseStatus.FALSE_POSITIVE) {
            fraudCase.setResolvedAt(LocalDateTime.now());
        }

        FraudCase saved = fraudCaseRepository.save(fraudCase);
        log.info("Fraud case #{} updated to {} by {}", id, request.getStatus(), admin.getEmail());
        return saved;
    }

    @Transactional(readOnly = true)
    public long getOpenCaseCount() {
        return fraudCaseRepository.countByStatus(FraudCaseStatus.OPEN);
    }
}
