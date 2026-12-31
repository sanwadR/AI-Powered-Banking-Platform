package com.bank.ml;

import com.bank.ml.dto.MlScoreRequest;
import com.bank.ml.dto.MlScoreResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/**
 * MlScoringClient — HTTP client that calls the Python FastAPI ML sidecar (POST /score).
 *
 * Implements graceful degradation: if the ML service is disabled, down, or times out,
 * returns Optional.empty() so FraudDetectionService falls back cleanly to rules-only scoring.
 */
@Slf4j
@Component
public class MlScoringClient {

    private final boolean enabled;
    private final RestClient restClient;

    public MlScoringClient(
            @Value("${app.ml.enabled:true}") boolean enabled,
            @Value("${app.ml.url:http://localhost:8000}") String mlServiceUrl,
            @Value("${app.ml.timeout-ms:2000}") int timeoutMs) {
        this.enabled = enabled;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeoutMs);
        requestFactory.setReadTimeout(timeoutMs);

        this.restClient = RestClient.builder()
                .baseUrl(mlServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public Optional<MlScoreResponse> score(MlScoreRequest request) {
        if (!enabled) {
            return Optional.empty();
        }
        try {
            MlScoreResponse response = restClient.post()
                    .uri("/score")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(MlScoreResponse.class);
            return Optional.ofNullable(response);
        } catch (Exception e) {
            log.warn("ML scoring service unavailable — falling back to rule-based score: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
