package com.stockastic.tradingservice.eligibility;

import java.time.Instant;
import java.util.UUID;

/** Transient Market Data-owned stock-entry eligibility data. */
public record StockEligibilityDecision(
        UUID stockId,
        boolean exists,
        boolean active,
        boolean supported,
        boolean tradable,
        String reasonCode,
        Instant evaluatedAtUtc,
        String freshness) {

    public boolean isEligibleFor(UUID requestedStockId) {
        return requestedStockId != null
                && requestedStockId.equals(stockId)
                && exists
                && active
                && supported
                && tradable
                && ("LIVE".equals(freshness) || "DELAYED".equals(freshness));
    }
}
