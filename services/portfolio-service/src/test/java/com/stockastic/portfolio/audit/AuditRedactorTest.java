package com.stockastic.portfolio.audit;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuditRedactorTest {

    private final AuditRedactor redactor = new AuditRedactor();

    @Test
    void keepsOnlySharedSafeStateAndMetadataKeys() {
        AuditRedactor.RedactedPayload payload = redactor.redact(request(
                Map.of("status", "FUNDED", "amount", "1000"),
                Map.of("state", "AVAILABLE"),
                Map.of("operation", "fund", "attempt", 1, "payload", "private")));

        assertThat(payload.beforeData()).containsEntry("status", "FUNDED");
        assertThat(payload.beforeData()).doesNotContainKey("amount");
        assertThat(payload.afterData()).containsEntry("state", "AVAILABLE");
        assertThat(payload.metadata()).containsEntry("operation", "fund");
        assertThat(payload.metadata()).containsEntry("attempt", 1);
        assertThat(payload.metadata()).doesNotContainKey("payload");
        assertThat(payload.metadata()).containsEntry("redactionApplied", true);
    }

    @Test
    void omitsProtectedValuesInsteadOfMaskingOrPersistingThem() {
        AuditRedactor.RedactedPayload payload = redactor.redact(request(
                Map.of("status", "password=do-not-store"),
                Map.of("state", "OTP 123456"),
                Map.of("providerStatus", "access token leaked")));

        assertThat(payload.beforeData()).isNull();
        assertThat(payload.afterData()).isNull();
        assertThat(payload.metadata()).doesNotContainKey("providerStatus");
        assertThat(payload.metadata()).containsEntry("redactionApplied", true);
    }

    private AuditEventRequest request(Map<String, ?> before, Map<String, ?> after, Map<String, ?> metadata) {
        return new AuditEventRequest(ActorType.SERVICE, null, AuditAction.WALLET_FUNDED, "Wallet", null,
                AuditOutcome.SUCCESS, "NONE", java.util.UUID.randomUUID(), "trace", "request",
                before, after, metadata, null);
    }
}
