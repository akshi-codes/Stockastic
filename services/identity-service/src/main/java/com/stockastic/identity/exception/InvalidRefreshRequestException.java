package com.stockastic.identity.exception;

public class InvalidRefreshRequestException extends RuntimeException {
    public InvalidRefreshRequestException(String message) {
        super(message);
    }
}
