package com.stockastic.portfolio.concurrency;

import com.stockastic.portfolio.entity.PortfolioAccountEntity;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioAccountWalletConcurrencyTest {

    @Test
    void approvedSchemaUsesDatabaseUniquenessAsConcurrentRequestGuard() throws Exception {
        String sql = new String(getClass().getResourceAsStream(
                "/db/migration/V3__create_portfolio_account_wallet.sql").readAllBytes());

        assertThat(sql).contains("ux_portfolio_account_user_id", "ux_wallet_account_id");
        assertThat(PortfolioAccountEntity.class.getDeclaredField("userId").getType())
                .isEqualTo(UUID.class);
    }
}
