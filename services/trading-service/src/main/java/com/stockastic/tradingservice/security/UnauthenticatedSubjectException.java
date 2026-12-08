package com.stockastic.tradingservice.security;

/** Raised when verified user authority is absent or cannot be trusted. */
public class UnauthenticatedSubjectException extends RuntimeException {
    public UnauthenticatedSubjectException() {
        super("Verified authentication context is unavailable");
    }
}
