package com.stockastic.portfolio.client;


/**
 * Exception thrown when there is a dependency failure in the market data client.
 *
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 */
public final class MarketDataDependencyException extends RuntimeException {
    private final boolean retryable;

    public MarketDataDependencyException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public MarketDataDependencyException(String message, boolean retryable, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
    }

    public boolean retryable() {
        return retryable;
    }
}
