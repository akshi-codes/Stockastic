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
class StockMasterPreservationIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired StockImportServiceImpl importer;

    @BeforeEach void clean() { jdbc.update("delete from market_data.stock_master"); }

    @Test
    void administratorValuesAreNeverOverwrittenBySeed() {
        importer.importConfiguredCatalog();
        var beforeNse = jdbc.queryForMap("select stock_id, created_at, updated_at from market_data.stock_master where provider_instrument_code='YAHOO:NSE:ADANIENT.NS'");
        var beforeBse = jdbc.queryForMap("select stock_id, created_at, updated_at from market_data.stock_master where provider_instrument_code='YAHOO:BSE:500325.BO'");
        jdbc.update("update market_data.stock_master set name='Administrator Name', sector='Administrator Sector', status='INACTIVE' where provider_instrument_code='YAHOO:NSE:ADANIENT.NS'");
        jdbc.update("update market_data.stock_master set name='Administrator BSE Name', sector='Administrator BSE Sector', status='INACTIVE' where provider_instrument_code='YAHOO:BSE:500325.BO'");
        var summary = importer.importConfiguredCatalog();
        var row = jdbc.queryForMap("select stock_id, name, sector, status, created_at, updated_at from market_data.stock_master where provider_instrument_code='YAHOO:NSE:ADANIENT.NS'");
        var bse = jdbc.queryForMap("select stock_id, name, sector, status, created_at, updated_at from market_data.stock_master where provider_instrument_code='YAHOO:BSE:500325.BO'");
        assertThat(summary.preservedRows()).isEqualTo(2);
        assertThat(summary.conflictRows()).isEqualTo(2);
        assertThat(summary.preservationDetails()).hasSize(2);
        assertThat(row).containsEntry("name", "Administrator Name").containsEntry("sector", "Administrator Sector").containsEntry("status", "INACTIVE");
        assertThat(bse).containsEntry("name", "Administrator BSE Name").containsEntry("sector", "Administrator BSE Sector").containsEntry("status", "INACTIVE");
        assertThat(row.get("stock_id")).isEqualTo(beforeNse.get("stock_id"));
        assertThat(row.get("created_at")).isEqualTo(beforeNse.get("created_at"));
        assertThat(row.get("updated_at")).isEqualTo(beforeNse.get("updated_at"));
        assertThat(bse.get("stock_id")).isEqualTo(beforeBse.get("stock_id"));
        assertThat(bse.get("created_at")).isEqualTo(beforeBse.get("created_at"));
        assertThat(bse.get("updated_at")).isEqualTo(beforeBse.get("updated_at"));
    }
}
