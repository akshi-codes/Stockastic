package com.stockastic.marketdata.importer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.pipeline.StockCatalogParser;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import static org.assertj.core.api.Assertions.assertThat;

class ApprovedStockCatalogTest {
    @Test
    void approvedCatalogHasExpectedBalancedYahooListings() {
        CatalogDocument document = new StockCatalogParser(new ObjectMapper(), new DefaultResourceLoader())
                .parseCatalogSource("classpath:stock-catalog/stock-universe-200.json");
        assertThat(document.stocks()).hasSize(200);
        assertThat(document.stocks()).extracting(CatalogRow::exchange)
                .containsOnly("NSE", "BSE");
        assertThat(document.stocks().stream().filter(row -> "NSE".equals(row.exchange())).count()).isEqualTo(100);
        assertThat(document.stocks().stream().filter(row -> "BSE".equals(row.exchange())).count()).isEqualTo(100);
        assertThat(document.stocks()).allSatisfy(row -> {
            assertThat(row.provider()).isEqualTo("yahoo");
            assertThat(row.providerInstrumentCode()).matches("YAHOO:(NSE|BSE):[^:]+\\.(NS|BO)");
            assertThat(row.symbol()).isNotBlank();
            assertThat(row.name()).isNotBlank();
            assertThat(row.sector()).isNotBlank();
            assertThat(row.providerInstrumentCode()).doesNotMatch(".*\\.0");
        });
        assertThat(document.sourceFingerprint()).hasSize(64);
    }
}
