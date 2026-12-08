package com.stockastic.marketdata.importer;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.TestMarketDataProperties;
import com.stockastic.marketdata.importer.pipeline.StockImportRowProcessor;
import com.stockastic.marketdata.importer.persistence.StockMasterFactory;
import com.stockastic.marketdata.importer.result.*;
import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.validation.StockCatalogRowValidator;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class StockImportSummaryTest {
    @Test void exposesCompleteSafeEvidenceForPartialRun() {
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        when(processor.processCatalogEntryWithDetails(any(), any())).thenReturn(RowProcessingResult.of(RowOutcome.INSERTED));
        MarketDataProperties properties = TestMarketDataProperties.configured();
        StockImportServiceImpl importer = new StockImportServiceImpl(null, new StockCatalogRowValidator(), new StockMasterFactory(), processor, properties);
        CatalogRow good = new CatalogRow("yahoo", "YAHOO:NSE:ABC.NS", "ABC", "ABC LIMITED", "NSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE");
        CatalogRow bad = new CatalogRow("yahoo", "YAHOO:NSE:BAD.NS", "BAD", "BAD LIMITED", "NSE", "INDIA", "", "INR", "EQUITY", "ACTIVE");
        ImportSummary summary = importer.importCatalogDocument("classpath:catalog.json", new CatalogDocument("v7", "abc123", List.of(good, bad)));
        assertThat(summary.source()).isEqualTo("classpath:catalog.json");
        assertThat(summary.catalogVersion()).isEqualTo("v7");
        assertThat(summary.sourceFingerprint()).isEqualTo("abc123");
        assertThat(summary.startedAt()).isBeforeOrEqualTo(summary.completedAt());
        assertThat(summary.totalRows()).isEqualTo(2);
        assertThat(summary.successfulRows()).isEqualTo(1);
        assertThat(summary.rejectedRows()).isEqualTo(1);
        assertThat(summary.insertedRows()).isEqualTo(1);
        assertThat(summary.outcome()).isEqualTo("PARTIAL");
        assertThat(summary.correlationId()).isNotBlank();
        assertThat(summary.actorType()).isEqualTo("JOB");
        assertThat(summary.rejectedDetails()).allMatch(detail -> detail.startsWith("row=") && !detail.contains("LIMITED"));
    }

    @Test void aggregatesPreservationAndRejectedConflicts() {
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        when(processor.processCatalogEntryWithDetails(any(), any())).thenAnswer(invocation -> {
            CatalogRow row = invocation.getArgument(0);
            if ("PRESERVED".equals(row.symbol())) {
                return new RowProcessingResult(RowOutcome.EXISTING_RECORD_PRESERVED,
                        "Existing values preserved; seed differences not applied");
            }
            return RowProcessingResult.rejected(RowOutcome.REJECTED_DUPLICATE,
                    SafeReasonCode.IDENTITY_CONFLICT, "Provider code belongs to another identity");
        });
        MarketDataProperties properties = TestMarketDataProperties.configured();
        properties.getImporter().getProcessing().setBatchSize(1);
        StockImportServiceImpl importer = new StockImportServiceImpl(null, new StockCatalogRowValidator(),
                new StockMasterFactory(), processor, properties);
        CatalogRow preserved = new CatalogRow("yahoo", "YAHOO:NSE:PRESERVED.NS", "PRESERVED", "PRESERVED LIMITED", "NSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE");
        CatalogRow rejected = new CatalogRow("yahoo", "YAHOO:NSE:REJECTED.NS", "REJECTED", "REJECTED LIMITED", "NSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE");

        ImportSummary summary = importer.importCatalogDocument("test", new CatalogDocument("v1", "fp", List.of(preserved, rejected)));

        assertThat(summary.successfulRows()).isEqualTo(1);
        assertThat(summary.preservedRows()).isEqualTo(1);
        assertThat(summary.rejectedRows()).isEqualTo(1);
        assertThat(summary.conflictRows()).isEqualTo(2);
        assertThat(summary.preservationDetails()).hasSize(1)
                .allMatch(detail -> detail.toLowerCase().contains("preserved"));
        assertThat(summary.rejectedDetails()).containsExactly("row=2: IDENTITY_CONFLICT");
        assertThat(summary.reasonCounts()).containsEntry(SafeReasonCode.IDENTITY_CONFLICT, 1);
    }
}
