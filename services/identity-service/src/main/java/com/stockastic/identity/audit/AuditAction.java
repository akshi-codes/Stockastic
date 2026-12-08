package com.stockastic.identity.audit;

/** Stable Identity actions currently implemented by this service. */
public enum AuditAction {
    AUTHENTICATION_SUCCEEDED("authentication.succeeded"),
    AUTHENTICATION_FAILED("authentication.failed"),
    SESSION_REFRESH_SUCCEEDED("session.refresh.succeeded"),
    SESSION_REFRESH_REJECTED("session.refresh.rejected"),
    SESSION_REFRESH_REPLAYED("session.refresh.replayed"),
    SESSION_REFRESH_FAILED("session.refresh.failed"),
    CURRENT_USER_READ_SUCCEEDED("current-user.read.succeeded"),
    CURRENT_USER_READ_DENIED("current-user.read.denied"),
    CURRENT_USER_READ_FAILED("current-user.read.failed"),
    REGISTRATION_SUCCEEDED("registration.succeeded"),
    REGISTRATION_FAILED("registration.failed");

    private final String value;

    AuditAction(String value) { this.value = value; }

    public String value() { return value; }
}
