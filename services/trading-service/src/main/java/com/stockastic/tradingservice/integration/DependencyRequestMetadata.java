package com.stockastic.tradingservice.integration;

import java.util.Objects;

/** Safe metadata propagated to every internal eligibility request. */
public record DependencyRequestMetadata(String correlationId) {
    public DependencyRequestMetadata {
        if (correlationId == null || correlationId.isBlank()) {
            throw new IllegalArgumentException("correlationId must not be blank");
        }
        Objects.requireNonNull(correlationId, "correlationId");
    }
}
