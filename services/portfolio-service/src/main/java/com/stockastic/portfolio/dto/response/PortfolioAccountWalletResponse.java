package com.stockastic.portfolio.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;


/**
 * Represents the response containing details of a portfolio account wallet, including account and wallet information, balances, status, and timestamps.

 * @param accountId the unique identifier of the portfolio account
 * @param walletId the unique identifier of the wallet associated with the portfolio account
 * @param currency the currency of the wallet balances
 * @param availableBalance the available balance in the wallet
 * @param lockedBalance the locked balance in the wallet
 * @param accountStatus the status of the portfolio account (e.g., ACTIVE)
 * @param walletStatus the status of the wallet (e.g., ACTIVE)
 * @param result the result of the operation (e.g., SUCCESS)
 * @param createdAtUtc the timestamp when the portfolio account wallet was created
 * @param updatedAtUtc the timestamp when the portfolio account wallet was last updated
 * @param correlationId the correlation identifier for tracking requests and responses
 */
public record PortfolioAccountWalletResponse(
        UUID accountId,
        UUID walletId,
        String currency,
        BigDecimal availableBalance,
        BigDecimal lockedBalance,
        String accountStatus,
        String walletStatus,
        String result,
        Instant createdAtUtc,
        Instant updatedAtUtc,
        UUID correlationId) {
}
