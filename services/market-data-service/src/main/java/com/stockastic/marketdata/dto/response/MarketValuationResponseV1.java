package com.stockastic.marketdata.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Versioned valuation response. A price is deliberately nullable when unavailable. */
public record MarketValuationResponseV1(List<Valuation> valuations) {
    public record Valuation(
            UUID stockId,
            String currency,
            @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal price,
            OffsetDateTime valuationTimestampUtc,
            Freshness freshness,
            String reason) {
    }

    public enum Freshness {
        LIVE,
        DELAYED,
        STALE,
        UNAVAILABLE
    }
}
