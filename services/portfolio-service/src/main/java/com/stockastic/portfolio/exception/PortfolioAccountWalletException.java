package com.stockastic.portfolio.exception;

import java.util.List;

/**
 * Represents exceptions related to portfolio account wallet operations.
 * This class extends RuntimeException and provides additional context such as error codes, retryability, and field-specific errors.
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 */
public class PortfolioAccountWalletException extends RuntimeException {

    public enum Code {
        VALIDATION_ERROR,
        FORBIDDEN,
        IDEMPOTENCY_CONFLICT,
        PORTFOLIO_INTEGRITY_CONFLICT,
        DEPENDENCY_UNAVAILABLE,
        TIMEOUT,
        INTERNAL_ERROR
    }

    private final Code code;
    private final boolean retryable;
    private final List<ErrorField> fieldErrors;

    public PortfolioAccountWalletException(Code code, String message, boolean retryable) {
        this(code, message, retryable, List.of());
    }

    public PortfolioAccountWalletException(Code code, String message, boolean retryable,
                                           List<ErrorField> fieldErrors) {
        super(message);
        this.code = code;
        this.retryable = retryable;
        this.fieldErrors = fieldErrors == null ? List.of() : List.copyOf(fieldErrors);
    }

    public Code code() {
        return code;
    }

    public boolean retryable() {
        return retryable;
    }

    public List<ErrorField> fieldErrors() {
        return fieldErrors;
    }

    public record ErrorField(String field, String message) {
    }
}
