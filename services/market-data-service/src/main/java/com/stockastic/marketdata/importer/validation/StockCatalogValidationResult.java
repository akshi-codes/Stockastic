package com.stockastic.marketdata.importer.validation;

import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.source.IdentityKey;
import com.stockastic.marketdata.importer.result.SafeReasonCode;
import com.stockastic.marketdata.importer.constants.StockImportMessages;

/**
 * Represents the result of validating a single catalog row, including any errors encountered and the normalized row if valid.      
 * 
 * @param rowNumber the row number in the catalog
 * @param identity the identity key of the catalog row
 * @param providerInstrumentCode the provider instrument code of the catalog row
 * @param field the field that caused the validation error, if any
 * @param reasonCode the reason code for the validation result
 * @param message the validation message
 * @param retryable indicates if the validation failure is retryable
 * @param normalizedRow the normalized catalog row if the validation was successful, otherwise null
 */
public record StockCatalogValidationResult(int rowNumber, IdentityKey identity,
        String providerInstrumentCode, String field, SafeReasonCode reasonCode,
        String message, boolean retryable, CatalogRow normalizedRow) {
    public StockCatalogValidationResult {
        message = message == null
                ? StockImportMessages.ROW_REJECTED
                : message.substring(0, Math.min(message.length(), 160));
    }

    /**
     * Checks if the validation result indicates a valid catalog row.
     *
     * @return true if the row is valid, false otherwise
     */
    public boolean valid() {
        return reasonCode == SafeReasonCode.NONE && normalizedRow != null;
    }

    /**
     * Creates a StockCatalogValidationResult representing a valid catalog row.
     *
     * @param rowNumber the row number in the catalog
     * @param row the normalized catalog row
     * @return a StockCatalogValidationResult indicating the row is valid
     */
    public static StockCatalogValidationResult valid(int rowNumber, CatalogRow row) {
        return new StockCatalogValidationResult(rowNumber,
                new IdentityKey(row.provider(), row.exchange(), row.symbol()),
                row.providerInstrumentCode(), null, SafeReasonCode.NONE,
                StockImportMessages.VALID_ROW, false, row);
    }
}
