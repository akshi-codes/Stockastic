package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.importer.pipeline.StockCatalogParser;
import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class StockMasterOmissionAndRetryIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired StockImportServiceImpl importer;
    @Autowired StockCatalogParser parser;

    @BeforeEach void clean() { jdbc.update("delete from market_data.stock_master"); }

    @Test
    void omittedRowsRemainAndRetryConvergesWithoutDuplicates() {
        var document = parser.parseCatalogSource("classpath:stock-catalog/stock-universe-200.json");
        importer.importConfiguredCatalog();
        var omitted = new com.stockastic.marketdata.importer.source.CatalogDocument(document.catalogVersion(), document.sourceFingerprint(), document.stocks().subList(0, 199));
        var firstRetry = importer.importCatalogDocument("later-approved-catalog", omitted);
        var secondRetry = importer.importCatalogDocument("later-approved-catalog", omitted);
        assertThat(firstRetry.insertedRows()).isZero();
        assertThat(firstRetry.unchangedRows()).isEqualTo(199);
        assertThat(secondRetry.unchangedRows()).isEqualTo(199);
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master", Integer.class)).isEqualTo(200);
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master where provider_instrument_code='YAHOO:NSE:ADANIENT.NS'", Integer.class)).isEqualTo(1);
    }
}
