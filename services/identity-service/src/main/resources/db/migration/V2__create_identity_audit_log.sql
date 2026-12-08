-- PLAT-011: identity-service-owned, append-only audit evidence. Roll back by deploying the prior
-- compatible application; remove only through an approved compensating migration or database restore.
CREATE TABLE audit_log (
    audit_id UUID PRIMARY KEY, service_name VARCHAR(100) NOT NULL, schema_version INTEGER NOT NULL,
    actor_type VARCHAR(32) NOT NULL, actor_id UUID, action VARCHAR(150) NOT NULL, entity_type VARCHAR(100) NOT NULL,
    entity_id UUID, outcome VARCHAR(32) NOT NULL, reason_code VARCHAR(100) NOT NULL, correlation_id UUID NOT NULL,
    trace_id VARCHAR(255) NOT NULL, request_id VARCHAR(255) NOT NULL, before_data JSONB, after_data JSONB,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb, occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT audit_log_append_only_shape CHECK (schema_version = 1)
);
CREATE INDEX audit_log_correlation_id_idx ON audit_log (correlation_id);
CREATE INDEX audit_log_entity_idx ON audit_log (entity_type, entity_id);
CREATE INDEX audit_log_actor_id_idx ON audit_log (actor_id);
CREATE INDEX audit_log_occurred_at_idx ON audit_log (occurred_at);
COMMENT ON TABLE audit_log IS 'PLAT-011 append-only identity audit evidence; validate on clean install and V1 upgrade.';
