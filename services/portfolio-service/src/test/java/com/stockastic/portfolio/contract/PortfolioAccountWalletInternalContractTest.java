package com.stockastic.portfolio.contract;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.portfolio.dto.response.PortfolioAccountWalletResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioAccountWalletInternalContractTest {

    @Test
    void responseContainsOnlyApprovedSafeFields() throws Exception {
        PortfolioAccountWalletResponse response = new PortfolioAccountWalletResponse(
                UUID.randomUUID(), UUID.randomUUID(), "INR", BigDecimal.ZERO.setScale(2),
                BigDecimal.ZERO.setScale(2), "ACTIVE", "HEALTHY", "CREATED",
                Instant.parse("2026-09-11T10:15:30Z"), Instant.parse("2026-09-11T10:15:30Z"),
                UUID.randomUUID());
        String json = new ObjectMapper().findAndRegisterModules().writeValueAsString(response);

        assertThat(json).contains("accountId", "walletId", "currency", "availableBalance",
                "lockedBalance", "correlationId");
        assertThat(json).doesNotContain("password", "token", "secret", "accountNumber");
    }
}
