package com.stockastic.identity.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditEventCommand(String actorType, UUID actorId, String action, String entityType, UUID entityId,
                                String outcome, String reasonCode, UUID correlationId, String traceId, String requestId,
                                Map<String, String> beforeData, Map<String, String> afterData, Map<String, String> metadata,
                                Instant occurredAt) { }
