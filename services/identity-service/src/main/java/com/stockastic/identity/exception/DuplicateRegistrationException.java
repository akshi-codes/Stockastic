package com.stockastic.identity.exception;

public class DuplicateRegistrationException extends RuntimeException {
    public DuplicateRegistrationException() {
        super("An account already exists for the supplied email or mobile.");
    }
}
