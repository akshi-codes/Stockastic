-- PLAT-011: service-local audit history for Market Data.
-- Clean install: run after V1 and verify market_data.audit_log plus all four indexes exist.
-- Upgrade path: Flyway applies this migration after the existing V1 baseline; no prior migration is modified.
-- Rollback/backout: remove feature code first and preserve committed audit history. Table removal requires an
-- explicit approved data-retention decision and must not be used as an application rollback.

CREATE TABLE market_data.audit_log (
    audit_id UUID PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL,
    schema_version INTEGER NOT NULL CHECK (schema_version = 1),
    actor_type VARCHAR(32) NOT NULL,
    actor_id UUID,
    action VARCHAR(150) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id UUID,
    outcome VARCHAR(32) NOT NULL,
    reason_code VARCHAR(100) NOT NULL,
    correlation_id UUID NOT NULL,
    trace_id VARCHAR(255) NOT NULL,
    request_id VARCHAR(255) NOT NULL,
    before_data JSONB,
    after_data JSONB,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT audit_log_actor_type_ck CHECK (actor_type IN ('USER', 'ADMIN', 'SERVICE', 'SYSTEM', 'JOB', 'PROVIDER', 'ANONYMOUS', 'UNKNOWN')),
    CONSTRAINT audit_log_outcome_ck CHECK (outcome IN ('SUCCESS', 'FAILURE', 'DENIED', 'NOOP')),
    CONSTRAINT audit_log_action_ck CHECK (action ~ '^[a-z0-9]+([.-][a-z0-9]+)*$'),
    CONSTRAINT audit_log_reason_code_ck CHECK (reason_code ~ '^(NONE|[A-Z][A-Z0-9]*(_[A-Z0-9]+)*)$')
);

CREATE INDEX audit_log_correlation_idx ON market_data.audit_log (correlation_id);
CREATE INDEX audit_log_entity_idx ON market_data.audit_log (entity_type, entity_id);
CREATE INDEX audit_log_actor_idx ON market_data.audit_log (actor_id);
CREATE INDEX audit_log_occurred_at_idx ON market_data.audit_log (occurred_at, audit_id);

-- Application code exposes no update/delete path. Public principals may not mutate history.
REVOKE UPDATE, DELETE ON TABLE market_data.audit_log FROM PUBLIC;
