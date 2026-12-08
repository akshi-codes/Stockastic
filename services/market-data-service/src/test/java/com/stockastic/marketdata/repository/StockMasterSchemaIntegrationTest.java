package com.stockastic.marketdata.repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class StockMasterSchemaIntegrationTest {
    @Autowired JdbcTemplate jdbc;

    @Test
    void stockMasterHasCompleteSchemaAndConstraints() {
        assertThat(jdbc.queryForObject("select count(*) from information_schema.columns where table_schema='market_data' and table_name='stock_master'", Integer.class)).isEqualTo(12);
        assertThat(jdbc.queryForObject("select count(*) from information_schema.table_constraints where table_schema='market_data' and table_name='stock_master' and constraint_type in ('PRIMARY KEY','UNIQUE','CHECK')", Integer.class)).isGreaterThanOrEqualTo(12);
    }
}
