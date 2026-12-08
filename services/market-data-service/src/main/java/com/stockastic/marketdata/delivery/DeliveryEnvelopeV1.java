package com.stockastic.marketdata.delivery;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Service-local transport DTO; not a shared production DTO library. */
public record DeliveryEnvelopeV1(
        int contractVersion,
        UUID eventId,
        String eventType,
        String source,
        String destination,
        int schemaVersion,
        OffsetDateTime occurrenceTime,
        UUID correlationId,
        String deliveryStatus,
        int attempt,
        int maximumAttempts,
        JsonNode payload) {
}
