package com.stockastic.portfolio.dto.response;

import java.time.Instant;
import java.util.List;


/**
 * Represents the response containing error details for API requests.
 *
 * @param timestamp the timestamp when the error occurred
 * @param path the request path that caused the error
 * @param code the error code
 * @param message the error message
 * @param correlationId the correlation ID for tracking the request
 * @param fieldErrors the list of field-specific error details
 * @param retryable indicates whether the error is retryable
 */
public record ErrorResponse(
        Instant timestamp,
        String path,
        String code,
        String message,
        String correlationId,
        List<FieldErrorResponse> fieldErrors,
        boolean retryable) {

            /**
             * Represents the response containing field-specific error details.
             *
             * @param field the name of the field that caused the error
             * @param message the error message associated with the field
             */
             public record FieldErrorResponse(String field, String message) {
    }
}
