package com.stockastic.marketdata.dto.response;

import java.util.List;

/** Stable error contract returned by every market-data HTTP failure. */
public record ApiErrorResponse(
        String timestamp,
        int status,
        String code,
        String message,
        String correlationId,
        List<FieldErrorResponse> fieldErrors,
        boolean retryable) {

    /** Preserves existing internal callers while public boundaries supply status explicitly. */
    public ApiErrorResponse(String code, String message, String correlationId,
                            List<FieldErrorResponse> fieldErrors, boolean retryable) {
        this(java.time.Instant.now().toString(), 0, code, message, correlationId, fieldErrors, retryable);
    }

    public record FieldErrorResponse(String field, String code, String message) {
    }
}
