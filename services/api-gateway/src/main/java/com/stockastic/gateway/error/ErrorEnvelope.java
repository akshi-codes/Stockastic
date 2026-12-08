package com.stockastic.gateway.error;

import java.util.List;

public record ErrorEnvelope(
        String timestamp,
        int status,
        String code,
        String message,
        String correlationId,
        List<FieldError> fieldErrors,
        boolean retryable) {

    public ErrorEnvelope(String code, String message, String correlationId,
                         List<FieldError> fieldErrors, boolean retryable) {
        this(java.time.Instant.now().toString(), 0, code, message, correlationId, fieldErrors, retryable);
    }

    public record FieldError(String field, String code, String message) {
    }
}
