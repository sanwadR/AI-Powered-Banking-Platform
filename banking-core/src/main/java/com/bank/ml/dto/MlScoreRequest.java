package com.bank.ml.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MlScoreRequest — the 8 engineered features sent to the Python ML sidecar (POST /score).
 * Field names use snake_case via @JsonProperty to match FastAPI's Pydantic model.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MlScoreRequest {

    @JsonProperty("amount_zscore")
    private double amountZscore;

    @JsonProperty("hour_of_day")
    private int hourOfDay;

    @JsonProperty("is_weekend")
    private int isWeekend;

    @JsonProperty("account_age_days")
    private long accountAgeDays;

    @JsonProperty("txn_count_1h")
    private long txnCount1h;

    @JsonProperty("txn_count_24h")
    private long txnCount24h;

    @JsonProperty("amount_vs_avg")
    private double amountVsAvg;

    @JsonProperty("recipient_seen_before")
    private int recipientSeenBefore;
}
