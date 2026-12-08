package com.stockastic.tradingservice.audit;

import com.stockastic.tradingservice.config.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;

import java.util.UUID;

public record AuditContext(UUID correlationId, String traceId, String requestId) {
    public AuditContext {
        if (correlationId == null) {
            throw new IllegalArgumentException("correlationId is required");
        }
        requireIdentifier("traceId", traceId);
        requireIdentifier("requestId", requestId);
    }

    public static AuditContext current() {
        return new AuditContext(
                parseUuid(MDC.get(CorrelationIdFilter.MDC_CORRELATION_ID)),
                valueOrGenerated(MDC.get(CorrelationIdFilter.MDC_TRACE_ID)),
                valueOrGenerated(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID)));
    }

    public static AuditContext from(HttpServletRequest request) {
        Object correlation = request.getAttribute(CorrelationIdFilter.ATTRIBUTE);
        Object trace = request.getAttribute(CorrelationIdFilter.TRACE_ATTRIBUTE);
        Object requestId = request.getAttribute(CorrelationIdFilter.REQUEST_ATTRIBUTE);
        return new AuditContext(
                parseUuid(correlation == null ? request.getHeader(CorrelationIdFilter.HEADER) : correlation.toString()),
                valueOrGenerated(trace == null ? request.getHeader(CorrelationIdFilter.TRACE_HEADER) : trace.toString()),
                valueOrGenerated(requestId == null ? request.getHeader(CorrelationIdFilter.REQUEST_HEADER) : requestId.toString()));
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (RuntimeException ignored) {
            return UUID.randomUUID();
        }
    }

    private static String valueOrGenerated(String value) {
        return value == null || value.isBlank() ? UUID.randomUUID().toString() : value;
    }

    private static void requireIdentifier(String name, String value) {
        if (value == null || value.isBlank() || value.length() > 255
                || !value.matches("[A-Za-z0-9._:-]+")) {
            throw new IllegalArgumentException(name + " must be a safe opaque identifier");
        }
    }
}
