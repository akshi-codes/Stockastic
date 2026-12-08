package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class StockMasterRepeatImportIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired StockImportServiceImpl importer;

    @BeforeEach void clean() { jdbc.update("delete from market_data.stock_master"); }

    @Test
    void repeatImportPreservesIdentityValuesAndTimestamps() {
        importer.importConfiguredCatalog();
        var beforeNse = jdbc.queryForMap("select stock_id, provider_instrument_code, symbol, name, exchange, market, sector, currency, instrument_type, status, created_at, updated_at from market_data.stock_master where provider_instrument_code='YAHOO:NSE:ADANIENT.NS'");
        var beforeBse = jdbc.queryForMap("select stock_id, provider_instrument_code, symbol, name, exchange, market, sector, currency, instrument_type, status, created_at, updated_at from market_data.stock_master where provider_instrument_code='YAHOO:BSE:500325.BO'");
        var summary = importer.importConfiguredCatalog();
        var afterNse = jdbc.queryForMap("select stock_id, provider_instrument_code, symbol, name, exchange, market, sector, currency, instrument_type, status, created_at, updated_at from market_data.stock_master where provider_instrument_code='YAHOO:NSE:ADANIENT.NS'");
        var afterBse = jdbc.queryForMap("select stock_id, provider_instrument_code, symbol, name, exchange, market, sector, currency, instrument_type, status, created_at, updated_at from market_data.stock_master where provider_instrument_code='YAHOO:BSE:500325.BO'");
        assertThat(summary.unchangedRows()).isEqualTo(200);
        assertThat(summary.insertedRows()).isZero();
        assertThat(summary.preservedRows()).isZero();
        assertThat(summary.successfulRows()).isEqualTo(200);
        assertThat(summary.rejectedRows()).isZero();
        assertThat(summary.conflictRows()).isZero();
        assertThat(summary.outcome()).isEqualTo("SUCCESS");
        assertThat(afterNse).containsExactlyInAnyOrderEntriesOf(beforeNse);
        assertThat(afterBse).containsExactlyInAnyOrderEntriesOf(beforeBse);
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master", Integer.class)).isEqualTo(200);
    }
}
