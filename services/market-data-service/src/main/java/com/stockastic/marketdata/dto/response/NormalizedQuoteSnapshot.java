package com.stockastic.marketdata.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Validated transient quote state retained for cache and response mapping.
 * Provider timestamps are preserved so later freshness decisions never infer
 * currentness from the time a snapshot was stored.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public record NormalizedQuoteSnapshot(
        UUID stockId,
        String listingCode,
        String providerInstrumentCode,
        String name,
        String currency,
        BigDecimal lastPrice,
        BigDecimal changeAmount,
        BigDecimal changePercent,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal previousClose,
        Long volume,
        String marketStatus,
        Instant providerTimestampUtc,
        QuoteFreshness freshness,
        Instant cachedAtUtc,
        Instant cacheExpiresAtUtc) {
}
