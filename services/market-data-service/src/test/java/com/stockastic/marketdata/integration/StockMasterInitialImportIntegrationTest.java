package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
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
class StockMasterInitialImportIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired StockImportServiceImpl importer;

    @Test
    void approvedInitialImportProducesTwoExchangeListingsPerIdentityNamespace() {
        jdbc.update("delete from market_data.stock_master");
        assertThat(importer.importConfiguredCatalog().insertedRows()).isEqualTo(200);
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master", Integer.class)).isEqualTo(200);
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master where exchange='NSE'", Integer.class)).isEqualTo(100);
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master where exchange='BSE'", Integer.class)).isEqualTo(100);
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master where sector is null", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(distinct provider_instrument_code) from market_data.stock_master", Integer.class)).isEqualTo(200);
        assertThat(jdbc.queryForObject("select count(distinct exchange || ':' || symbol) from market_data.stock_master", Integer.class)).isEqualTo(200);
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master where stock_id is null or created_at is null or updated_at is null", Integer.class)).isZero();
    }
}
