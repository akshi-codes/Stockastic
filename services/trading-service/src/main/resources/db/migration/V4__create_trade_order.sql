-- Trading owns order persistence. Keep this table local to the trading schema;
-- user and stock identifiers reference other service-owned domains logically,
-- so this migration intentionally creates no cross-schema foreign keys.

CREATE TABLE trading.trade_order (
    order_id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    stock_id UUID NOT NULL,
    order_side VARCHAR(20) NOT NULL,
    order_type VARCHAR(30) NOT NULL,
    quantity NUMERIC(19, 6) NOT NULL,
    limit_price NUMERIC(19, 6),
    indicative_price NUMERIC(19, 6),
    estimated_amount NUMERIC(19, 6),
    charges NUMERIC(19, 6),
    order_status VARCHAR(30) NOT NULL,
    market_session_status VARCHAR(30),
    reservation_id UUID,
    idempotency_key VARCHAR(100) NOT NULL,
    rejection_reason VARCHAR(500),
    placed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    executed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT trading_trade_order_side_ck
        CHECK (order_side IN ('BUY', 'SELL')),
    CONSTRAINT trading_trade_order_quantity_ck
        CHECK (quantity > 0),
    CONSTRAINT trading_trade_order_limit_price_ck
        CHECK (limit_price IS NULL OR limit_price > 0),
    CONSTRAINT trading_trade_order_indicative_price_ck
        CHECK (indicative_price IS NULL OR indicative_price >= 0),
    CONSTRAINT trading_trade_order_estimated_amount_ck
        CHECK (estimated_amount IS NULL OR estimated_amount >= 0),
    CONSTRAINT trading_trade_order_charges_ck
        CHECK (charges IS NULL OR charges >= 0),
    CONSTRAINT trading_trade_order_limit_type_ck
        CHECK (order_type <> 'LIMIT' OR limit_price IS NOT NULL),
    CONSTRAINT trading_trade_order_idempotency_key_uk
        UNIQUE (idempotency_key)
);

CREATE INDEX idx_trading_trade_order_user_placed_at
    ON trading.trade_order (user_id, placed_at DESC, order_id DESC);

CREATE INDEX idx_trading_trade_order_stock_placed_at
    ON trading.trade_order (stock_id, placed_at DESC, order_id DESC);

CREATE INDEX idx_trading_trade_order_status_placed_at
    ON trading.trade_order (order_status, placed_at, order_id);

CREATE INDEX idx_trading_trade_order_reservation_id
    ON trading.trade_order (reservation_id)
    WHERE reservation_id IS NOT NULL;

COMMENT ON TABLE trading.trade_order IS
    'Trading-owned order records; external service identifiers are logical references only.';
COMMENT ON COLUMN trading.trade_order.idempotency_key IS
    'Client operation identity used to prevent duplicate order placement.';
COMMENT ON COLUMN trading.trade_order.placed_at IS
    'UTC order acceptance timestamp stored as PostgreSQL timestamptz.';
COMMENT ON COLUMN trading.trade_order.updated_at IS
    'UTC timestamp of the latest order-state update stored as PostgreSQL timestamptz.';
