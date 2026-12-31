-- ============================================================
-- V7: Phase 6 — ML Fraud Scoring Metadata
--
-- Stores the breakdown between:
--   rule_score    → score from the 7 Phase 3 rules (0–100)
--   ml_score      → score from the Python ML sidecar (0–100, NULL on fallback)
--   model_version → e.g. "rf-v1" or "FALLBACK_RULES_ONLY"
--
-- risk_score continues to hold the final combined decision score:
--   0.4 * rule_score + 0.6 * ml_score  (or rule_score if ML unavailable)
-- ============================================================

ALTER TABLE fraud_evaluations
    ADD COLUMN rule_score    INTEGER,
    ADD COLUMN ml_score      INTEGER,
    ADD COLUMN model_version VARCHAR(50);

-- Backfill existing Phase 3 rows cleanly
UPDATE fraud_evaluations
SET rule_score = risk_score,
    model_version = 'RULES_ONLY_V1'
WHERE rule_score IS NULL;
