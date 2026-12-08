package com.stockastic.portfolio.support;

import com.stockastic.portfolio.dto.request.PortfolioAccountWalletRequest;
import com.stockastic.portfolio.entity.PortfolioAccountEntity;
import com.stockastic.portfolio.entity.WalletEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PortfolioAccountWalletFixture {

    public static final UUID USER_ID = UUID.fromString("018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e20");
    public static final UUID ACCOUNT_ID = UUID.fromString("018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e21");
    public static final UUID WALLET_ID = UUID.fromString("018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e22");
    public static final UUID IDEMPOTENCY_KEY = UUID.fromString("018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e24");
    public static final UUID CORRELATION_ID = UUID.fromString("018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e23");
    public static final Instant CREATED_AT = Instant.parse("2026-09-11T10:15:30Z");

    private PortfolioAccountWalletFixture() {
    }

    public static PortfolioAccountWalletRequest validRequest() {
        return new PortfolioAccountWalletRequest(USER_ID, "INVESTOR", "ACTIVE");
    }

    public static PortfolioAccountEntity account(UUID userId, UUID idempotencyKey) {
        return PortfolioAccountEntity.builder()
                .accountId(ACCOUNT_ID)
                .userId(userId)
                .idempotencyKey(idempotencyKey)
                .status("ACTIVE")
                .createdAtUtc(CREATED_AT)
                .updatedAtUtc(CREATED_AT)
                .build();
    }

    public static WalletEntity wallet(UUID accountId) {
        return WalletEntity.builder()
                .walletId(WALLET_ID)
                .accountId(accountId)
                .currency("INR")
                .availableBalance(BigDecimal.ZERO.setScale(2))
                .lockedBalance(BigDecimal.ZERO.setScale(2))
                .status("HEALTHY")
                .createdAtUtc(CREATED_AT)
                .updatedAtUtc(CREATED_AT)
                .build();
    }
}
