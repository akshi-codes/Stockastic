package com.stockastic.marketdata.importer.validation;

import com.stockastic.marketdata.constants.StockMasterConstants;
import com.stockastic.marketdata.importer.provider.StockProviderCode;
import com.stockastic.marketdata.importer.constants.StockImportConstants;
import com.stockastic.marketdata.importer.constants.StockImportMessages;
import com.stockastic.marketdata.importer.exception.StockImportException;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.source.IdentityKey;
import com.stockastic.marketdata.importer.result.SafeReasonCode;
import org.springframework.stereotype.Component;
import java.util.Locale;

/**
 * Normalizes and validates one catalog row without retaining source payload.
 */
@Component
public class StockCatalogRowValidator {
    public CatalogRow normalizeAndValidate(CatalogRow sourceCatalogEntry, String approvedProvider) {
        if (sourceCatalogEntry == null)
            throw createValidationException(SafeReasonCode.INVALID_ROW, StockImportMessages.ROW_MISSING);
        String normalizedProviderName = normalizeUppercaseValue(sourceCatalogEntry.provider());
        CatalogRow normalizedCatalogEntry = new CatalogRow(normalizedProviderName == null ? null : normalizedProviderName.toLowerCase(Locale.ROOT),
                trimFieldValue(sourceCatalogEntry.providerInstrumentCode()), normalizeUppercaseValue(sourceCatalogEntry.symbol()), trimFieldValue(sourceCatalogEntry.name()),
                normalizeUppercaseValue(sourceCatalogEntry.exchange()), normalizeUppercaseValue(sourceCatalogEntry.market()), trimFieldValue(sourceCatalogEntry.sector()),
                normalizeUppercaseValue(sourceCatalogEntry.currency()), normalizeUppercaseValue(sourceCatalogEntry.instrumentType()), normalizeUppercaseValue(sourceCatalogEntry.status()));
        requireNonBlankField(normalizedCatalogEntry.provider(), "provider");
        requireNonBlankField(normalizedCatalogEntry.providerInstrumentCode(), "provider code");
        requireNonBlankField(normalizedCatalogEntry.symbol(), "symbol");
        requireNonBlankField(normalizedCatalogEntry.name(), "name");
        requireNonBlankField(normalizedCatalogEntry.exchange(), "exchange");
        requireNonBlankField(normalizedCatalogEntry.market(), "market");
        requireNonBlankField(normalizedCatalogEntry.sector(), "sector");
        requireNonBlankField(normalizedCatalogEntry.currency(), "currency");
        requireNonBlankField(normalizedCatalogEntry.instrumentType(), "instrument type");
        requireNonBlankField(normalizedCatalogEntry.status(), "status");
        String expectedProviderName = normalizeUppercaseValue(approvedProvider);
        if (!StockImportConstants.PROVIDER_NAMESPACE_YAHOO.equals(expectedProviderName)
                || !StockImportConstants.PROVIDER_YAHOO.equals(normalizedCatalogEntry.provider()))
            throw createValidationException(SafeReasonCode.INVALID_PROVIDER_CODE,
                    StockImportMessages.PROVIDER_CODE_INVALID);
        if (!StockMasterConstants.EXCHANGE_NSE.equals(normalizedCatalogEntry.exchange())
                && !StockMasterConstants.EXCHANGE_BSE.equals(normalizedCatalogEntry.exchange()))
            throw createValidationException(SafeReasonCode.INVALID_PROVIDER_CODE,
                    StockImportMessages.PROVIDER_EXCHANGE_INVALID);
        String expectedProviderInstrumentCode = StockProviderCode.yahoo(normalizedCatalogEntry.exchange(), normalizedCatalogEntry.symbol());
        if (!expectedProviderInstrumentCode.equals(normalizedCatalogEntry.providerInstrumentCode()))
            throw createValidationException(SafeReasonCode.INVALID_PROVIDER_CODE,
                    StockImportMessages.PROVIDER_IDENTITY_INVALID);
        if (!StockMasterConstants.MARKET_INDIA.equals(normalizedCatalogEntry.market())
                || !StockMasterConstants.CURRENCY_INR.equals(normalizedCatalogEntry.currency())
                || !StockMasterConstants.INSTRUMENT_TYPE_EQUITY.equals(normalizedCatalogEntry.instrumentType())
                || !StockMasterConstants.STATUS_ACTIVE.equals(normalizedCatalogEntry.status()))
            throw createValidationException(SafeReasonCode.INVALID_ENUM_VALUE,
                    StockImportMessages.CATALOG_CLASSIFICATION_INVALID);
        return normalizedCatalogEntry;
    }

    /**
     * Validates and normalizes a catalog row according to the approved provider.
     * The validator will check for required fields, validate the provider information, trim whitespace from string fields,
     *  normalize the row, and ensure the catalog classification is correct.
     * Returns a StockCatalogValidationResult indicating whether the row is valid or not.
     *
     * @param rowNumber the row number in the catalog
     * @param sourceCatalogEntry the catalog row to validate
     * @param approvedProvider the approved provider for validation
     * @return a StockCatalogValidationResult indicating the validation outcome
     */
    public StockCatalogValidationResult validate(int rowNumber, CatalogRow sourceCatalogEntry, String approvedProvider) {
        try {
            return StockCatalogValidationResult.valid(rowNumber, normalizeAndValidate(sourceCatalogEntry, approvedProvider));
        } catch (StockImportException ex) {
            IdentityKey stockIdentity = sourceCatalogEntry == null ? null
                    : new IdentityKey(sourceCatalogEntry.provider(), sourceCatalogEntry.exchange(), sourceCatalogEntry.symbol());
            String sourceProviderInstrumentCode = sourceCatalogEntry == null ? null : sourceCatalogEntry.providerInstrumentCode();
            return new StockCatalogValidationResult(rowNumber, stockIdentity, sourceProviderInstrumentCode,
                    ex.getReasonCode() == SafeReasonCode.MISSING_REQUIRED_FIELD
                            ? StockImportConstants.REQUIRED_FIELD_CATEGORY : null,
                    ex.getReasonCode(), ex.getMessage(), ex.isRetryable(), null);
        }
    }

    private static String trimFieldValue(String rawFieldValue) {
        return rawFieldValue == null ? null : rawFieldValue.trim();
    }

    private static String normalizeUppercaseValue(String rawFieldValue) {
        return rawFieldValue == null ? null : rawFieldValue.trim().toUpperCase(Locale.ROOT);
    }

    private static void requireNonBlankField(String fieldValue, String fieldName) {
        if (fieldValue == null || fieldValue.isBlank())
            throw createValidationException(SafeReasonCode.MISSING_REQUIRED_FIELD,
                    String.format(StockImportMessages.REQUIRED_FIELD_MISSING_TEMPLATE, fieldName));
    }

    private static StockImportException createValidationException(SafeReasonCode reasonCode, String safeMessage) {
        return new StockImportException(reasonCode, false, safeMessage);
    }
}
