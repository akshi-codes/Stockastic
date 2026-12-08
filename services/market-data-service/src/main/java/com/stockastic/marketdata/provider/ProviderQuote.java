package com.stockastic.marketdata.provider;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Provider-boundary quote values before application normalization and caching.
 * It contains no raw response payload, credentials, or endpoint details.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public record ProviderQuote(
        String listingCode,
        String currency,
        BigDecimal lastPrice,
        BigDecimal previousClose,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        Long volume,
        String marketStatus,
        Instant providerTimestampUtc) {
}
