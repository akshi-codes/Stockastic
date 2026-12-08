package com.stockastic.marketdata.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditEvent(
        UUID auditId,
        String serviceName,
        int schemaVersion,
        AuditActorType actorType,
        UUID actorId,
        String action,
        String entityType,
        UUID entityId,
        AuditOutcome outcome,
        String reasonCode,
        UUID correlationId,
        String traceId,
        String requestId,
        Map<String, String> beforeData,
        Map<String, String> afterData,
        Map<String, Object> metadata,
        Instant occurredAt) {

    public AuditEvent {
        if (auditId == null || serviceName == null || serviceName.isBlank() || schemaVersion != 1
                || actorType == null || action == null || action.isBlank() || entityType == null || entityType.isBlank()
                || outcome == null || reasonCode == null || reasonCode.isBlank() || correlationId == null
                || traceId == null || traceId.isBlank() || requestId == null || requestId.isBlank()
                || metadata == null || occurredAt == null) {
            throw new IllegalArgumentException("Audit event is missing a required v1 field");
        }
        if (serviceName.length() > 100 || action.length() > 150 || !action.matches("[a-z0-9]+(?:[.-][a-z0-9]+)*")
                || entityType.length() > 100 || !entityType.matches("[A-Za-z][A-Za-z0-9]*")
                || reasonCode.length() > 100 || !reasonCode.matches("(?:NONE|[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)*)")
                || traceId.length() > 255 || requestId.length() > 255) {
            throw new IllegalArgumentException("Audit event contains an invalid v1 field");
        }
    }
}
