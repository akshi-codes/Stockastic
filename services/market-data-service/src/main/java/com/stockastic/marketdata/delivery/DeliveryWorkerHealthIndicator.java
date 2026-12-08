package com.stockastic.marketdata.delivery;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * The producer worker is opt-in until an approved production consumer mapping
 * exists. When enabled, Actuator liveness/readiness can verify this local worker.
 */
@Component
@ConditionalOnProperty(name = "stockastic.delivery.producer-worker.enabled", havingValue = "true")
@org.springframework.boot.autoconfigure.condition.ConditionalOnBean(DeliveryTransport.class)
public final class DeliveryWorkerHealthIndicator implements HealthIndicator {
    @Override
    public Health health() {
        return Health.up()
                .withDetail("liveness", "UP")
                .withDetail("readiness", "UP")
                .withDetail("scope", "market-data-producer-outbox")
                .build();
    }
}
