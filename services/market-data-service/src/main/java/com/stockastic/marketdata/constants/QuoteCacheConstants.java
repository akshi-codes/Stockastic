package com.stockastic.marketdata.constants;

/**
 * Redis key fragments and freshness values owned by selected-stock quote retrieval.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public final class QuoteCacheConstants {
    public static final String LATEST_QUOTE_KEY_PREFIX = "quote:latest:";
    public static final String FLIGHT_KEY_PREFIX = "quote:flight:";
    public static final String FLIGHT_RESULT_KEY_PREFIX = "quote:flight:result:";
    public static final String REFRESH_COOLDOWN_KEY_PREFIX = "quote:refresh:cooldown:";
    public static final String REFRESH_COOLDOWN_VALUE = "attempted";
    public static final String PROVIDER_PERMIT_KEY_PREFIX = "quote:permit:";
    public static final String PROVIDER_RATE_KEY_PREFIX = "quote:rate:";
    public static final String CIRCUIT_OPEN_KEY = "quote:circuit:open";
    public static final String CIRCUIT_FAILURES_KEY = "quote:circuit:failures";
    public static final String CIRCUIT_HALF_OPEN_PROBE_KEY = "quote:circuit:half-open-probe";
    public static final String CIRCUIT_PROBE_VALUE = "probe";
    public static final String GLOBAL_PROVIDER_PERMIT_SUFFIX = "global";
    public static final String FLIGHT_OWNER_VALUE = "owned";
    /** Redis aliases retained for the cache key boundary; metric vocabulary lives in QuoteMetricConstants. */
    public static final String CIRCUIT_STATE_OPEN = QuoteMetricConstants.CIRCUIT_OPEN;
    public static final String CIRCUIT_STATE_CLOSED = QuoteMetricConstants.CIRCUIT_CLOSED;
    /** Cache aliases retained for compatibility; metric freshness vocabulary is centralized. */
    public static final String FRESHNESS_LIVE = QuoteMetricConstants.FRESHNESS_LIVE;
    public static final String FRESHNESS_DELAYED = QuoteMetricConstants.FRESHNESS_DELAYED;
    public static final String FRESHNESS_STALE = QuoteMetricConstants.FRESHNESS_STALE;
    public static final String FRESHNESS_UNAVAILABLE = QuoteMetricConstants.FRESHNESS_UNAVAILABLE;

    private QuoteCacheConstants() {
    }
}
