package com.stockastic.marketdata.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "audit_log", schema = "market_data")
@Getter
public class AuditLogEntity {
    @Id
    @Column(name = "audit_id", nullable = false)
    private UUID auditId;
    @Column(name = "service_name", nullable = false, length = 100)
    private String serviceName;
    @Column(name = "schema_version", nullable = false)
    private int schemaVersion;
    @Enumerated(EnumType.STRING)
    @Column(name = "actor_type", nullable = false, length = 32)
    private AuditActorType actorType;
    @Column(name = "actor_id")
    private UUID actorId;
    @Column(nullable = false, length = 150)
    private String action;
    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;
    @Column(name = "entity_id")
    private UUID entityId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AuditOutcome outcome;
    @Column(name = "reason_code", nullable = false, length = 100)
    private String reasonCode;
    @Column(name = "correlation_id", nullable = false)
    private UUID correlationId;
    @Column(name = "trace_id", nullable = false, length = 255)
    private String traceId;
    @Column(name = "request_id", nullable = false, length = 255)
    private String requestId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "before_data", columnDefinition = "jsonb")
    private Map<String, String> beforeData;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "after_data", columnDefinition = "jsonb")
    private Map<String, String> afterData;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> metadata;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditLogEntity() { }

    public AuditLogEntity(AuditEvent event) {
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
}
