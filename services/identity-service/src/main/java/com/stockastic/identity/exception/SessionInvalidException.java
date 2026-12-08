package com.stockastic.identity.exception;

public class SessionInvalidException extends RuntimeException {
    public SessionInvalidException() {
        super("Your session could not be renewed. Please sign in again.");
    }
}
