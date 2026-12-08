package com.stockastic.marketdata.delivery;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;

/** Safe metrics for the optionally enabled Market Data producer worker. */
@Component
@ConditionalOnProperty(name = "stockastic.delivery.producer-worker.enabled", havingValue = "true")
@org.springframework.boot.autoconfigure.condition.ConditionalOnBean(DeliveryTransport.class)
public final class DeliveryWorkerMetrics {
    private final Map<String, Counter> counters;
    private final Timer claimAge;

    public DeliveryWorkerMetrics(MeterRegistry registry) {
        counters = java.util.stream.Stream.of("pending", "claimed", "retrying", "failed", "exhausted",
                        "retryCount", "failureCounter")
                .collect(Collectors.toUnmodifiableMap(
                        name -> name,
                        name -> Counter.builder("stockastic.delivery." + name).register(registry)));
        claimAge = Timer.builder("stockastic.delivery.claim.age").register(registry);
    }

    public void record(String state) {
        Counter counter = counters.get(state);
        if (counter == null) {
            throw new IllegalArgumentException("Unknown delivery metric state");
        }
        counter.increment();
    }

    public void recordClaimAge(Duration age) {
        claimAge.record(age);
    }
}
