package com.stockastic.marketdata.importer.result;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Represents the possible outcomes for a row during the import process.
 */
public enum RowOutcome {
    INSERTED,
    UNCHANGED,
    EXISTING_RECORD_PRESERVED,
    REJECTED_VALIDATION,
    REJECTED_DUPLICATE,
    REJECTED_PERSISTENCE
}
