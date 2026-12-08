package com.stockastic.marketdata.importer;

import com.stockastic.marketdata.TestMarketDataProperties;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.result.ImportSummary;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class StockImportSecurityReviewTest {
    @Test
    void importerSourceUsesOnlySafeEvidenceFields() throws Exception {
        String importer = Files.readString(Path.of(
                "src/main/java/com/stockastic/marketdata/importer/service/impl/StockImportServiceImpl.java"));
        assertThat(importer).doesNotContain("row.providerInstrumentCode()", "rawPayload", "LOGGER.info(document");
        assertThat(importer).contains("sanitizeCatalogSource(source)", "summary.correlationId()", "summary.sourceFingerprint()");
    }

    @Test
    void catalogDocumentAndSummaryDoNotRetainRawPayloadOrConfigurationSecrets() {
        CatalogRow row = new CatalogRow("yahoo", "YAHOO:NSE:SAFE.NS", "SAFE", "Safe Limited",
                "NSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE");
        CatalogDocument document = new CatalogDocument("v1", "fingerprint", List.of(row));
        ImportSummary summary = new ImportSummary("classpath:catalog.json", "v1", document.sourceFingerprint(),
                OffsetDateTime.now().minusSeconds(1), OffsetDateTime.now(), 1, 1, 0, 1, 0, 0, 0,
                "SUCCESS", "00000000-0000-0000-0000-000000000001", "JOB", false,
                Map.of(), List.of());

        assertThat(document.toString()).doesNotContain("password", "token", "secret", "rawPayload");
        assertThat(summary.toString()).doesNotContain("password", "token", "secret", "rawPayload");
        assertThat(TestMarketDataProperties.configured().getImporter().getSource())
                .isEqualTo("classpath:stock-catalog/stock-universe-200.json");
    }
}
