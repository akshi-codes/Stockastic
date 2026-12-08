package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

/** Enable with -Dpostgres.integration-tests=true while the shared local PostgreSQL is running. */
@SpringBootTest(properties = "logging.structured.format.console=logstash")
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class IdentityServicePostgresIntegrationTest {

    private static final String OWNED_SCHEMA = "identity";

    @Autowired
    private DataSource dataSource;

    @Autowired
    private Flyway flyway;

    @Autowired
    private Environment environment;

    @Test
    void databaseProfileMigratesOnlyTheIdentitySchema() throws Exception {
        assertThat(flyway.info().current()).isNotNull();
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("4");
        assertThat(flyway.getConfiguration().getDefaultSchema()).isEqualTo(OWNED_SCHEMA);
        assertThat(flyway.getConfiguration().getSchemas()).containsExactly(OWNED_SCHEMA);

        try (Connection connection = dataSource.getConnection()) {
            assertThat(schemaExists(connection, OWNED_SCHEMA)).isTrue();
            assertThat(tableExists(connection, OWNED_SCHEMA, "flyway_schema_history")).isTrue();
            assertThat(tableExists(connection, OWNED_SCHEMA, "audit_log")).isTrue();
            assertThat(tableExists(connection, OWNED_SCHEMA, "user_account")).isTrue();
            assertThat(tableExists(connection, OWNED_SCHEMA, "user_credential")).isTrue();
            assertThat(tableExists(connection, OWNED_SCHEMA, "registration_consent")).isTrue();
            assertThat(tableExists(connection, OWNED_SCHEMA, "refresh_session")).isTrue();
            assertThat(tableExists(connection, OWNED_SCHEMA, "failed_login_attempt")).isTrue();
        }
    }

    @Test
    void hibernateSchemaGenerationRemainsDisabled() {
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("none");
        assertThat(environment.getProperty("spring.jpa.properties.hibernate.default_schema"))
                .isEqualTo(OWNED_SCHEMA);
    }

    @Test
    void migrationHistoryValidatesAndRepeatedMigrationIsIdempotent() {
        flyway.validate();
        int appliedMigrations = flyway.info().applied().length;

        flyway.migrate();

        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.info().applied()).hasSize(appliedMigrations);
        assertThat(flyway.info().current()).isNotNull();
    }

    private boolean schemaExists(Connection connection, String schema) throws Exception {
        String sql = "SELECT EXISTS (SELECT 1 FROM information_schema.schemata WHERE schema_name = ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBoolean(1);
            }
        }
    }

    private boolean tableExists(Connection connection, String schema, String table) throws Exception {
        String sql = "SELECT EXISTS (SELECT 1 FROM information_schema.tables "
                + "WHERE table_schema = ? AND table_name = ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, table);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getBoolean(1);
            }
        }
    }
}
