package com.stockastic.marketdata.importer.exception;

import com.stockastic.marketdata.importer.result.SafeReasonCode;
/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Exception representing a malformed catalog during the import process.
 */
public final class MalformedCatalogException extends StockImportException {
    public MalformedCatalogException(String message) {
        super(SafeReasonCode.MALFORMED_CATALOG, false, message);
    }
}
