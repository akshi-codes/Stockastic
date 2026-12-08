package com.stockastic.marketdata.delivery;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MarketDataDeliveryOperationsTest {
    @Test
    void exposesSafeWorkerCountersAndCorrelationOnlyDiagnostics() {
        DeliveryWorkerOperations operations = new DeliveryWorkerOperations();
        operations.increment("pending");
        operations.increment("claimed");
        operations.increment("retrying");
        operations.increment("failed");
        operations.increment("exhausted");

        assertThat(operations.snapshot()).containsEntry("pending", 1L)
                .containsEntry("claimed", 1L)
                .containsEntry("retrying", 1L)
                .containsEntry("failed", 1L)
                .containsEntry("exhausted", 1L);
        assertThat(operations.safeDiagnostic("corr-1", DeliveryFailureClassifier.Classification.TRANSIENT))
                .isEqualTo("correlationId=corr-1,classification=TRANSIENT");
        assertThat(operations.safeDiagnostic("corr-1 token=secret", DeliveryFailureClassifier.Classification.BUSINESS))
                .doesNotContain("token", "secret");
    }
}
