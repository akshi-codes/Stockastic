package com.stockastic.marketdata.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Public v1 selected-stock quote response. Nullable numeric values remain
 * explicit so consumers cannot mistake unavailable data for zero.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public record QuoteResponse(
        UUID stockId,
        String symbol,
        String name,
        String currency,
        String market,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal lastPrice,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal changeAmount,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal changePercent,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal open,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal high,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal low,
        @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal previousClose,
        @JsonInclude(JsonInclude.Include.ALWAYS) Long volume,
        String marketStatus,
        @JsonInclude(JsonInclude.Include.ALWAYS) Instant providerTimestampUtc,
        QuoteFreshness freshness) {
}
