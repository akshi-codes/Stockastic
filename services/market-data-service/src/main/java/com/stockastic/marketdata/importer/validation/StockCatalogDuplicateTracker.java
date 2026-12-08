package com.stockastic.marketdata.importer.validation;

import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.source.IdentityKey;
import com.stockastic.marketdata.importer.result.SafeReasonCode;
import com.stockastic.marketdata.importer.constants.StockImportMessages;
import java.util.HashMap;
import java.util.Map;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * 
 * Tracks duplicates in a stock catalog by maintaining the first occurrence of each identity and provider instrument code.
 * Subsequent duplicates are rejected with appropriate validation results.
 * This class is useful for ensuring data integrity when importing stock catalog data.
 */
public final class StockCatalogDuplicateTracker {
    // It stores the first row number for each unique identity and provider instrument code.
    private final Map<IdentityKey, Integer> firstRowByStockIdentity = new HashMap<>();

    private final Map<String, Integer> firstRowByProviderInstrumentCode = new HashMap<>();

    /**
     * Checks if the given catalog row is a duplicate based on its identity or provider instrument code.
     * If a duplicate is found, it returns a rejected validation result; otherwise, it returns a valid result.
     *
     * @param rowNumber the row number of the catalog row being checked
     * @param row the catalog row to check for duplicates
     * @return a StockCatalogValidationResult indicating whether the row is valid or rejected due to duplication
     */
    public StockCatalogValidationResult checkForDuplicateCatalogEntry(int rowNumber, CatalogRow catalogEntry) {
        IdentityKey stockIdentity = new IdentityKey(catalogEntry.provider(), catalogEntry.exchange(), catalogEntry.symbol());
        if (firstRowByStockIdentity.putIfAbsent(stockIdentity, rowNumber) != null)
            return rejected(rowNumber, stockIdentity, catalogEntry, SafeReasonCode.DUPLICATE_INPUT,
                    StockImportMessages.DUPLICATE_IDENTITY);
        if (firstRowByProviderInstrumentCode.putIfAbsent(catalogEntry.providerInstrumentCode(), rowNumber) != null)
            return rejected(rowNumber, stockIdentity, catalogEntry, SafeReasonCode.IDENTITY_CONFLICT,
                    StockImportMessages.PROVIDER_CODE_CONFLICT_INPUT);
        return StockCatalogValidationResult.valid(rowNumber, catalogEntry);
    }

    private static StockCatalogValidationResult rejected(int rowNumber, IdentityKey stockIdentity,
            CatalogRow catalogEntry, SafeReasonCode reasonCode, String rejectionMessage) {
        return new StockCatalogValidationResult(rowNumber, stockIdentity, catalogEntry.providerInstrumentCode(), null,
                reasonCode, rejectionMessage, false, null);
    }
}
