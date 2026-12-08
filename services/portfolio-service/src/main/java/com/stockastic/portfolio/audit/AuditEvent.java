package com.stockastic.portfolio.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Represents an audit event in the system.
 * This record encapsulates all relevant information for an audit event, including actor details, action performed, entity affected, and associated metadata.
 *
 * @param auditId               the unique identifier for the audit event
 * @param serviceName           the name of the service generating the audit event
 * @param schemaVersion         the version of the audit event schema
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
public record AuditEvent(
        UUID auditId,
        String serviceName,
        int schemaVersion,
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
        Map<String, String> beforeData,
        Map<String, String> afterData,
        Map<String, Object> metadata,
        Instant occurredAt) {

    private static final Pattern ACTION = Pattern.compile("^[a-z0-9]+(?:[.-][a-z0-9]+)*$");
    private static final Pattern ENTITY_TYPE = Pattern.compile("^[A-Za-z][A-Za-z0-9]*$");
    private static final Pattern REASON = Pattern.compile("^(?:NONE|[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)*)$");
    private static final Pattern OPAQUE_ID = Pattern.compile("^[A-Za-z0-9._:-]+$");


    /**
     * Constructs a new AuditEvent instance, performing validation and redaction as necessary.
     *
     * @throws IllegalArgumentException if any required field is missing or invalid
     */
    public AuditEvent {
        require(auditId, "auditId");
        requireText(serviceName, "serviceName", 100);
        if (schemaVersion != 1) {
            throw new IllegalArgumentException("schemaVersion must be 1");
        }
        require(actorType, "actorType");
        requireMatch(action, ACTION, "action", 150);
        requireMatch(entityType, ENTITY_TYPE, "entityType", 100);
        require(outcome, "outcome");
        requireMatch(reasonCode, REASON, "reasonCode", 100);
        require(correlationId, "correlationId");
        requireMatch(traceId, OPAQUE_ID, "traceId", 255);
        requireMatch(requestId, OPAQUE_ID, "requestId", 255);
        require(metadata, "metadata");
        require(occurredAt, "occurredAt");
        beforeData = beforeData == null || beforeData.isEmpty() ? null : Map.copyOf(beforeData);
        afterData = afterData == null || afterData.isEmpty() ? null : Map.copyOf(afterData);
        metadata = Map.copyOf(metadata);
    }

    /**
     * Validates that the given value is not null.
     * @param value the value to validate
     * @param field the name of the field being validated
     */
    private static void require(Object value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    /**
     * Validates that the given text value is not null, not blank, and does not exceed the specified maximum length.
     * @param value the text value to validate
     * @param field the name of the field being validated
     * @param maxLength the maximum allowed length of the text value
     */
    private static void requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.length() > maxLength) {
            throw new IllegalArgumentException(field + " is blank or exceeds " + maxLength + " characters");
        }
    }


    /**
     * Validates that the given value matches the specified pattern and does not exceed the maximum length.
     * @param value the value to validate
     * @param pattern the pattern to match against
     * @param field the name of the field being validated
     * @param maxLength the maximum allowed length of the value
     */
    private static void requireMatch(String value, Pattern pattern, String field, int maxLength) {
        requireText(value, field, maxLength);
        if (!pattern.matcher(value).matches()) {
            throw new IllegalArgumentException(field + " has an invalid v1 value");
        }
    }
}
