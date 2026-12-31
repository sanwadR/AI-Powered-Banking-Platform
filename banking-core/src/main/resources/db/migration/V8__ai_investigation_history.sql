-- ============================================================
-- V8: Phase 7 — GenAI Fraud Investigation Conversation History
--
-- Stores multi-turn chat messages per investigation session so:
--   1. Follow-up questions ("What about the sender account?") keep context
--   2. Compliance teams have a permanent audit trail of analyst queries
-- ============================================================

CREATE TABLE ai_investigation_messages (
    id             BIGSERIAL    PRIMARY KEY,
    session_id     VARCHAR(100) NOT NULL,
    user_id        BIGINT       NOT NULL REFERENCES users(id),
    transaction_id BIGINT       REFERENCES transactions(id),
    role           VARCHAR(20)  NOT NULL CHECK (role IN ('user', 'assistant')),
    content        TEXT         NOT NULL,
    provider       VARCHAR(30),
    created_at     TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_ai_messages_session ON ai_investigation_messages(session_id, created_at);
