package com.stockastic.marketdata.exception;

/**
 * Safe rejection for a public listing code that does not meet the quote-route contract.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public class InvalidSymbolException extends RuntimeException {
    public InvalidSymbolException() {
        super("The stock symbol is invalid.");
    }
}
