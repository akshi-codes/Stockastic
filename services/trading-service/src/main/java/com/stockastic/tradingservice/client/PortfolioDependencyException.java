package com.stockastic.tradingservice.client;

public final class PortfolioDependencyException extends RuntimeException {
    private final boolean retryable;

    public PortfolioDependencyException(boolean retryable, Throwable cause) {
        super(retryable ? "Portfolio is temporarily unavailable." : "Portfolio rejected the request.", cause);
        this.retryable = retryable;
    }

    public boolean retryable() {
        return retryable;
    }
}
