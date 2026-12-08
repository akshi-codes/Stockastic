package com.stockastic.marketdata.importer.validation;

import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.result.SafeReasonCode;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class StockCatalogRowValidatorTest {
    private final StockCatalogRowValidator validator = new StockCatalogRowValidator();

    @Test void normalizesWhitespaceAndCanonicalCasing() {
        CatalogRow row = validator.normalizeAndValidate(new CatalogRow(" YAHOO ", "YAHOO:BSE:000005.BO",
                " 000005 ", "  A.B. LIMITED! ", " bse ", " india ", " Finance & Banks ", " inr ", " equity ", " active "), "yahoo");
        assertThat(row).isEqualTo(new CatalogRow("yahoo", "YAHOO:BSE:000005.BO", "000005", "A.B. LIMITED!",
                "BSE", "INDIA", "Finance & Banks", "INR", "EQUITY", "ACTIVE"));
    }

    @Test void reportsRequiredEnumAndProviderCodeFailuresSafely() {
        assertThat(validator.validate(4, new CatalogRow("yahoo", "YAHOO:NSE:ABC.NS", "ABC", "ABC", "NSE", "INDIA", "", "INR", "EQUITY", "ACTIVE"), "yahoo").reasonCode())
                .isEqualTo(SafeReasonCode.MISSING_REQUIRED_FIELD);
        assertThat(validator.validate(5, new CatalogRow("yahoo", "YAHOO:NSE:ABC.BO", "ABC", "ABC", "NSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo").reasonCode())
                .isEqualTo(SafeReasonCode.INVALID_PROVIDER_CODE);
        assertThat(validator.validate(6, new CatalogRow("yahoo", "YAHOO:OTC:ABC.NS", "ABC", "ABC", "OTC", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo").reasonCode())
                .isEqualTo(SafeReasonCode.INVALID_PROVIDER_CODE);
    }

    @Test void preservesPunctuationAndBseLeadingZeroes() {
        CatalogRow row = validator.normalizeAndValidate(new CatalogRow("yahoo", "YAHOO:BSE:000123.BO", "000123",
                "A & B (India), Ltd.", "BSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo");
        assertThat(row.symbol()).isEqualTo("000123");
        assertThat(row.providerInstrumentCode()).isEqualTo("YAHOO:BSE:000123.BO");
    }

    @Test void acceptsOnlyExplicitYahooExchangeSuffixMappings() {
        assertThat(validator.validate(1, new CatalogRow("yahoo", "YAHOO:NSE:ABC.NS", "ABC", "ABC", "NSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo").valid()).isTrue();
        assertThat(validator.validate(2, new CatalogRow("yahoo", "YAHOO:BSE:ABC.BO", "ABC", "ABC", "BSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo").valid()).isTrue();
        assertThat(validator.validate(3, new CatalogRow("alpha", "ALPHA:NSE:ABC.NS", "ABC", "ABC", "NSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo").reasonCode()).isEqualTo(SafeReasonCode.INVALID_PROVIDER_CODE);
        assertThat(validator.validate(4, new CatalogRow("yahoo", "YAHOO:NSE:ABC.BO", "ABC", "ABC", "NSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo").reasonCode()).isEqualTo(SafeReasonCode.INVALID_PROVIDER_CODE);
        assertThat(validator.validate(5, new CatalogRow("yahoo", "YAHOO:BSE:ABC.NS", "ABC", "ABC", "BSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo").reasonCode()).isEqualTo(SafeReasonCode.INVALID_PROVIDER_CODE);
        assertThat(validator.validate(6, new CatalogRow("alpha", "ALPHA:BSE:ABC.BO", "ABC", "ABC", "BSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE"), "yahoo").reasonCode()).isEqualTo(SafeReasonCode.INVALID_PROVIDER_CODE);
    }
}
