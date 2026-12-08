package com.stockastic.identity.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;

/** Run against a dedicated test database; never points at the development database by default. */
@EnabledIfSystemProperty(named = "wallet.postgres.tests", matches = "true")
class WalletProvisioningPostgresTest {
    private static JdbcTemplate jdbc;
    private static WalletProvisioningStore store;
    private static TransactionTemplate tx;

    @BeforeAll
    static void setup() {
        var source = new DriverManagerDataSource(
                System.getenv("WALLET_TEST_DB_URL"), System.getenv("WALLET_TEST_DB_USERNAME"),
                System.getenv("WALLET_TEST_DB_PASSWORD"));
        Flyway.configure().dataSource(source).schemas("identity").defaultSchema("identity")
                .locations("classpath:db/migration").load().migrate();
        jdbc = new JdbcTemplate(source);
        store = new WalletProvisioningStore(jdbc, mock(com.stockastic.identity.audit.AuditEventService.class));
        tx = new TransactionTemplate(new DataSourceTransactionManager(source));
    }

    @Test
    void rollbackRemovesIntentAndNoPendingWorkRemainsForIt() {
        UUID id = UUID.randomUUID();
        tx.executeWithoutResult(status -> {
            store.enqueue(id, UUID.randomUUID());
            status.setRollbackOnly();
        });
        assertThat(store.claim(id)).isEmpty();
    }

    @Test
    void duplicateEnqueueIsRejectedAndConcurrentClaimsHaveOneWinner() throws Exception {
        UUID id = UUID.randomUUID();
        tx.executeWithoutResult(status -> store.enqueue(id, UUID.randomUUID()));
        assertThatThrownBy(() -> tx.executeWithoutResult(status -> store.enqueue(id, UUID.randomUUID())))
                .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
        var attempts = new ArrayList<Callable<Boolean>>();
        for (int i = 0; i < 8; i++) attempts.add(() -> tx.execute(status -> store.claim(id).isPresent()));
        try (var executor = Executors.newFixedThreadPool(8)) {
            int winners = 0;
            for (var result : executor.invokeAll(attempts)) if (result.get()) winners++;
            assertThat(winners).isEqualTo(1);
        }
        tx.executeWithoutResult(status -> store.finish(id, true, "CREATED"));
        assertThat(store.claim(id)).isEmpty();
        assertThat(state(id)).isEqualTo("SUCCEEDED");
        jdbc.update("DELETE FROM identity.wallet_provisioning WHERE user_id = ?", id);
    }

    @Test
    void pendingSurvivesStoreRestartAndInterruptedAttemptIsNotReplayed() {
        UUID id = UUID.randomUUID();
        tx.executeWithoutResult(status -> store.enqueue(id, UUID.randomUUID()));
        var restarted = new WalletProvisioningStore(jdbc, mock(com.stockastic.identity.audit.AuditEventService.class));
        assertThat(restarted.pending()).contains(id);
        tx.executeWithoutResult(status -> assertThat(restarted.claim(id)).isPresent());
        jdbc.update("UPDATE identity.wallet_provisioning SET updated_at = CURRENT_TIMESTAMP - INTERVAL '2 minutes' WHERE user_id = ?", id);
        restarted.reconcileInterrupted();
        assertThat(state(id)).isEqualTo("RECONCILIATION_REQUIRED");
        assertThat(restarted.claim(id)).isEmpty();
        assertThat(restarted.pending()).doesNotContain(id);
        jdbc.update("DELETE FROM identity.wallet_provisioning WHERE user_id = ?", id);
    }

    private String state(UUID id) {
        return jdbc.queryForObject("SELECT state FROM identity.wallet_provisioning WHERE user_id = ?", String.class, id);
    }
}
