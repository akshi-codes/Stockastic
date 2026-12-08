package com.stockastic.marketdata.delivery;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DeliveryAcknowledgementV1(
        UUID eventId,
        int schemaVersion,
        UUID correlationId,
        OffsetDateTime acceptedAtUtc,
        String deliveryStatus) {
}
