-- ============================================================
-- V5: Phase 2 — Payment Reliability
--
-- 3 changes:
--   1. Expand the transaction status constraint to include new Phase 2 states
--   2. Create idempotency_keys table  → prevents double payments
--   3. Create transaction_events table → full audit trail of state changes
-- ============================================================

-- ─── 1. Expand status constraint ──────────────────────────────
-- Drop the old constraint that only allowed PENDING, COMPLETED, FAILED
ALTER TABLE transactions DROP CONSTRAINT IF EXISTS chk_txn_status;

-- Add new constraint that includes all Phase 2 states
ALTER TABLE transactions ADD CONSTRAINT chk_txn_status
    CHECK (status IN ('PENDING','INITIATED','PROCESSING','COMPLETED','FAILED','REFUNDED'));

-- ─── 2. Idempotency Keys table ─────────────────────────────────
-- Stores the result of every payment request.
-- If the same key comes in again, return the stored result — no second charge.
--
-- How clients use it:
--   Request 1: POST /transfers  Idempotency-Key: abc-123  → processes, stores result
--   Request 2: POST /transfers  Idempotency-Key: abc-123  → returns stored result, skips processing
CREATE TABLE idempotency_keys (
    id              BIGSERIAL       PRIMARY KEY,
    idempotency_key VARCHAR(255)    UNIQUE NOT NULL,
    user_id         BIGINT          NOT NULL REFERENCES users(id),
    request_path    VARCHAR(500)    NOT NULL,
    response        TEXT            NOT NULL,      -- Original API response stored as JSON
    created_at      TIMESTAMP       NOT NULL DEFAULT NOW(),
    expires_at      TIMESTAMP       NOT NULL DEFAULT NOW() + INTERVAL '24 hours'
);

CREATE INDEX idx_idempotency_key ON idempotency_keys(idempotency_key);

-- ─── 3. Transaction Events table ───────────────────────────────
-- Every state change gets a row here (append-only, never updated).
-- Gives a complete timeline for every transaction.
--
-- Example for a successful transfer:
--   NULL       → INITIATED   "Transfer initiated by user"
--   INITIATED  → PROCESSING  "Processing started"
--   PROCESSING → COMPLETED   "Both accounts updated"
CREATE TABLE transaction_events (
    id             BIGSERIAL    PRIMARY KEY,
    transaction_id BIGINT       NOT NULL REFERENCES transactions(id),
    from_status    VARCHAR(20),                    -- NULL for the very first event
    to_status      VARCHAR(20)  NOT NULL,
    reason         TEXT,
    created_at     TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_txn_events_txn_id ON transaction_events(transaction_id);
