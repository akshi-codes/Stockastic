package com.stockastic.marketdata.contract;

import com.stockastic.marketdata.constants.QuoteMetricConstants;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class MarketDataAlertContractTest {
    private static final Path CONTRACT = Path.of("..", "..", "specs", "006-md-us-004-display-current-quote", "contracts", "market-data-alerts.md");
    private static final Map<String, String> REQUIRED_METRIC_LABELS = Map.of(
            "stockastic_market_quote_provider_requests_total", "`outcome`, `reason`, `attempt`",
            "stockastic_market_quote_provider_latency_seconds", "`outcome`",
            "stockastic_market_quote_refresh_total", "`outcome`, `reason`, `freshness`",
            "stockastic_market_quote_cache_operations_total", "`outcome`, `freshness`",
            "stockastic_market_quote_retry_total", "`reason`, `attempt`",
            "stockastic_market_quote_circuit_state", "`state`",
            "stockastic_market_quote_redis_coordination_failures_total", "`reason`",
            "stockastic_market_quote_unavailable_total", "`reason`, `freshness`");

    @Test
    void fixesAlertNamesMetricNamesRetentionAndSensitiveLabelBoundary() throws Exception {
        String contract = Files.readString(CONTRACT);
        assertThat(contract).contains("MarketDataProviderFailureRateHigh", "MarketDataCircuitOpenTooLong",
                "MarketDataRedisCoordinationFailures", "stockastic_market_quote_provider_requests_total",
                "stockastic_market_quote_circuit_state", "stockastic_market_quote_redis_coordination_failures_total",
                "Metrics are retained for 30 days", "MUST NOT use stock symbol", "correlation ID");
    }

    @Test
    void verifiesEveryAlertUsesAnEmittedMetricWithExactContractLabels() throws Exception {
        String contract = Files.readString(CONTRACT);
        REQUIRED_METRIC_LABELS.forEach((metric, labels) -> {
            String row = Pattern.compile("^\\| `" + Pattern.quote(metric) + "` \\|.*$", Pattern.MULTILINE)
                    .matcher(contract).results().map(match -> match.group()).findFirst().orElseThrow();
            assertThat(row).contains(labels);
            assertThat(QuoteMetricConstants.METRIC_NAMES).contains(metric);
        });

        assertThat(QuoteMetricConstants.METRIC_NAMES).containsExactlyInAnyOrderElementsOf(
                REQUIRED_METRIC_LABELS.keySet());
        assertThat(QuoteMetricConstants.ALLOWED_LABEL_NAMES)
                .containsExactlyInAnyOrder("outcome", "reason", "attempt", "freshness", "state");
        assertThat(QuoteMetricConstants.CIRCUIT_STATES)
                .containsExactly("closed", "open", "half_open");
        assertThat(QuoteMetricConstants.FRESHNESS_VALUES)
                .containsExactlyInAnyOrder("LIVE", "DELAYED", "STALE", "UNAVAILABLE");
        assertThat(QuoteMetricConstants.CACHE_OUTCOMES)
                .containsExactlyInAnyOrder("miss", "hit", "stale", "invalid", "write", "evict", "failure");
        assertThat(Set.of(QuoteMetricConstants.OUTCOME_SUCCESS, QuoteMetricConstants.OUTCOME_FAILURE))
                .containsExactlyInAnyOrder("success", "failure");
        assertThat(Set.of(QuoteMetricConstants.REASON_HTTP, QuoteMetricConstants.REASON_RATE_LIMITED,
                QuoteMetricConstants.REASON_TRANSPORT, QuoteMetricConstants.REASON_TRANSIENT))
                .containsExactlyInAnyOrder("http", "rate_limited", "transport", "transient");
        assertThat(QuoteMetricConstants.RETENTION_EXPECTATION).isEqualTo(Duration.ofDays(30));
    }

    @Test
    void rejectsSensitiveOrUnboundedMetricLabelVocabulary() {
        Set<String> prohibited = Set.of("symbol", "stock_id", "listing_code", "correlation_id", "provider_payload",
                "url", "credentials", "exception_text");

        assertThat(QuoteMetricConstants.ALLOWED_LABEL_NAMES).doesNotContainAnyElementsOf(prohibited);
        assertThat(QuoteMetricConstants.METRIC_NAMES).allMatch(name -> name.startsWith("stockastic_market_quote_"));
    }
}
