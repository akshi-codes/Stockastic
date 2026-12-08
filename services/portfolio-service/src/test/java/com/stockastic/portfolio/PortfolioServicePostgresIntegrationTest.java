package com.stockastic.portfolio;

import static org.assertj.core.api.Assertions.assertThat;

import com.stockastic.portfolio.dto.internal.PortfolioAccountWalletResult;
import com.stockastic.portfolio.dto.request.PortfolioAccountWalletRequest;
import com.stockastic.portfolio.service.PortfolioAccountWalletService;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class PortfolioServicePostgresIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Environment environment;

    @Autowired
    private PortfolioAccountWalletService accountWalletService;

    @Test
    void flywayCreatesOwnedSchemaAndStoresHistoryThere() {
        String schema = environment.getProperty("OWNED_SCHEMA", "portfolio");

        Integer schemaCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.schemata WHERE schema_name = ?",
                Integer.class,
                schema);
        Integer historyCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + quoteIdentifier(schema) + ".flyway_schema_history",
                Integer.class);

        assertThat(schemaCount).isEqualTo(1);
        assertThat(historyCount).isGreaterThanOrEqualTo(1);
    }

    @Test
    void databaseProfileDisablesHibernateSchemaGeneration() {
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("none");
        assertThat(environment.getProperty("spring.jpa.open-in-view")).isEqualTo("false");
        assertThat(environment.getProperty("spring.jpa.properties.hibernate.default_schema"))
                .isEqualTo(environment.getProperty("OWNED_SCHEMA", "portfolio"));
    }

    @Test
    void databaseProfileUsesOwnedSchemaForFlyway() {
        String schema = environment.getProperty("OWNED_SCHEMA", "portfolio");

        assertThat(environment.getProperty("spring.flyway.enabled")).isEqualTo("true");
        assertThat(environment.getProperty("spring.flyway.default-schema")).isEqualTo(schema);
        assertThat(Arrays.stream(environment.getProperty("spring.flyway.schemas", "").split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toSet()))
                .isEqualTo(Set.of(schema));
        assertThat(environment.getProperty("spring.flyway.locations"))
                .isEqualTo("classpath:db/migration");
        assertThat(environment.getProperty("spring.flyway.create-schemas")).isEqualTo("true");
    }

    @Test
    void migrationCreatesOnlyOwnedPortfolioTablesAndExpectedForeignKeys() {
        String schema = environment.getProperty("OWNED_SCHEMA", "portfolio");

        Integer nonHistoryTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = ? AND table_name <> 'flyway_schema_history'",
                Integer.class,
                schema);
        Integer foreignKeyCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_constraint constraint_row "
                        + "JOIN pg_namespace schema_row ON schema_row.oid = constraint_row.connamespace "
                        + "WHERE schema_row.nspname = ? AND constraint_row.contype = 'f'",
                Integer.class,
                schema);

        assertThat(nonHistoryTableCount).isEqualTo(3);
        Integer ownedTableCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = ? AND table_name IN ('audit_log', 'portfolio_account', 'wallet')",
                Integer.class,
                schema);
        assertThat(ownedTableCount).isEqualTo(3);
        assertThat(foreignKeyCount).isOne();

        Integer crossSchemaForeignKeyCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pg_constraint constraint_row "
                        + "JOIN pg_namespace source_schema ON source_schema.oid = constraint_row.connamespace "
                        + "JOIN pg_class referenced_table ON referenced_table.oid = constraint_row.confrelid "
                        + "JOIN pg_namespace referenced_schema ON referenced_schema.oid = referenced_table.relnamespace "
                        + "WHERE source_schema.nspname = ? AND referenced_schema.nspname <> ? "
                        + "AND constraint_row.contype = 'f'",
                Integer.class,
                schema, schema);
        assertThat(crossSchemaForeignKeyCount).isZero();
    }

    @Test
    void concurrentAccountWalletCreatesReturnOneCreatedAndOneRetrieved() throws Exception {
        UUID userId = UUID.randomUUID();
        PortfolioAccountWalletRequest request = new PortfolioAccountWalletRequest(userId, "INVESTOR", "ACTIVE");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> concurrentEnsure(request, ready, start));
            var second = executor.submit(() -> concurrentEnsure(request, ready, start));
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            PortfolioAccountWalletResult firstResult = first.get(30, TimeUnit.SECONDS);
            PortfolioAccountWalletResult secondResult = second.get(30, TimeUnit.SECONDS);

            assertThat(Set.of(firstResult.result(), secondResult.result()))
                    .containsExactlyInAnyOrder(PortfolioAccountWalletResult.ResultType.CREATED,
                            PortfolioAccountWalletResult.ResultType.RETRIEVED);
            assertThat(firstResult.account().getAccountId())
                    .isEqualTo(secondResult.account().getAccountId());
            assertThat(firstResult.wallet().getWalletId())
                    .isEqualTo(secondResult.wallet().getWalletId());
        } finally {
            executor.shutdownNow();
        }
    }

    private PortfolioAccountWalletResult concurrentEnsure(
            PortfolioAccountWalletRequest request,
            CountDownLatch ready,
            CountDownLatch start) throws InterruptedException {
        ready.countDown();
        assertThat(start.await(10, TimeUnit.SECONDS)).isTrue();
        return accountWalletService.ensure(request, UUID.randomUUID(), UUID.randomUUID(),
                "trace-postgres", "request-postgres");
    }

    private static String quoteIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }
}
