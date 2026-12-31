package com.bank.ai.controller;

import com.bank.ai.dto.AiInvestigateRequest;
import com.bank.ai.dto.AiInvestigateResponse;
import com.bank.ai.dto.AiMessageDto;
import com.bank.ai.service.AiInvestigationService;
import com.bank.model.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * AiInvestigationController — Phase 7 ADMIN-only endpoints for the GenAI
 * Fraud Investigation Assistant.
 */
@RestController
@RequestMapping("/api/v1/admin/ai")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "AI Fraud Investigator", description = "GenAI assistant for ADMIN fraud analysts (Phase 7)")
public class AiInvestigationController {

    private final AiInvestigationService aiInvestigationService;

    /** Entry point for asking the AI analyst a question (also handles follow-ups via sessionId). */
    @PostMapping("/investigate")
    @Operation(
        summary = "Ask the AI fraud investigator a question [ADMIN]",
        description = "Supports multi-turn conversations via sessionId and grounds answers in verified DB data. Falls back to LOCAL_FALLBACK if GEMINI_API_KEY is not set."
    )
    public ResponseEntity<AiInvestigateResponse> investigate(
            @Valid @RequestBody AiInvestigateRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(aiInvestigationService.investigate(request, currentUser));
    }

    /** Returns every saved user/assistant message for the given session in chronological order. */
    @GetMapping("/sessions/{sessionId}")
    @Operation(summary = "Get full conversation history for an investigation session [ADMIN]")
    public ResponseEntity<List<AiMessageDto>> getSessionHistory(@PathVariable String sessionId) {
        return ResponseEntity.ok(aiInvestigationService.getSessionHistory(sessionId));
    }

    /** Deletes all stored messages for the given session from PostgreSQL. */
    @DeleteMapping("/sessions/{sessionId}")
    @Operation(summary = "Delete conversation history for an investigation session [ADMIN]")
    public ResponseEntity<Void> deleteSession(@PathVariable String sessionId) {
        aiInvestigationService.deleteSessionHistory(sessionId);
        return ResponseEntity.noContent().build();
    }
}
