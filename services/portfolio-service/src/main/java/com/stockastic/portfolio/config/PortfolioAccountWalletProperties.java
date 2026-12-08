package com.stockastic.portfolio.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Server-owned PF-US-001 account and wallet initialization settings. */
@ConfigurationProperties(prefix = "stockastic.portfolio.account-wallet")
@Validated
public record PortfolioAccountWalletProperties(
        @NotBlank(message = "PF_US_001_CURRENCY must not be blank")
        @Pattern(regexp = "INR", message = "PF_US_001_CURRENCY must be INR")
        String currency,
        @NotBlank(message = "PF_US_001_ACCOUNT_STATUS must not be blank")
        @Pattern(regexp = "ACTIVE", message = "PF_US_001_ACCOUNT_STATUS must be ACTIVE")
        String accountStatus,
        @NotBlank(message = "PF_US_001_WALLET_STATUS must not be blank")
        @Pattern(regexp = "HEALTHY", message = "PF_US_001_WALLET_STATUS must be HEALTHY")
        String walletStatus,
        @NotBlank(message = "PF_US_001_ALLOWED_ROLE must not be blank")
        @Pattern(regexp = "INVESTOR", message = "PF_US_001_ALLOWED_ROLE must be INVESTOR")
        String allowedRole) {
}
