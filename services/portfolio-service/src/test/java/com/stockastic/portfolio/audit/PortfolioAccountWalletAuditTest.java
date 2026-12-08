package com.stockastic.portfolio.audit;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioAccountWalletAuditTest {

    @Test
    void redactsIdentityAndFinancialPayloadsFromAccountWalletAudit() {
        AuditRedactor.RedactedPayload payload = new AuditRedactor().redact(new AuditEventRequest(
                ActorType.SERVICE, null, AuditAction.ACCOUNT_WALLET_CREATED,
                "PortfolioAccount", null, AuditOutcome.SUCCESS, "NONE",
                java.util.UUID.randomUUID(), "trace", "request",
                Map.of("state", "CREATED", "userId", "synthetic-only"),
                Map.of("state", "ACTIVE", "availableBalance", "0.00"),
                Map.of("operation", "account-wallet", "token", "never-store"), null));

        assertThat(payload.afterData()).containsEntry("state", "ACTIVE");
        assertThat(payload.beforeData()).doesNotContainKey("userId");
        assertThat(payload.afterData()).doesNotContainKey("availableBalance");
        assertThat(payload.metadata()).doesNotContainKey("token");
    }
}
