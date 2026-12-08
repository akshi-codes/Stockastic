package com.stockastic.marketdata.audit;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditTransactionTest {
    @Test
    void rejectsIncompleteEnvelopeBeforePersistence() {
        assertThatThrownBy(() -> new AuditEvent(null, "market-data-service", 1, AuditActorType.SYSTEM, null,
                "stock.created", "Stock", UUID.randomUUID(), AuditOutcome.SUCCESS, "NONE", UUID.randomUUID(),
                "trace", "request", null, null, java.util.Map.of(), java.time.Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
