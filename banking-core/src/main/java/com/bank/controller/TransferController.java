package com.bank.controller;

import com.bank.dto.request.TransferRequest;
import com.bank.dto.response.TransactionResponse;
import com.bank.model.User;
import com.bank.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * TransferController — Phase 2 version.
 *
 * New: accepts an optional "Idempotency-Key" header on POST /transfers.
 *
 * How to use the Idempotency-Key:
 *   1. Generate a UUID before sending the request
 *   2. Include it as a header: Idempotency-Key: <your-uuid>
 *   3. If the request times out or you're unsure it went through,
 *      resend the SAME request with the SAME key
 *   4. You'll get the original result back — no double charge
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Transfers", description = "Money transfers and transaction history")
@SecurityRequirement(name = "bearerAuth")
public class TransferController {

    private final TransferService transferService;

    /**
     * POST /api/v1/transfers
     *
     * @RequestHeader(required = false) → Idempotency-Key is OPTIONAL.
     *   Provided  → duplicate protection enabled
     *   Not provided → processed normally (no protection)
     */
    @PostMapping("/transfers")
    @Operation(
        summary = "Transfer money between two accounts",
        description = "Include 'Idempotency-Key' header (UUID) to prevent duplicate charges on retry."
    )
    public ResponseEntity<TransactionResponse> transfer(
            @Valid @RequestBody TransferRequest request,
            @Parameter(description = "Unique UUID to prevent duplicate processing on retry")
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal User currentUser,
            HttpServletRequest httpRequest
    ) {
        TransactionResponse response = transferService.transfer(
                request, currentUser, idempotencyKey, httpRequest.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** GET /api/v1/transfers/{id} */
    @GetMapping("/transfers/{id}")
    @Operation(summary = "Get a transaction by ID")
    public ResponseEntity<TransactionResponse> getTransaction(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(transferService.getTransaction(id, currentUser));
    }

    /** GET /api/v1/accounts/{accountNumber}/transactions?page=0&size=20 */
    @GetMapping("/accounts/{accountNumber}/transactions")
    @Operation(summary = "Get paginated transaction history for an account")
    public ResponseEntity<Page<TransactionResponse>> getTransactionHistory(
            @PathVariable String accountNumber,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal User currentUser
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(
                transferService.getTransactionHistory(accountNumber, currentUser, pageable));
    }
}
