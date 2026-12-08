package com.stockastic.tradingservice.exception;

import com.stockastic.tradingservice.dto.response.ApiErrorResponse;
import org.springframework.http.HttpStatus;

import java.util.List;

/** Safe, contract-defined business outcome for eligibility evaluation. */
public class EligibilityBusinessException extends RuntimeException {
    private final HttpStatus status;
    private final String code;
    private final boolean retryable;
    private final List<ApiErrorResponse.FieldError> fieldErrors;

    public EligibilityBusinessException(HttpStatus status, String code, String message, boolean retryable) {
        this(status, code, message, retryable, List.of());
    }

    public EligibilityBusinessException(HttpStatus status, String code, String message, boolean retryable,
                                        List<ApiErrorResponse.FieldError> fieldErrors) {
        super(message);
        this.status = status;
        this.code = code;
        this.retryable = retryable;
        this.fieldErrors = fieldErrors == null ? List.of() : List.copyOf(fieldErrors);
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public boolean retryable() {
        return retryable;
    }

    public List<ApiErrorResponse.FieldError> fieldErrors() {
        return fieldErrors;
    }
}
