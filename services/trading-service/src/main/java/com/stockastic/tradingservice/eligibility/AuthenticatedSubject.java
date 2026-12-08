package com.stockastic.tradingservice.eligibility;

import java.util.Objects;
import java.util.UUID;

/** Immutable subject authority resolved from verified authentication context. */
public record AuthenticatedSubject(UUID userId, String role, String correlationId) {

    public AuthenticatedSubject {
        Objects.requireNonNull(userId, "userId");
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("role must not be blank");
        }
        if (correlationId == null || correlationId.isBlank()) {
            throw new IllegalArgumentException("correlationId must not be blank");
        }
    }
}
