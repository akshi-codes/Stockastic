package com.stockastic.marketdata.exception;

/**
 * Retryable safe failure for required Market Data cache or coordination dependencies.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public class MarketDataUnavailableException extends RuntimeException {
    public MarketDataUnavailableException() {
        super("Market data is temporarily unavailable.");
    }
}
