package com.bank.ai.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class AiInvestigateResponse {

    private String sessionId;
    private Long transactionId;
    private String answer;
    private List<String> toolsUsed;
    /** "GEMINI" when answered by the LLM, or "LOCAL_FALLBACK" when running without an API key / on failure */
    private String provider;
    private LocalDateTime timestamp;
}
