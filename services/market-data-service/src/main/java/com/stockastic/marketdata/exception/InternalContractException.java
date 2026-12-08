package com.stockastic.marketdata.exception;

/** Safe non-transient failure for an internal contract boundary. */
public class InternalContractException extends RuntimeException {
    private final String code;
    private final String field;

    public InternalContractException(String code, String message) {
        this(code, null, message);
    }

    public InternalContractException(String code, String field, String message) {
        super(message);
        this.code = code;
        this.field = field;
    }

    public String code() {
        return code;
    }

    public String field() {
        return field;
    }
}
