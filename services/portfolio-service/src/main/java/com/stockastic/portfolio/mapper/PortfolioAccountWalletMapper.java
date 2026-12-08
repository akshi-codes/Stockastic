package com.stockastic.portfolio.mapper;

import com.stockastic.portfolio.dto.internal.PortfolioAccountWalletResult;
import com.stockastic.portfolio.dto.response.PortfolioAccountWalletResponse;
import org.springframework.stereotype.Component;


/**
 * Maps PortfolioAccountWalletResult to PortfolioAccountWalletResponse.
 */
@Component
public class PortfolioAccountWalletMapper {

    public PortfolioAccountWalletResponse toResponse(PortfolioAccountWalletResult result) {
        var account = result.account();
        var wallet = result.wallet();
        return new PortfolioAccountWalletResponse(
                account.getAccountId(),
                wallet.getWalletId(),
                wallet.getCurrency(),
                wallet.getAvailableBalance(),
                wallet.getLockedBalance(),
                account.getStatus(),
                wallet.getStatus(),
                result.result().name(),
                account.getCreatedAtUtc(),
                account.getUpdatedAtUtc(),
                result.correlationId());
    }
}
