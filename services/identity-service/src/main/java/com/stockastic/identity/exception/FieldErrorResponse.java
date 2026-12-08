package com.stockastic.identity.exception;

public record FieldErrorResponse(
        String field,
        String code,
        String message) {
}
