package com.stockastic.portfolio.audit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class AuditMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void v2CreatesUniformEnvelopeColumnsAndRequiredIndexes() {
        Integer tableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'portfolio' AND table_name = 'audit_log'",
                Integer.class);
        Integer columnCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = 'portfolio' AND table_name = 'audit_log'",
                Integer.class);
        Integer indexCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_indexes WHERE schemaname = 'portfolio' AND tablename = 'audit_log' "
                        + "AND indexname IN ('ix_portfolio_audit_log_correlation_id', 'ix_portfolio_audit_log_entity', "
                        + "'ix_portfolio_audit_log_actor_id', 'ix_portfolio_audit_log_occurred_at')",
                Integer.class);

        assertThat(tableCount).isOne();
        assertThat(columnCount).isEqualTo(17);
        assertThat(indexCount).isEqualTo(4);
    }

    @Test
    @Transactional
    void databaseRejectsAuditUpdatesAndDeletes() {
        UUID auditId = UUID.randomUUID();
        jdbcTemplate.update("INSERT INTO portfolio.audit_log "
                        + "(audit_id, service_name, schema_version, actor_type, action, entity_type, outcome, reason_code, "
                        + "correlation_id, trace_id, request_id, metadata) VALUES (?, ?, 1, 'SYSTEM', ?, ?, 'SUCCESS', 'NONE', ?, ?, ?, '{}'::jsonb)",
                auditId, "portfolio-service", "wallet.funded", "Wallet", UUID.randomUUID(), "trace", "request");

        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE portfolio.audit_log SET reason_code = 'NOOP' WHERE audit_id = ?", auditId))
                .hasMessageContaining("append-only");
        assertThatThrownBy(() -> jdbcTemplate.update(
                "DELETE FROM portfolio.audit_log WHERE audit_id = ?", auditId))
                .hasMessageContaining("append-only");
    }
}
