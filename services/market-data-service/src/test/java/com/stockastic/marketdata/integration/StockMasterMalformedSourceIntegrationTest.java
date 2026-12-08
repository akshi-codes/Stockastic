package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.TestMarketDataProperties;
import com.stockastic.marketdata.importer.*;
import com.stockastic.marketdata.importer.exception.StockImportException;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.result.ImportSummary;
import com.stockastic.marketdata.importer.pipeline.StockCatalogParser;
import com.stockastic.marketdata.importer.pipeline.StockImportRowProcessor;
import com.stockastic.marketdata.importer.persistence.StockMasterFactory;
import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.DefaultResourceLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class StockMasterMalformedSourceIntegrationTest {
    @Test void rejectsEmptyStructureBeforeMutation() {
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        MarketDataProperties properties = TestMarketDataProperties.configured();
        StockImportServiceImpl importer = new StockImportServiceImpl(null, new com.stockastic.marketdata.importer.validation.StockCatalogRowValidator(),
                new StockMasterFactory(), processor, properties);
        var summary = importer.importCatalogDocument("malformed", new CatalogDocument("v1", "fp", List.of()));
        assertThat(summary.outcome()).isEqualTo("FAILED");
        assertThat(summary.retryable()).isFalse();
        assertThat(summary.safeReasons()).containsExactly("MALFORMED_CATALOG");
        verifyNoInteractions(processor);
    }

    @Test void returnsSafeEvidenceForMalformedAndUnreadableSources(@TempDir Path directory) throws Exception {
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        var properties = TestMarketDataProperties.configured();
        var importer = new StockImportServiceImpl(new StockCatalogParser(new ObjectMapper(), new DefaultResourceLoader()),
                new com.stockastic.marketdata.importer.validation.StockCatalogRowValidator(), new StockMasterFactory(), processor, properties);
        Path invalidJson = directory.resolve("invalid.json");
        Path missingStocks = directory.resolve("missing-stocks.json");
        Path emptyStocks = directory.resolve("empty-stocks.json");
        Files.writeString(invalidJson, "{\"stocks\":[");
        Files.writeString(missingStocks, "{}");
        Files.writeString(emptyStocks, "{\"stocks\":[]}");

        assertThat(importer.importCatalogSource(invalidJson.toUri().toString())).satisfies(this::assertMalformed);
        assertThat(importer.importCatalogSource(missingStocks.toUri().toString())).satisfies(this::assertMalformed);
        assertThat(importer.importCatalogSource(emptyStocks.toUri().toString())).satisfies(this::assertMalformed);
        var unreadable = importer.importCatalogSource(directory.resolve("does-not-exist.json").toUri().toString());
        assertThat(unreadable.outcome()).isEqualTo("FAILED");
        assertThat(unreadable.retryable()).isTrue();
        assertThat(unreadable.safeReasons()).containsExactly("SOURCE_UNREADABLE");
        verifyNoInteractions(processor);
    }

    private void assertMalformed(ImportSummary summary) {
        assertThat(summary.outcome()).isEqualTo("FAILED");
        assertThat(summary.retryable()).isFalse();
        assertThat(summary.safeReasons()).containsExactly("MALFORMED_CATALOG");
    }
}
