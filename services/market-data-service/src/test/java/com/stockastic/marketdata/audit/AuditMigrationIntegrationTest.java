package com.stockastic.marketdata.audit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class AuditMigrationIntegrationTest {
    @Autowired JdbcTemplate jdbcTemplate;

    @Test
    void createsOwnedAuditTableAndIndexes() {
        assertThat(jdbcTemplate.queryForObject("SELECT to_regclass('market_data.audit_log')", String.class))
                .isEqualTo("market_data.audit_log");
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pg_indexes WHERE schemaname = 'market_data' AND tablename = 'audit_log'", Integer.class))
                .isEqualTo(5);
    }

    @Test
    void auditTableHasNoCrossSchemaForeignKeys() {
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM information_schema.table_constraints WHERE table_schema = 'market_data' AND table_name = 'audit_log' AND constraint_type = 'FOREIGN KEY'", Integer.class))
                .isZero();
    }
}
