package com.stockastic.portfolio.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PreRemove;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;


/**
 * Represents an audit log entity in the system. This entity maps to the "audit_log" table and encapsulates all relevant information for an audit record, including actor details, action, entity details, outcome, and metadata.
 * This class is used to persist audit events in the database and ensures that audit records are append-only.
 * Provides a structured representation of an audit log entry for database persistence.
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 */
@Entity
@Table(name = "audit_log")
public class AuditLogEntity {

    @Id
    @Column(name = "audit_id", nullable = false, updatable = false)
    private UUID auditId;

    @Column(name = "service_name", nullable = false, length = 100, updatable = false)
    private String serviceName;

    @Column(name = "schema_version", nullable = false, updatable = false)
    private int schemaVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_type", nullable = false, length = 32, updatable = false)
    private ActorType actorType;

    @Column(name = "actor_id", updatable = false)
    private UUID actorId;

    @Column(name = "action", nullable = false, length = 150, updatable = false)
    private String action;

    @Column(name = "entity_type", nullable = false, length = 100, updatable = false)
    private String entityType;

    @Column(name = "entity_id", updatable = false)
    private UUID entityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 32, updatable = false)
    private AuditOutcome outcome;

    @Column(name = "reason_code", nullable = false, length = 100, updatable = false)
    private String reasonCode;

    @Column(name = "correlation_id", nullable = false, updatable = false)
    private UUID correlationId;

    @Column(name = "trace_id", nullable = false, length = 255, updatable = false)
    private String traceId;

    @Column(name = "request_id", nullable = false, length = 255, updatable = false)
    private String requestId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "before_data", columnDefinition = "jsonb", updatable = false)
    private Map<String, String> beforeData;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "after_data", columnDefinition = "jsonb", updatable = false)
    private Map<String, String> afterData;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", nullable = false, columnDefinition = "jsonb", updatable = false)
    private Map<String, Object> metadata;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected AuditLogEntity() {
    }

    private AuditLogEntity(AuditEvent event) {
        this.auditId = event.auditId();
        this.serviceName = event.serviceName();
        this.schemaVersion = event.schemaVersion();
        this.actorType = event.actorType();
        this.actorId = event.actorId();
        this.action = event.action();
        this.entityType = event.entityType();
        this.entityId = event.entityId();
        this.outcome = event.outcome();
        this.reasonCode = event.reasonCode();
        this.correlationId = event.correlationId();
        this.traceId = event.traceId();
        this.requestId = event.requestId();
        this.beforeData = event.beforeData();
        this.afterData = event.afterData();
        this.metadata = event.metadata();
        this.occurredAt = event.occurredAt();
    }

    public static AuditLogEntity from(AuditEvent event) {
        return new AuditLogEntity(event);
    }

    @PreUpdate
    @PreRemove
    private void rejectMutation() {
        throw new UnsupportedOperationException("Audit records are append-only");
    }

    public UUID getAuditId() { return auditId; }
    public String getServiceName() { return serviceName; }
    public int getSchemaVersion() { return schemaVersion; }
    public ActorType getActorType() { return actorType; }
    public UUID getActorId() { return actorId; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public UUID getEntityId() { return entityId; }
    public AuditOutcome getOutcome() { return outcome; }
    public String getReasonCode() { return reasonCode; }
    public UUID getCorrelationId() { return correlationId; }
    public String getTraceId() { return traceId; }
    public String getRequestId() { return requestId; }
    public Map<String, String> getBeforeData() { return beforeData; }
    public Map<String, String> getAfterData() { return afterData; }
    public Map<String, Object> getMetadata() { return metadata; }
    public Instant getOccurredAt() { return occurredAt; }
}
