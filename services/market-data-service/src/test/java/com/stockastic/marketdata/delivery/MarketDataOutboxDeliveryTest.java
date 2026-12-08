package com.stockastic.marketdata.delivery;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarketDataOutboxDeliveryTest {
    @Test
    void ownsOnlyTheApprovedFinalizedCandleEventAndCommitsAsPendingIntent() {
        var record = new MarketDataOutboxRecord(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-09-17T00:00:00Z"), JsonNodeFactory.instance.objectNode());
        assertThat(record.getEventType()).isEqualTo("MARKET_5M_CANDLE_CLOSED");
        assertThat(record.getSource()).isEqualTo("market-data-service");
        assertThat(record.getDeliveryStatus()).isEqualTo(ProducerOutboxStatus.PENDING);
        assertThat(record.getAttemptCount()).isZero();
        assertThat(record.getDestination()).isNull();
    }

    @Test
    void classifiesAttemptsAndEnforcesReplayBound() {
        var record = new MarketDataOutboxRecord(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                OffsetDateTime.parse("2026-09-17T00:00:00Z"), JsonNodeFactory.instance.objectNode());
        var now = OffsetDateTime.parse("2026-09-17T00:00:00Z");
        record.claim(now);
        record.recordAttempt(DeliveryFailureClassifier.Classification.BUSINESS, "safe", now);
        assertThat(record.getDeliveryStatus()).isEqualTo(ProducerOutboxStatus.FAILED);
        record.replay("operator-1", now);
        assertThat(record.getReplayCount()).isEqualTo(1);
        record.replay("operator-1", now);
        record.replay("operator-1", now);
        assertThatThrownBy(() -> record.replay("operator-1", now))
                .isInstanceOf(IllegalStateException.class);
    }
}
