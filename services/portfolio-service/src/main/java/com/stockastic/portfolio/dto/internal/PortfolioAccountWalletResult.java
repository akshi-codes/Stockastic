package com.stockastic.portfolio.dto.internal;

import com.stockastic.portfolio.entity.PortfolioAccountEntity;
import com.stockastic.portfolio.entity.WalletEntity;

import java.util.Objects;
import java.util.UUID;

/**
 * Internal result returned by the account-wallet service operation.
 */
public record PortfolioAccountWalletResult(
        PortfolioAccountEntity account,
        WalletEntity wallet,
        ResultType result,
        UUID correlationId) {

    public PortfolioAccountWalletResult {
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(wallet, "wallet");
        Objects.requireNonNull(result, "result");
        Objects.requireNonNull(correlationId, "correlationId");
    }

    /**
     * Describes whether the account-wallet pair was created or retrieved.
     */
    public enum ResultType {
        CREATED,
        RETRIEVED
    }
}
