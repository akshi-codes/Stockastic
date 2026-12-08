package com.stockastic.tradingservice.integration;

/** Safe classification for an eligibility dependency response that cannot be trusted. */
public class DependencyUnavailableException extends RuntimeException {
    public enum Kind {
        TIMEOUT,
        UNAVAILABLE,
        MALFORMED_RESPONSE,
        STALE_RESPONSE,
        CONTRADICTORY_RESPONSE,
        INVALID_RESPONSE,
        UNAUTHORIZED_CALLER
    }

    private final Kind kind;
    private int retryCount;

    public DependencyUnavailableException(Kind kind) {
        super("Eligibility dependency did not provide a trustworthy decision");
        this.kind = kind;
        this.retryCount = 0;
    }

    public DependencyUnavailableException(Kind kind, Throwable cause) {
        super("Eligibility dependency did not provide a trustworthy decision", cause);
        this.kind = kind;
        this.retryCount = 0;
    }

    public Kind kind() {
        return kind;
    }

    public int retryCount() {
        return retryCount;
    }

    public DependencyUnavailableException withRetryCount(int count) {
        DependencyUnavailableException copy = new DependencyUnavailableException(kind, getCause());
        copy.retryCount = Math.max(0, count);
        return copy;
    }
}
