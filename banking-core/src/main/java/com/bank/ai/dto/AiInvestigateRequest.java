package com.bank.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiInvestigateRequest {

    /** Optional session ID for multi-turn memory; a new UUID is generated if omitted. */
    @Size(max = 100)
    private String sessionId;

    /** Optional transaction ID to ground the investigation on a specific transfer. */
    private Long transactionId;

    /** Analyst's natural-language question. */
    @NotBlank(message = "Question is required")
    @Size(max = 2000, message = "Question must be 2000 characters or less")
    private String question;
}
