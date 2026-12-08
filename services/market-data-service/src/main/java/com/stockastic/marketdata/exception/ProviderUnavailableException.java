package com.stockastic.marketdata.exception;

/**
 * Retryable safe failure when the configured market-data provider cannot serve a quote.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public class ProviderUnavailableException extends RuntimeException {
    public ProviderUnavailableException() {
        super("The market-data provider is temporarily unavailable.");
    }
}
