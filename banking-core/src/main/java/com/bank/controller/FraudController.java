package com.bank.controller;

import com.bank.dto.request.UpdateFraudCaseRequest;
import com.bank.dto.response.AlertResponse;
import com.bank.dto.response.FraudCaseResponse;
import com.bank.dto.response.FraudEvaluationResponse;
import com.bank.exception.AccountOperationException;
import com.bank.model.FraudCaseStatus;
import com.bank.model.Transaction;
import com.bank.model.User;
import com.bank.repository.FraudEvaluationRepository;
import com.bank.repository.TransactionRepository;
import com.bank.service.AlertService;
import com.bank.service.FraudCaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * FraudController — endpoints for fraud detection data.
 *
 * Two groups of endpoints:
 *
 *  USER endpoints:
 *    GET /api/v1/alerts                   → my alerts
 *    PATCH /api/v1/alerts/{id}/read       → mark alert as read
 *    PATCH /api/v1/alerts/read-all        → mark all my alerts as read
 *
 *  ADMIN-only endpoints (@PreAuthorize("hasRole('ADMIN')")):
 *    GET  /api/v1/admin/fraud-cases       → list all cases by status
 *    GET  /api/v1/admin/fraud-cases/{id}  → one case details
 *    PATCH /api/v1/admin/fraud-cases/{id} → update case status
 *    GET  /api/v1/admin/transactions/{id}/fraud-evaluation → fraud report for a transaction
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Fraud Detection", description = "Fraud alerts and case management")
public class FraudController {

    private final AlertService alertService;
    private final FraudCaseService fraudCaseService;
    private final FraudEvaluationRepository fraudEvaluationRepository;
    private final TransactionRepository transactionRepository;

    // ── USER: Alert Endpoints ─────────────────────────────────────────────────

    @GetMapping("/alerts")
    @Operation(summary = "Get my fraud alerts (paginated)")
    public ResponseEntity<Page<AlertResponse>> getMyAlerts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User currentUser
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(
                alertService.getAlertsForUser(currentUser, pageable)
                            .map(AlertResponse::from));
    }

    @GetMapping("/alerts/unread-count")
    @Operation(summary = "Get count of unread alerts")
    public ResponseEntity<Long> getUnreadCount(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(alertService.getUnreadCount(currentUser));
    }

    @PatchMapping("/alerts/{id}/read")
    @Operation(summary = "Mark a specific alert as read")
    public ResponseEntity<Void> markAlertRead(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        alertService.markAlertAsRead(id, currentUser);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/alerts/read-all")
    @Operation(summary = "Mark all my alerts as read")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal User currentUser) {
        alertService.markAllAsRead(currentUser);
        return ResponseEntity.noContent().build();
    }

    // ── ADMIN: Fraud Case Endpoints ───────────────────────────────────────────

    @GetMapping("/admin/fraud-cases")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List fraud cases by status [ADMIN]")
    public ResponseEntity<Page<FraudCaseResponse>> getFraudCases(
            @RequestParam(defaultValue = "OPEN") FraudCaseStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(
                fraudCaseService.getCasesByStatus(status, pageable)
                                .map(FraudCaseResponse::from));
    }

    @GetMapping("/admin/fraud-cases/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get a specific fraud case [ADMIN]")
    public ResponseEntity<FraudCaseResponse> getFraudCase(@PathVariable Long id) {
        return ResponseEntity.ok(FraudCaseResponse.from(fraudCaseService.getCaseById(id)));
    }

    @PatchMapping("/admin/fraud-cases/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update fraud case status [ADMIN]")
    public ResponseEntity<FraudCaseResponse> updateFraudCase(
            @PathVariable Long id,
            @Valid @RequestBody UpdateFraudCaseRequest request,
            @AuthenticationPrincipal User admin
    ) {
        return ResponseEntity.ok(
                FraudCaseResponse.from(fraudCaseService.updateCase(id, request, admin)));
    }

    @GetMapping("/admin/fraud-cases/stats")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get fraud case summary stats [ADMIN]")
    public ResponseEntity<?> getStats() {
        return ResponseEntity.ok(java.util.Map.of(
                "openCases", fraudCaseService.getOpenCaseCount()
        ));
    }

    // ── ADMIN: Fraud Evaluation for a Transaction ─────────────────────────────

    @GetMapping("/admin/transactions/{referenceId}/fraud-evaluation")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get fraud evaluation report for a transaction [ADMIN]")
    public ResponseEntity<FraudEvaluationResponse> getFraudEvaluation(
            @PathVariable String referenceId
    ) {
        Transaction transaction = transactionRepository
                .findByReferenceId(UUID.fromString(referenceId))
                .orElseThrow(() -> new AccountOperationException(
                    "Transaction not found: " + referenceId));

        return fraudEvaluationRepository.findByTransaction(transaction)
                .map(FraudEvaluationResponse::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
