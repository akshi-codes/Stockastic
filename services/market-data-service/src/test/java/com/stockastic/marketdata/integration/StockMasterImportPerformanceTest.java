package com.stockastic.marketdata.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.TestMarketDataProperties;
import com.stockastic.marketdata.importer.pipeline.StockCatalogParser;
import com.stockastic.marketdata.importer.pipeline.StockImportRowProcessor;
import com.stockastic.marketdata.importer.persistence.StockMasterFactory;
import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.result.ImportSummary;
import com.stockastic.marketdata.importer.result.RowOutcome;
import com.stockastic.marketdata.importer.result.RowProcessingResult;
import com.stockastic.marketdata.importer.result.SafeReasonCode;
import com.stockastic.marketdata.importer.validation.StockCatalogRowValidator;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StockMasterImportPerformanceTest {
    @Test
    void processesApprovedTwoHundredRowCatalogWithinThirtySeconds() {
        StockCatalogParser parser = new StockCatalogParser(new ObjectMapper(), new DefaultResourceLoader());
        CatalogDocument document = parser.parseCatalogSource("classpath:stock-catalog/stock-universe-200.json");
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        when(processor.processCatalogEntryWithDetails(any(), any())).thenReturn(RowProcessingResult.of(RowOutcome.INSERTED));
        MarketDataProperties properties = TestMarketDataProperties.configured();
        properties.getImporter().getProcessing().setBatchSize(7);
        StockImportServiceImpl importer = new StockImportServiceImpl(null, new StockCatalogRowValidator(),
                new StockMasterFactory(), processor, properties);

        long started = System.nanoTime();
        var summary = importer.importCatalogDocument("approved-catalog", document);
        long elapsedMillis = Duration.ofNanos(System.nanoTime() - started).toMillis();

        assertThat(summary.insertedRows()).isEqualTo(200);
        assertThat(elapsedMillis).isLessThan(30_000);
        verify(processor, times(200)).processCatalogEntryWithDetails(any(), any());
    }

    @Test
    void stopsWithRetryableEvidenceWhenRowExceedsConfiguredTimeout() throws InterruptedException {
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        AtomicBoolean interrupted = new AtomicBoolean();
        AtomicBoolean completed = new AtomicBoolean();
        CountDownLatch entered = new CountDownLatch(1);
        when(processor.processCatalogEntryWithDetails(any(), any())).thenAnswer(invocation -> {
            entered.countDown();
            try {
                new CountDownLatch(1).await();
            } catch (InterruptedException ex) {
                interrupted.set(true);
            }
            completed.set(true);
            return RowProcessingResult.of(RowOutcome.INSERTED);
        });
        MarketDataProperties properties = TestMarketDataProperties.configured();
        properties.getImporter().getProcessing().setBatchSize(1);
        properties.getImporter().getProcessing().setRowTimeoutSeconds(1);
        StockImportServiceImpl importer = new StockImportServiceImpl(null, new StockCatalogRowValidator(),
                new StockMasterFactory(), processor, properties);
        CatalogDocument document = new StockCatalogParser(new ObjectMapper(), new DefaultResourceLoader())
                .parseCatalogSource("classpath:stock-catalog/stock-universe-200.json");

        long started = System.nanoTime();
        ImportSummary summary = importer.importCatalogDocument("approved-catalog", document);
        long elapsedMillis = Duration.ofNanos(System.nanoTime() - started).toMillis();

        assertThat(entered.await(100, TimeUnit.MILLISECONDS)).isTrue();
        assertThat(interrupted).isTrue();
        assertThat(completed).isTrue();
        assertThat(elapsedMillis).isLessThan(4_000);
        assertThat(summary.retryable()).isTrue();
        assertThat(summary.outcome()).isEqualTo("FAILED");
        assertThat(summary.rejectedRows()).isEqualTo(1);
        assertThat(summary.reasonCounts()).containsEntry(SafeReasonCode.DEPENDENCY_UNAVAILABLE, 1);
        verify(processor).processCatalogEntryWithDetails(any(), any());
    }
}
