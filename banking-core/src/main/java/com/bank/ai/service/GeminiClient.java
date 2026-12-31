package com.bank.ai.service;

import com.bank.ai.model.AiInvestigationMessage;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.*;

/**
 * GeminiClient — lightweight HTTP client calling the Google Gemini REST API
 * using Spring Boot's built-in RestClient.
 *
 * Reads API key from environment variable GEMINI_API_KEY (never hardcoded).
 * Returns Optional.empty() when no key is configured or if the call fails,
 * so AiInvestigationService can degrade gracefully to LOCAL_FALLBACK.
 */
@Slf4j
@Component
public class GeminiClient {

    private final String apiKey;
    private final String model;
    private final RestClient restClient;

    public GeminiClient(
            @Value("${app.ai.api-key:}") String apiKey,
            @Value("${app.ai.model:gemini-3.5-flash-lite}") String model,
            @Value("${app.ai.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${app.ai.timeout-ms:15000}") int timeoutMs) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMs);
        requestFactory.setReadTimeout(timeoutMs);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    /** Returns true only when GEMINI_API_KEY was provided in the environment. */
    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    /**
     * Sends the system prompt, recent chat history, and latest grounded prompt to Gemini.
     * Returns Optional.empty() on missing key, timeout, or API error so callers fall back safely.
     */
    public Optional<String> generateResponse(
            String systemPrompt,
            List<AiInvestigationMessage> history,
            String groundedUserPrompt) {
        if (!isConfigured()) {
            return Optional.empty();
        }

        try {
            List<Map<String, Object>> contents = new ArrayList<>();

            // Replay prior turns so the LLM remembers conversation context
            for (AiInvestigationMessage msg : history) {
                String geminiRole = "assistant".equals(msg.getRole()) ? "model" : "user";
                contents.add(Map.of(
                        "role", geminiRole,
                        "parts", List.of(Map.of("text", msg.getContent()))
                ));
            }

            // Append the latest grounded analyst question
            contents.add(Map.of(
                    "role", "user",
                    "parts", List.of(Map.of("text", groundedUserPrompt))
            ));

            // Build Gemini's request payload (system instructions + multi-turn messages + settings)
            Map<String, Object> body = Map.of(
                    "system_instruction", Map.of(
                            "parts", List.of(Map.of("text", systemPrompt))
                    ),
                    "contents", contents,
                    "generationConfig", Map.of(
                            "temperature", 0.2,       // Lower = more factual, less creative guessing
                            "maxOutputTokens", 800
                    )
            );

            JsonNode response = restClient.post()
                    .uri("/models/{model}:generateContent?key={key}", model, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            if (response != null
                    && response.has("candidates")
                    && response.get("candidates").isArray()
                    && !response.get("candidates").isEmpty()) {
                JsonNode textNode = response.get("candidates")
                        .get(0)
                        .path("content")
                        .path("parts")
                        .path(0)
                        .path("text");
                if (!textNode.isMissingNode() && !textNode.asText().isBlank()) {
                    return Optional.of(textNode.asText().trim());
                }
            }

            log.warn("Gemini API returned an unexpected/empty response body");
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Gemini API call failed — falling back to local summary: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
