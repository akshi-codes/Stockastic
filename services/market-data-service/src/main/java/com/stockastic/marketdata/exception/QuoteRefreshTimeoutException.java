package com.stockastic.marketdata.exception;

/**
 * Retryable result when all callers exhaust the shared quote refresh wait bound.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public class QuoteRefreshTimeoutException extends RuntimeException {
    public QuoteRefreshTimeoutException() {
        super("The quote refresh timed out.");
    }
}
