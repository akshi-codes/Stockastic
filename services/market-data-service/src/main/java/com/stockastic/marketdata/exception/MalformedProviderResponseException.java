package com.stockastic.marketdata.exception;

/**
 * Safe provider-boundary failure for malformed, invalid, or identity-mismatched data.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public class MalformedProviderResponseException extends RuntimeException {
    public MalformedProviderResponseException() {
        super("The market-data provider returned invalid data.");
    }
}
