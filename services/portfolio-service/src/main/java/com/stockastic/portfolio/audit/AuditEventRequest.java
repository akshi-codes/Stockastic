package com.stockastic.portfolio.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Safe, already-classified input for one Portfolio audit event. */
/**
 * Represents a request to create an audit event in the system. This record encapsulates all relevant information for an audit event, including actor details, action performed, entity affected, and associated metadata.
 *
 * @param actorType             the type of actor performing the action
 * @param actorId               the unique identifier of the actor
 * @param action                the action performed by the actor
 * @param entityType            the type of entity affected by the action
 * @param entityId              the unique identifier of the entity
 * @param outcome               the outcome of the action
 * @param reasonCode            the reason code associated with the outcome
 * @param correlationId         the correlation identifier for tracing requests
 * @param traceId               the trace identifier for distributed tracing
 * @param requestId             the request identifier for the current request
 * @param beforeData            the state of the entity before the action
 * @param afterData             the state of the entity after the action
 * @param metadata              additional metadata associated with the audit event
 * @param occurredAt            the timestamp when the audit event occurred
 */
public record AuditEventRequest(
        ActorType actorType,
        UUID actorId,
        String action,
        String entityType,
        UUID entityId,
        AuditOutcome outcome,
        String reasonCode,
        UUID correlationId,
        String traceId,
        String requestId,
        Map<String, ?> beforeData,
        Map<String, ?> afterData,
        Map<String, ?> metadata,
        Instant occurredAt) {
}
