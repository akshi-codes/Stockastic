package com.stockastic.tradingservice.client;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/** Transport DTO for the already-approved authenticated execution event. */
public record MarketDataExecutionEvent(
        String type,
        UUID eventId,
        long sequence,
        UUID stockId,
        String symbol,
        BigDecimal price,
        BigDecimal change,
        BigDecimal changePercent,
        OffsetDateTime providerTimestampUtc,
        OffsetDateTime receivedAtUtc,
        Freshness freshness) {

    public static final String TYPE = "market-data.realtime-price.updated";

    public boolean isApprovedExecutionEvent() {
        return TYPE.equals(type);
    }

    public enum Freshness { LIVE, DELAYED, STALE, UNAVAILABLE }
}
