-- PLAT-011: service-local implementation of audit-event-v1.
-- Clean install: V1 creates portfolio; this migration creates only portfolio.audit_log.
-- Upgrade: Flyway applies V2 after the existing V1 history entry and stores history in portfolio.
-- Backout: Flyway has no down migrations. Restore a pre-V2 backup or apply an approved
-- forward corrective migration; never edit flyway_schema_history or delete audit history.
CREATE TABLE portfolio.audit_log (
    audit_id UUID PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL,
    schema_version INTEGER NOT NULL CHECK (schema_version = 1),
    actor_type VARCHAR(32) NOT NULL CHECK (actor_type IN ('USER', 'ADMIN', 'SERVICE', 'SYSTEM', 'JOB', 'PROVIDER', 'ANONYMOUS', 'UNKNOWN')),
    actor_id UUID,
    action VARCHAR(150) NOT NULL CHECK (action ~ '^[a-z0-9]+([.-][a-z0-9]+)*$'),
    entity_type VARCHAR(100) NOT NULL CHECK (entity_type ~ '^[A-Za-z][A-Za-z0-9]*$'),
    entity_id UUID,
    outcome VARCHAR(32) NOT NULL CHECK (outcome IN ('SUCCESS', 'FAILURE', 'DENIED', 'NOOP')),
    reason_code VARCHAR(100) NOT NULL CHECK (reason_code ~ '^(NONE|[A-Z][A-Z0-9]*(_[A-Z0-9]+)*)$'),
    correlation_id UUID NOT NULL,
    trace_id VARCHAR(255) NOT NULL,
    request_id VARCHAR(255) NOT NULL,
    before_data JSONB CHECK (before_data IS NULL OR jsonb_typeof(before_data) = 'object'),
    after_data JSONB CHECK (after_data IS NULL OR jsonb_typeof(after_data) = 'object'),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(metadata) = 'object'),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX ix_portfolio_audit_log_correlation_id ON portfolio.audit_log (correlation_id);
CREATE INDEX ix_portfolio_audit_log_entity ON portfolio.audit_log (entity_type, entity_id);
CREATE INDEX ix_portfolio_audit_log_actor_id ON portfolio.audit_log (actor_id);
CREATE INDEX ix_portfolio_audit_log_occurred_at ON portfolio.audit_log (occurred_at);

-- Defense in depth for the append-only contract. The Java repository exposes no update/delete API.
CREATE OR REPLACE FUNCTION portfolio.reject_audit_log_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'portfolio.audit_log is append-only';
END;
$$;

CREATE TRIGGER portfolio_audit_log_append_only
BEFORE UPDATE OR DELETE ON portfolio.audit_log
FOR EACH ROW EXECUTE FUNCTION portfolio.reject_audit_log_mutation();
