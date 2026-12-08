package com.stockastic.tradingservice.config;

/**
 * Database ownership conventions for the trading service.
 *
 * <p>The schema is a service boundary, not a deployment-time switch. Keeping
 * the value here gives JPA mappings, startup validation, and tests one source
 * of truth.</p>
 */
public final class TradingDatabaseConventions {
    public static final String OWNED_SCHEMA = "trading";
    public static final String MIGRATION_LOCATION = "classpath:db/migration";

    private TradingDatabaseConventions() {
    }
}
