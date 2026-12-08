package com.stockastic.marketdata.delivery;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

/**
 * Owner-local operational state for the approved producer worker. It deliberately
 * has no HTTP endpoint and no consumer-specific behavior.
 */
public final class DeliveryWorkerOperations {
    private final Map<String, LongAdder> counters = new ConcurrentHashMap<>();

    public void increment(String metric) {
        counters.computeIfAbsent(metric, ignored -> new LongAdder()).increment();
    }

    public long count(String metric) {
        LongAdder counter = counters.get(metric);
        return counter == null ? 0 : counter.sum();
    }

    public Map<String, Long> snapshot() {
        return counters.entrySet().stream().collect(java.util.stream.Collectors.toUnmodifiableMap(
                Map.Entry::getKey, entry -> entry.getValue().sum()));
    }

    public String safeDiagnostic(String correlationId, DeliveryFailureClassifier.Classification classification) {
        return "correlationId=" + safe(correlationId) + ",classification=" + classification.name();
    }

    public String safeSummary(String value) {
        if (value == null || value.isBlank()) {
            return "unspecified";
        }
        return safe(value).substring(0, Math.min(500, safe(value).length()));
    }

    private String safe(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String redacted = value.replaceAll(
                "(?i)(token|secret|authorization|password|bearer)[^,\\s]*", "[REDACTED]");
        return redacted.replaceAll("[^A-Za-z0-9._:-]", "_");
    }
}
