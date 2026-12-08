package com.stockastic.identity.exception;

import java.util.List;

public record ApiErrorResponse(
        String code,
        String message,
        String timestamp,
        String path,
        String correlationId,
        List<FieldErrorResponse> fieldErrors,
        boolean retryable) {
}
