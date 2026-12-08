package com.stockastic.marketdata.constants;

import java.time.Duration;
import java.util.List;
import java.util.Set;

/**
 * Bounded Prometheus metric names, label names, and label values for quote retrieval.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public final class QuoteMetricConstants {
    public static final String PROVIDER_REQUESTS_COUNTER = "stockastic_market_quote_provider_requests_total";
    public static final String PROVIDER_LATENCY_TIMER = "stockastic_market_quote_provider_latency_seconds";
    public static final String REFRESH_COUNTER = "stockastic_market_quote_refresh_total";
    public static final String CACHE_OPERATIONS_COUNTER = "stockastic_market_quote_cache_operations_total";
    public static final String RETRY_COUNTER = "stockastic_market_quote_retry_total";
    public static final String CIRCUIT_STATE_GAUGE = "stockastic_market_quote_circuit_state";
    public static final String REDIS_COORDINATION_FAILURES_COUNTER =
            "stockastic_market_quote_redis_coordination_failures_total";
    public static final String UNAVAILABLE_COUNTER = "stockastic_market_quote_unavailable_total";
    public static final String LABEL_OUTCOME = "outcome";
    public static final String LABEL_FRESHNESS = "freshness";
    public static final String LABEL_REASON = "reason";
    public static final String LABEL_ATTEMPT = "attempt";
    public static final String LABEL_STATE = "state";

    public static final String CACHE_MISS = "miss";
    public static final String CACHE_HIT = "hit";
    public static final String CACHE_STALE = "stale";
    public static final String CACHE_INVALID = "invalid";
    public static final String CACHE_WRITE = "write";
    public static final String CACHE_EVICT = "evict";
    public static final String CACHE_FAILURE = "failure";

    public static final String OUTCOME_SUCCESS = "success";
    public static final String OUTCOME_FAILURE = "failure";
    public static final String REASON_COMPLETED = "completed";
    public static final String REASON_DEPENDENCY_FAILURE = "dependency_failure";
    public static final String REASON_HTTP = "http";
    public static final String REASON_RATE_LIMITED = "rate_limited";
    public static final String REASON_TRANSPORT = "transport";
    public static final String REASON_TRANSIENT = "transient";
    public static final String REASON_REDIS_DISABLED = "redis_disabled";
    public static final String REASON_CIRCUIT_FAILURE_RECORDING = "circuit_failure_recording";
    public static final String REASON_CIRCUIT_SUCCESS_RECORDING = "circuit_success_recording";
    public static final String REASON_WAIT_FAILURE = "wait_failure";
    public static final String REASON_PERMIT_RELEASE_FAILURE = "permit_release_failure";
    public static final String REASON_RELEASE_FAILURE = "release_failure";
    public static final String REASON_RESULT_PUBLISH_FAILURE = "result_publish_failure";
    public static final String REASON_RESULT_READ_FAILURE = "result_read_failure";

    public static final String REASON_REDIS_FAILURE = "redis_failure";
    public static final String REASON_PROVIDER_NO_PRICE = "provider_no_price";
    public static final String REASON_STALE_FALLBACK = "stale_fallback";
    public static final String REASON_PROVIDER_UNAVAILABLE = "provider_unavailable";
    public static final String REASON_REFRESH_TIMEOUT = "refresh_timeout";
    public static final String REASON_MARKET_DATA_UNAVAILABLE = "market_data_unavailable";

    public static final String CIRCUIT_STATE_CLOSED = "closed";
    public static final String CIRCUIT_STATE_OPEN = "open";
    public static final String CIRCUIT_STATE_HALF_OPEN = "half_open";
    public static final String CIRCUIT_CLOSED = CIRCUIT_STATE_CLOSED;
    public static final String CIRCUIT_OPEN = CIRCUIT_STATE_OPEN;
    public static final String CIRCUIT_HALF_OPEN = CIRCUIT_STATE_HALF_OPEN;

    public static final String FRESHNESS_LIVE = "LIVE";
    public static final String FRESHNESS_DELAYED = "DELAYED";
    public static final String FRESHNESS_STALE = "STALE";
    public static final String FRESHNESS_UNAVAILABLE = "UNAVAILABLE";

    public static final Duration RETENTION_EXPECTATION = Duration.ofDays(30);

    public static final List<String> CIRCUIT_STATES = List.of(CIRCUIT_CLOSED, CIRCUIT_OPEN, CIRCUIT_HALF_OPEN);
    public static final Set<String> CACHE_OUTCOMES = Set.of(CACHE_MISS, CACHE_HIT, CACHE_STALE, CACHE_INVALID,
            CACHE_WRITE, CACHE_EVICT, CACHE_FAILURE);
    public static final Set<String> FRESHNESS_VALUES = Set.of(FRESHNESS_LIVE, FRESHNESS_DELAYED, FRESHNESS_STALE,
            FRESHNESS_UNAVAILABLE);
    public static final Set<String> ALLOWED_LABEL_NAMES = Set.of(LABEL_OUTCOME, LABEL_REASON, LABEL_ATTEMPT,
            LABEL_FRESHNESS, LABEL_STATE);
    public static final Set<String> METRIC_NAMES = Set.of(PROVIDER_REQUESTS_COUNTER, PROVIDER_LATENCY_TIMER,
            REFRESH_COUNTER, CACHE_OPERATIONS_COUNTER, RETRY_COUNTER, CIRCUIT_STATE_GAUGE,
            REDIS_COORDINATION_FAILURES_COUNTER, UNAVAILABLE_COUNTER);

    private QuoteMetricConstants() { }
}
