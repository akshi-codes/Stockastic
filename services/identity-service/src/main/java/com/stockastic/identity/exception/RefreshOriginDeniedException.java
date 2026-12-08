package com.stockastic.identity.exception;

public class RefreshOriginDeniedException extends RuntimeException {
    public RefreshOriginDeniedException() {
        super("The request origin is not allowed.");
    }
}
