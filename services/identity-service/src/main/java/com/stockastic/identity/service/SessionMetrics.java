package com.stockastic.identity.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SessionMetrics {
    private static final Set<String> REFRESH_OUTCOMES = Set.of("success", "rejected", "replay", "failure");
    private static final Set<String> REFRESH_REASONS = Set.of("none", "missing", "invalid", "expired", "revoked", "reused", "ineligible", "origin_denied", "rate_limited", "signing", "persistence", "audit", "dependency");
    private static final Set<String> CURRENT_USER_OUTCOMES = Set.of("success", "unauthorized", "forbidden", "failure");
    private static final Set<String> CURRENT_USER_REASONS = Set.of("none", "invalid_token", "missing_account", "account_denied", "unsupported_identity", "dependency");
    private final MeterRegistry meterRegistry;

    public void refresh(String outcome, String reason) {
        requireBounded(outcome, REFRESH_OUTCOMES, "refresh outcome");
        requireBounded(reason, REFRESH_REASONS, "refresh reason");
        Counter.builder("identity.session.refresh")
                .tag("outcome", outcome)
                .tag("reason", reason)
                .register(meterRegistry)
                .increment();
    }

    public void currentUser(String outcome, String reason) {
        requireBounded(outcome, CURRENT_USER_OUTCOMES, "current-user outcome");
        requireBounded(reason, CURRENT_USER_REASONS, "current-user reason");
        Counter.builder("identity.current_user.read")
                .tag("outcome", outcome)
                .tag("reason", reason)
                .register(meterRegistry)
                .increment();
    }

    private void requireBounded(String value, Set<String> allowed, String label) {
        if (!allowed.contains(value)) throw new IllegalArgumentException("Unsupported " + label);
    }
}
