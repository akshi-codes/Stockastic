package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.TestMarketDataProperties;
import com.stockastic.marketdata.importer.*;
import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
import com.stockastic.marketdata.importer.result.*;
import com.stockastic.marketdata.importer.pipeline.StockImportRowProcessor;
import com.stockastic.marketdata.importer.persistence.StockMasterFactory;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.validation.StockCatalogRowValidator;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class StockMasterMixedValidityIntegrationTest {
    @Test void continuesValidRowsAndRejectsMissingSectorAndLaterDuplicate() {
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        when(processor.processCatalogEntryWithDetails(any(), any())).thenReturn(RowProcessingResult.of(RowOutcome.INSERTED));
        StockImportServiceImpl importer = importer(processor);
        CatalogRow valid = row("ABC", "YAHOO:NSE:ABC.NS", "IT");
        CatalogRow missingSector = row("BAD", "YAHOO:NSE:BAD.NS", "");
        CatalogRow duplicate = row("ABC", "YAHOO:NSE:ABC.NS", "IT");
        ImportSummary summary = importer.importCatalogDocument("test", new CatalogDocument("v1", "fingerprint", List.of(valid, missingSector, duplicate)));
        assertThat(summary.insertedRows()).isEqualTo(1);
        assertThat(summary.rejectedRows()).isEqualTo(2);
        assertThat(summary.conflictRows()).isEqualTo(1);
        assertThat(summary.reasonCounts()).containsKeys(SafeReasonCode.MISSING_REQUIRED_FIELD, SafeReasonCode.DUPLICATE_INPUT);
        verify(processor, times(1)).processCatalogEntryWithDetails(any(), any());
    }

    @Test void countsDatabaseIdentityConflictAsRejectedConflict() {
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        when(processor.processCatalogEntryWithDetails(any(), any())).thenReturn(RowProcessingResult.rejected(
                RowOutcome.REJECTED_DUPLICATE, SafeReasonCode.IDENTITY_CONFLICT,
                "Provider code belongs to another identity"));
        ImportSummary summary = importer(processor).importCatalogDocument("test", new CatalogDocument("v1", "fp",
                List.of(row("ABC", "YAHOO:NSE:ABC.NS", "IT"))));

        assertThat(summary.rejectedRows()).isEqualTo(1);
        assertThat(summary.conflictRows()).isEqualTo(1);
        assertThat(summary.reasonCounts()).containsEntry(SafeReasonCode.IDENTITY_CONFLICT, 1);
        verify(processor).processCatalogEntryWithDetails(any(), any());
    }

    static StockImportServiceImpl importer(StockImportRowProcessor processor) {
        MarketDataProperties properties = TestMarketDataProperties.configured();
        return new StockImportServiceImpl(null, new StockCatalogRowValidator(), new StockMasterFactory(), processor, properties);
    }

    static CatalogRow row(String symbol, String code, String sector) {
        return new CatalogRow("yahoo", code, symbol, symbol + " LIMITED", "NSE", "INDIA", sector, "INR", "EQUITY", "ACTIVE");
    }
}
