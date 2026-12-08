package com.stockastic.marketdata.delivery;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class DeliveryWorkerMetricsTest {
    @Test
    void recordsOnlyTheApprovedWorkerStatesAndClaimAge() {
        var registry = new SimpleMeterRegistry();
        var metrics = new DeliveryWorkerMetrics(registry);
        metrics.record("pending");
        metrics.record("claimed");
        metrics.record("retrying");
        metrics.record("failed");
        metrics.record("exhausted");
        metrics.record("retryCount");
        metrics.record("failureCounter");
        metrics.recordClaimAge(Duration.ofSeconds(2));

        assertThat(registry.counter("stockastic.delivery.pending").count()).isEqualTo(1);
        assertThat(registry.counter("stockastic.delivery.exhausted").count()).isEqualTo(1);
        assertThat(registry.timer("stockastic.delivery.claim.age").count()).isEqualTo(1);
    }
}
