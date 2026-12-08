package com.stockastic.portfolio.audit;

import java.util.UUID;


/**
 * Represents the context for audit correlation, containing the correlation ID, trace ID, and request ID.

 * @param correlationId the correlation ID for the audit context
 * @param traceId the trace ID for the audit context
 * @param requestId the request ID for the audit context
 */
public record AuditCorrelationContext(UUID correlationId, String traceId, String requestId) {
}
