package com.stockastic.tradingservice.audit;

public class AuditAuthorizationException extends RuntimeException {
    public AuditAuthorizationException() {
        super("Audit access is not authorized");
    }
}
