package com.stockastic.portfolio.migration;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioAccountWalletMigrationTest {

    @Test
    void migrationIsPortfolioOwnedAndUsesApprovedPrecisionAndStatuses() throws Exception {
        String sql = new String(new ClassPathResource(
                "db/migration/V3__create_portfolio_account_wallet.sql")
                .getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(sql).contains("CREATE TABLE portfolio.portfolio_account",
                "CREATE TABLE portfolio.wallet", "NUMERIC(19,2)",
                "status = 'ACTIVE'", "status = 'HEALTHY'", "currency = 'INR'");
        assertThat(sql).doesNotContain("identity.", "trading.", "market_data.");
    }
}
