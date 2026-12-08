-- Identity delivery state only; Portfolio remains the owner of financial records.
CREATE TABLE identity.wallet_provisioning (
    user_id UUID PRIMARY KEY,
    idempotency_key UUID NOT NULL UNIQUE,
    correlation_id UUID NOT NULL,
    state VARCHAR(32) NOT NULL DEFAULT 'PENDING'
        CHECK (state IN ('PENDING', 'IN_FLIGHT', 'SUCCEEDED', 'RECONCILIATION_REQUIRED')),
    reason VARCHAR(48) NOT NULL DEFAULT 'REGISTRATION_COMMITTED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX wallet_provisioning_pending_idx ON identity.wallet_provisioning (created_at)
    WHERE state = 'PENDING';
CREATE INDEX wallet_provisioning_in_flight_idx ON identity.wallet_provisioning (updated_at)
    WHERE state = 'IN_FLIGHT';
