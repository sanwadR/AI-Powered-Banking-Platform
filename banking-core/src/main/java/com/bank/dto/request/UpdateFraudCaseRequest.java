package com.bank.dto.request;

import com.bank.model.FraudCaseStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;

/**
 * Request body for updating a fraud case status (admin only).
 */
@Getter
public class UpdateFraudCaseRequest {

    @NotNull(message = "Status is required")
    private FraudCaseStatus status;

    private String notes;   // Optional investigation notes from admin
}
