package com.stockastic.marketdata.delivery;

import java.time.OffsetDateTime;

/** Adapter seam for a future approved consumer-owned internal REST receiver. */
@FunctionalInterface
public interface DeliveryTransport {
    DeliveryAcknowledgementV1 deliver(DeliveryEnvelopeV1 envelope, OffsetDateTime deadlineAt)
            throws DeliveryTransportException;
}
