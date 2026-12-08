package com.stockastic.identity.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "audit_log")
@Getter
@NoArgsConstructor
public class AuditLogEntity {
    @Id @Column(name = "audit_id", nullable = false, updatable = false) private UUID auditId;
    @Column(name = "service_name", nullable = false, updatable = false, length = 100) private String serviceName;
    @Column(name = "schema_version", nullable = false, updatable = false) private int schemaVersion;
    @Column(name = "actor_type", nullable = false, updatable = false, length = 32) private String actorType;
    @Column(name = "actor_id", updatable = false) private UUID actorId;
    @Column(nullable = false, updatable = false, length = 150) private String action;
    @Column(name = "entity_type", nullable = false, updatable = false, length = 100) private String entityType;
    @Column(name = "entity_id", updatable = false) private UUID entityId;
    @Column(nullable = false, updatable = false, length = 32) private String outcome;
    @Column(name = "reason_code", nullable = false, updatable = false, length = 100) private String reasonCode;
    @Column(name = "correlation_id", nullable = false, updatable = false) private UUID correlationId;
    @Column(name = "trace_id", nullable = false, updatable = false, length = 255) private String traceId;
    @Column(name = "request_id", nullable = false, updatable = false, length = 255) private String requestId;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "before_data", columnDefinition = "jsonb", updatable = false) private Map<String, String> beforeData;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "after_data", columnDefinition = "jsonb", updatable = false) private Map<String, String> afterData;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false, columnDefinition = "jsonb", updatable = false) private Map<String, String> metadata;
    @Column(name = "occurred_at", nullable = false, updatable = false) private Instant occurredAt;

    public AuditLogEntity(AuditEventCommand command, AuditRedactor redactor) {
        auditId = UUID.randomUUID(); serviceName = "identity-service"; schemaVersion = 1;
        actorType = command.actorType(); actorId = command.actorId(); action = command.action(); entityType = command.entityType(); entityId = command.entityId();
        outcome = command.outcome(); reasonCode = command.reasonCode(); correlationId = command.correlationId(); traceId = command.traceId(); requestId = command.requestId();
        beforeData = redactor.state(command.beforeData()); afterData = redactor.state(command.afterData()); metadata = redactor.metadata(command.metadata()); occurredAt = command.occurredAt();
    }
}
