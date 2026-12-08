-- PF-US-001: Portfolio-owned account and wallet foundation.
-- Backout uses an approved forward corrective migration or backup restoration;
-- applied migration history and audit history must never be edited or deleted.

CREATE TABLE portfolio.portfolio_account (
    account_id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    idempotency_key UUID NOT NULL,
    status VARCHAR(32) NOT NULL CHECK (status = 'ACTIVE'),
    created_at_utc TIMESTAMPTZ NOT NULL,
    updated_at_utc TIMESTAMPTZ NOT NULL,
    CONSTRAINT ux_portfolio_account_user_id UNIQUE (user_id),
    CONSTRAINT ux_portfolio_account_idempotency_key UNIQUE (idempotency_key)
);

CREATE TABLE portfolio.wallet (
    wallet_id UUID PRIMARY KEY,
    account_id UUID NOT NULL,
    currency VARCHAR(3) NOT NULL CHECK (currency = 'INR'),
    available_balance NUMERIC(19,2) NOT NULL CHECK (available_balance >= 0),
    locked_balance NUMERIC(19,2) NOT NULL CHECK (locked_balance >= 0),
    status VARCHAR(32) NOT NULL CHECK (status = 'HEALTHY'),
    created_at_utc TIMESTAMPTZ NOT NULL,
    updated_at_utc TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_wallet_portfolio_account
        FOREIGN KEY (account_id) REFERENCES portfolio.portfolio_account (account_id),
    CONSTRAINT ux_wallet_account_id UNIQUE (account_id)
);

CREATE INDEX ix_portfolio_account_user_id ON portfolio.portfolio_account (user_id);
CREATE INDEX ix_wallet_account_id ON portfolio.wallet (account_id);
