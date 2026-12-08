-- PLAT-009: Market Data producer-owned finalized-candle outbox.
-- No consumer, broker, shared schema, or cross-service write is introduced.
CREATE TABLE market_data.market_price_outbox (
    event_id UUID PRIMARY KEY,
    schema_version INTEGER NOT NULL CHECK (schema_version = 1),
    event_type VARCHAR(100) NOT NULL CHECK (event_type = 'MARKET_5M_CANDLE_CLOSED'),
    source VARCHAR(100) NOT NULL CHECK (source = 'market-data-service'),
    destination VARCHAR(100),
    aggregate_type VARCHAR(100) NOT NULL,
    aggregate_id UUID NOT NULL,
    occurred_at_utc TIMESTAMPTZ NOT NULL,
    correlation_id UUID NOT NULL,
    delivery_status VARCHAR(32) NOT NULL CHECK (delivery_status IN ('PENDING', 'CLAIMED', 'DELIVERED', 'FAILED')),
    attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (attempt_count >= 0 AND attempt_count <= 5),
    next_attempt_at TIMESTAMPTZ NOT NULL,
    last_error_class VARCHAR(32),
    last_error_safe_summary VARCHAR(500),
    replay_count INTEGER NOT NULL DEFAULT 0 CHECK (replay_count >= 0 AND replay_count <= 3),
    replayed_by VARCHAR(100),
    payload JSONB NOT NULL,
    created_at_utc TIMESTAMPTZ NOT NULL,
    updated_at_utc TIMESTAMPTZ NOT NULL,
    record_version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX market_price_outbox_pending_idx
    ON market_data.market_price_outbox (delivery_status, next_attempt_at, created_at_utc);

REVOKE UPDATE, DELETE ON TABLE market_data.market_price_outbox FROM PUBLIC;
