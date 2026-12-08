package com.stockastic.identity.exception;

public class ConsentPolicyViolationException extends RuntimeException {
    public ConsentPolicyViolationException(String message) {
        super(message);
    }
}
