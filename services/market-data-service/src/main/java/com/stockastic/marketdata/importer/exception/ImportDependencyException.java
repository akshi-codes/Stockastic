package com.stockastic.marketdata.importer.exception;

import com.stockastic.marketdata.importer.result.SafeReasonCode;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Exception representing a failure due to a dependency during the import process.
 */
public final class ImportDependencyException extends StockImportException {
    private final DependencyFailureClassification classification;

    public ImportDependencyException(DependencyFailureClassification classification,
                                     SafeReasonCode reasonCode, boolean retryable, String message) {
        super(reasonCode, retryable, message);
        this.classification = classification;
    }

    public DependencyFailureClassification getClassification() { return classification; }
}
