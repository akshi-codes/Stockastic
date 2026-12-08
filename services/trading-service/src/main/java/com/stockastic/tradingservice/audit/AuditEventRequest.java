package com.stockastic.tradingservice.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditEventRequest(
        TradingAuditAction action,
        AuditActorType actorType,
        UUID actorId,
        UUID entityId,
        AuditOutcome outcome,
        String reasonCode,
        AuditContext context,
        Map<String, ?> beforeData,
        Map<String, ?> afterData,
        Map<String, ?> metadata,
        Instant occurredAt) {
}
