package com.stockastic.marketdata.importer.exception;

import com.stockastic.marketdata.importer.result.SafeReasonCode;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Base exception class for all stock import related exceptions.
 */
public class StockImportException extends RuntimeException {
    private final SafeReasonCode reasonCode;
    private final boolean retryable;

    public StockImportException(SafeReasonCode reasonCode, boolean retryable, String message) {
        super(message);
        this.reasonCode = reasonCode;
        this.retryable = retryable;
    }

    public SafeReasonCode getReasonCode() { return reasonCode; }
    public boolean isRetryable() { return retryable; }
}
