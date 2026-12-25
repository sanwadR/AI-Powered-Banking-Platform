-- ============================================================
-- V6: Phase 3 — Fraud Detection
--
-- 3 new tables:
--   1. fraud_evaluations  → result of every fraud check
--   2. fraud_cases        → cases opened for HIGH/CRITICAL transactions
--   3. alerts             → in-app notifications for flagged transactions
-- ============================================================

-- ─── 1. Fraud Evaluations ──────────────────────────────────────
-- Every transfer is evaluated by the fraud engine.
-- One row per transaction. Stores the final score, risk level,
-- which rules triggered, and what action was taken.
CREATE TABLE fraud_evaluations (
    id              BIGSERIAL    PRIMARY KEY,
    transaction_id  BIGINT       NOT NULL REFERENCES transactions(id),
    risk_score      INTEGER      NOT NULL CHECK (risk_score >= 0),
    risk_level      VARCHAR(20)  NOT NULL CHECK (risk_level IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    rules_triggered JSONB        NOT NULL DEFAULT '[]',  -- e.g. ["HIGH_AMOUNT","UNUSUAL_HOUR"]
    action_taken    VARCHAR(30)  NOT NULL,               -- APPROVED, FLAGGED, BLOCKED
    evaluated_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- Fast lookup by transaction (used when viewing a transaction's fraud report)
CREATE UNIQUE INDEX idx_fraud_eval_txn_id ON fraud_evaluations(transaction_id);

-- ─── 2. Fraud Cases ────────────────────────────────────────────
-- Created when a transaction scores HIGH or CRITICAL.
-- Admins review and resolve these cases.
CREATE TABLE fraud_cases (
    id                  BIGSERIAL    PRIMARY KEY,
    transaction_id      BIGINT       NOT NULL REFERENCES transactions(id),
    evaluation_id       BIGINT       NOT NULL REFERENCES fraud_evaluations(id),
    status              VARCHAR(30)  NOT NULL DEFAULT 'OPEN'
                            CHECK (status IN ('OPEN','UNDER_REVIEW','CONFIRMED_FRAUD','FALSE_POSITIVE')),
    assigned_to         BIGINT       REFERENCES users(id),   -- NULL until an admin takes it
    investigator_notes  TEXT,
    created_at          TIMESTAMP    NOT NULL DEFAULT NOW(),
    resolved_at         TIMESTAMP                            -- NULL until resolved
);

CREATE INDEX idx_fraud_cases_status ON fraud_cases(status);
CREATE INDEX idx_fraud_cases_txn    ON fraud_cases(transaction_id);

-- ─── 3. Alerts ─────────────────────────────────────────────────
-- In-app notifications. Created for MEDIUM, HIGH, and CRITICAL transactions.
-- Users can view their own alerts. Admins see all.
CREATE TABLE alerts (
    id              BIGSERIAL    PRIMARY KEY,
    transaction_id  BIGINT       NOT NULL REFERENCES transactions(id),
    user_id         BIGINT       NOT NULL REFERENCES users(id),
    alert_type      VARCHAR(50)  NOT NULL,   -- MEDIUM_RISK, HIGH_RISK, TRANSACTION_BLOCKED
    message         TEXT         NOT NULL,
    is_read         BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_alerts_user_id ON alerts(user_id);
CREATE INDEX idx_alerts_unread  ON alerts(user_id, is_read) WHERE is_read = FALSE;
