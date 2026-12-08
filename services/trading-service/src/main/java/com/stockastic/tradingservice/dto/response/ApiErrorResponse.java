package com.stockastic.tradingservice.dto.response;

import java.time.Instant;
import java.util.List;

/** Stable error contract shared by all public trading endpoints. */
public record ApiErrorResponse(
        String code,
        String message,
        Instant timestamp,
        String path,
        String correlationId,
        List<FieldError> fieldErrors,
        boolean retryable) {

    public record FieldError(String field, String code, String message) {
    }
}
