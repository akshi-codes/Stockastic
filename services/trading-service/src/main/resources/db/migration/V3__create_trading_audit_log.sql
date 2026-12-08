-- PLAT-011: service-local implementation of shared audit-event-v1.
-- Clean install: V1/V2 create and document trading ownership, then this migration
-- creates trading.audit_log. Upgrade: apply V3 after the existing V2 history entry;
-- never edit an applied migration. Rollback is artifact rollback plus an approved
-- forward migration or restore procedure; Flyway history and audit rows are retained.

CREATE TABLE trading.audit_log (
    audit_id UUID PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL,
    schema_version INTEGER NOT NULL CHECK (schema_version = 1),
    actor_type VARCHAR(32) NOT NULL CHECK (actor_type IN
        ('USER', 'ADMIN', 'SERVICE', 'SYSTEM', 'JOB', 'PROVIDER', 'ANONYMOUS', 'UNKNOWN')),
    actor_id UUID,
    action VARCHAR(150) NOT NULL CHECK (action ~ '^[a-z0-9]+([.-][a-z0-9]+)*$'),
    entity_type VARCHAR(100) NOT NULL CHECK (entity_type ~ '^[A-Za-z][A-Za-z0-9]*$'),
    entity_id UUID,
    outcome VARCHAR(32) NOT NULL CHECK (outcome IN ('SUCCESS', 'FAILURE', 'DENIED', 'NOOP')),
    reason_code VARCHAR(100) NOT NULL CHECK (reason_code ~ '^(NONE|[A-Z][A-Z0-9]*(_[A-Z0-9]+)*)$'),
    correlation_id UUID NOT NULL,
    trace_id VARCHAR(255) NOT NULL,
    request_id VARCHAR(255) NOT NULL,
    before_data JSONB,
    after_data JSONB,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL
);

COMMENT ON TABLE trading.audit_log IS
    'PLAT-011 append-only trading-service audit events conforming to audit-event-v1.';
COMMENT ON COLUMN trading.audit_log.metadata IS
    'Shared audit-redaction-policy-v1 allowlisted operational metadata only.';
COMMENT ON COLUMN trading.audit_log.occurred_at IS
    'UTC event occurrence timestamp; application supplies an Instant and PostgreSQL stores timestamptz.';

CREATE INDEX idx_trading_audit_log_correlation_id
    ON trading.audit_log (correlation_id);
CREATE INDEX idx_trading_audit_log_entity
    ON trading.audit_log (entity_type, entity_id);
CREATE INDEX idx_trading_audit_log_actor_id
    ON trading.audit_log (actor_id);
CREATE INDEX idx_trading_audit_log_occurred_at
    ON trading.audit_log (occurred_at DESC, audit_id DESC);

CREATE OR REPLACE FUNCTION trading.prevent_audit_log_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'trading.audit_log is append-only';
END;
$$;

CREATE TRIGGER trading_audit_log_append_only
    BEFORE UPDATE OR DELETE ON trading.audit_log
    FOR EACH ROW EXECUTE FUNCTION trading.prevent_audit_log_mutation();
