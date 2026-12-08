package com.stockastic.marketdata.exception;

/**
 * Safe quote-read failure when no active supported canonical stock is eligible.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public class QuoteStockNotFoundException extends RuntimeException {
    public QuoteStockNotFoundException() {
        super("The requested stock was not found.");
    }
}
