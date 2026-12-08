package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.importer.persistence.StockImportInsertExecutor;
import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.result.ImportSummary;
import com.stockastic.marketdata.importer.result.SafeReasonCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/**
 * Verifies the database uniqueness boundary, rather than only mocking its
 * classification after a constraint failure.
 */
@SpringBootTest
@ActiveProfiles("database")
@org.junit.jupiter.api.condition.EnabledIfSystemProperty(
        named = "postgres.integration-tests", matches = "true")
class StockMasterConcurrentProviderCodeConflictIntegrationTest {
    private static final String CONTESTED_CODE = "YAHOO:NSE:RACE.NS";

    @Autowired JdbcTemplate jdbc;
    @Autowired StockImportServiceImpl importer;
    @MockitoSpyBean StockImportInsertExecutor insertExecutor;

    @BeforeEach
    void clean() {
        jdbc.update("delete from market_data.stock_master");
    }

    @Test
    void rejectsConcurrentDifferentIdentityPreservesWinnerAndContinuesRows() throws Exception {
        insert("YAHOO:NSE:COMMITTED.NS", "COMMITTED", "COMMITTED LIMITED", "NSE");
        Map<String, Object> committedBefore = row("YAHOO:NSE:COMMITTED.NS");
        assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master "
                + "where provider_instrument_code = ? and exchange = ? and symbol = ?", Integer.class,
                CONTESTED_CODE, "NSE", "RACE")).isZero();

        ExecutorService winnerExecutor = Executors.newSingleThreadExecutor();
        AtomicReference<Map<String, Object>> winnerBeforeLoserAttempt = new AtomicReference<>();
        try {
            doAnswer(invocation -> {
                StockMaster candidate = invocation.getArgument(0);
                if (!CONTESTED_CODE.equals(candidate.getProviderInstrumentCode())) {
                    return invocation.callRealMethod();
                }

                // A separate connection commits the winner before the real
                // insert executes, reproducing the interleaving under test.
                winnerExecutor.submit(() -> {
                    insert(CONTESTED_CODE, "RACEWIN", "RACE WINNER LIMITED", "BSE");
                    winnerBeforeLoserAttempt.set(row(CONTESTED_CODE));
                })
                        .get(10, TimeUnit.SECONDS);
                return invocation.callRealMethod();
            }).when(insertExecutor).insert(any(StockMaster.class));

            CatalogRow contested = row("RACE", CONTESTED_CODE, "NSE");
            CatalogRow later = row("AFTER", "YAHOO:NSE:AFTER.NS", "NSE");
            ImportSummary summary = importer.importCatalogDocument("concurrent-conflict-test",
                    new CatalogDocument("race-v1", "race-fingerprint", List.of(
                            row("COMMITTED", "YAHOO:NSE:COMMITTED.NS", "NSE"),
                            contested,
                            later)));

            assertThat(summary.rejectedRows()).isEqualTo(1);
            assertThat(summary.conflictRows()).isEqualTo(1);
            assertThat(summary.reasonCounts()).containsEntry(SafeReasonCode.IDENTITY_CONFLICT, 1);
            assertThat(summary.successfulRows()).isEqualTo(2);
            assertThat(summary.insertedRows()).isEqualTo(1);
            assertThat(summary.unchangedRows()).isEqualTo(1);
            assertThat(summary.outcome()).isEqualTo("PARTIAL");

            assertThat(row(CONTESTED_CODE)).containsExactlyInAnyOrderEntriesOf(winnerBeforeLoserAttempt.get());
            assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master "
                    + "where provider_instrument_code = ? and symbol = ?",
                    Integer.class, CONTESTED_CODE, "RACE")).isZero();
            assertThat(row("YAHOO:NSE:COMMITTED.NS")).containsExactlyInAnyOrderEntriesOf(committedBefore);
            assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master "
                    + "where provider_instrument_code = ?", Integer.class,
                    "YAHOO:NSE:AFTER.NS")).isEqualTo(1);
            assertThat(jdbc.queryForObject("select count(*) from market_data.stock_master", Integer.class))
                    .isEqualTo(3);
        } finally {
            winnerExecutor.shutdownNow();
        }
    }

    private void insert(String providerCode, String symbol, String name, String exchange) {
        OffsetDateTime timestamp = OffsetDateTime.now();
        jdbc.update("insert into market_data.stock_master "
                        + "(stock_id, provider_instrument_code, symbol, name, exchange, market, sector, "
                        + "currency, instrument_type, status, created_at, updated_at) "
                        + "values (?, ?, ?, ?, ?, 'INDIA', 'IT', 'INR', 'EQUITY', 'ACTIVE', ?, ?)",
                UUID.randomUUID(), providerCode, symbol, name, exchange, timestamp, timestamp);
    }

    private Map<String, Object> row(String providerCode) {
        return jdbc.queryForMap("select stock_id, provider_instrument_code, symbol, name, exchange, market, "
                + "sector, currency, instrument_type, status, created_at, updated_at "
                + "from market_data.stock_master where provider_instrument_code = ?", providerCode);
    }

    private static CatalogRow row(String symbol, String providerCode, String exchange) {
        return new CatalogRow("yahoo", providerCode, symbol, symbol + " LIMITED", exchange, "INDIA",
                "IT", "INR", "EQUITY", "ACTIVE");
    }
}
