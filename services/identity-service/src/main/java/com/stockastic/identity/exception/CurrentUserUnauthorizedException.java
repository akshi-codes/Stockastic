package com.stockastic.identity.exception;

public class CurrentUserUnauthorizedException extends RuntimeException {
    public CurrentUserUnauthorizedException() {
        super("Authentication is required.");
    }
}
