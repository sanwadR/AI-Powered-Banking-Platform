package com.bank.ml.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MlScoreResponse — JSON response returned by the Python ML sidecar (POST /score).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MlScoreResponse {

    @JsonProperty("fraud_probability")
    private double fraudProbability;

    @JsonProperty("ml_score")
    private int mlScore;

    @JsonProperty("model_version")
    private String modelVersion;
}
