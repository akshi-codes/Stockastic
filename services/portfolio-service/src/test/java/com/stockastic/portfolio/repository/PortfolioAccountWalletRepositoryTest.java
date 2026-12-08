package com.stockastic.portfolio.repository;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioAccountWalletRepositoryTest {

    @Test
    void migrationDefinesBoundedUniqueOwnershipAndNonNegativeBalances() throws Exception {
        String sql = new String(new ClassPathResource(
                "db/migration/V3__create_portfolio_account_wallet.sql")
                .getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(sql).contains("UNIQUE (user_id)", "UNIQUE (account_id)",
                "available_balance >= 0", "locked_balance >= 0",
                "FOREIGN KEY (account_id) REFERENCES portfolio.portfolio_account");
    }
}
