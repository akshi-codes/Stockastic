package com.stockastic.marketdata.delivery;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarketDataDeliveryFailureTest {
    @Test
    void usesTheApprovedFiveAttemptBackoff() {
        assertThat(DeliveryPolicyV1.BACKOFF).containsExactly(
                Duration.ofSeconds(1), Duration.ofSeconds(5), Duration.ofSeconds(30),
                Duration.ofMinutes(2), Duration.ofMinutes(5));
        assertThat(DeliveryPolicyV1.canAttempt(4, Instant.parse("2026-09-17T00:00:00Z"),
                Instant.parse("2026-09-17T00:01:00Z"))).isTrue();
        assertThat(DeliveryPolicyV1.canAttempt(5, Instant.parse("2026-09-17T00:00:00Z"),
                Instant.parse("2026-09-17T00:01:00Z"))).isFalse();
    }

    @Test
    void neverStartsWorkAfterTheDeadlineAndBoundsInspectionAndReplay() {
        Instant deadline = Instant.parse("2026-09-17T00:00:00Z");
        assertThat(DeliveryPolicyV1.canAttempt(0, deadline, deadline)).isFalse();
        assertThat(DeliveryPolicyV1.boundedPageSize(1000)).isEqualTo(100);
        assertThat(DeliveryPolicyV1.canReplay(2)).isTrue();
        assertThat(DeliveryPolicyV1.canReplay(3)).isFalse();
        assertThatThrownBy(() -> DeliveryPolicyV1.boundedPageSize(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void classifiesBusinessAndTransientOutcomesWithoutSensitiveDetails() {
        assertThat(DeliveryFailureClassifier.classify(400, false, false))
                .isEqualTo(DeliveryFailureClassifier.Classification.BUSINESS);
        assertThat(DeliveryFailureClassifier.classify(503, false, false))
                .isEqualTo(DeliveryFailureClassifier.Classification.TRANSIENT);
        assertThat(DeliveryFailureClassifier.classify(null, true, false))
                .isEqualTo(DeliveryFailureClassifier.Classification.TRANSIENT);
        assertThat(DeliveryFailureClassifier.classify(503, false, true))
                .isEqualTo(DeliveryFailureClassifier.Classification.EXPIRED);
    }
}
