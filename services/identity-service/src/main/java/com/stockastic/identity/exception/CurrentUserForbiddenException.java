package com.stockastic.identity.exception;

public class CurrentUserForbiddenException extends RuntimeException {
    public CurrentUserForbiddenException() {
        super("Your account is not permitted to access this resource.");
    }
}
