package com.stockastic.marketdata.audit;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuditRedactorTest {
    private final AuditRedactor redactor = new AuditRedactor();

    @Test
    void keepsOnlyAllowlistedStateAndMetadata() {
        var state = redactor.redactState(Map.of("status", "ACTIVE", "symbol", "AAPL", "password", "secret"));
        var metadata = redactor.redactMetadata(Map.of("source", "provider", "retryCount", 2, "apiKey", "secret"));

        assertThat(state).containsEntry("status", "ACTIVE").doesNotContainKeys("symbol", "password");
        assertThat(metadata).containsEntry("source", "provider").containsEntry("retryCount", 2)
                .containsEntry("redactionApplied", true).doesNotContainKey("apiKey");
    }

    @Test
    void neverPersistsProhibitedValuesEvenWhenPresentedAsMetadata() {
        var result = redactor.redactMetadata(Map.of("token", "access-token", "response", "password=secret", "stackTrace", "details"));
        assertThat(result).doesNotContainKeys("token", "response", "stackTrace").containsEntry("redactionApplied", true);
        assertThat(result.toString()).doesNotContain("access-token", "password=secret");
    }
}
