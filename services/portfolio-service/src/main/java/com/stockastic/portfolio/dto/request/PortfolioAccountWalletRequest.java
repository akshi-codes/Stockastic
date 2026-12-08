package com.stockastic.portfolio.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.UUID;

/**
 * Represents a request to create or manage a portfolio account wallet.
 * Contains details such as the user ID, role, and account status.
 * This request is used to initiate actions related to a portfolio account wallet, ensuring that the necessary information is provided for processing.
 *
 * @param userId the unique identifier of the user associated with the portfolio account wallet
 * @param role the role of the user (e.g., INVESTOR)
 * @param accountStatus the status of the portfolio account (e.g., ACTIVE)
 */
@JsonIgnoreProperties(ignoreUnknown = false)
public record PortfolioAccountWalletRequest(
        @NotNull(message = "userId is required") UUID userId,
        @NotBlank(message = "role is required")
        @Pattern(regexp = "INVESTOR", message = "role must be INVESTOR") String role,
        @NotBlank(message = "accountStatus is required")
        @Pattern(regexp = "ACTIVE", message = "accountStatus must be ACTIVE") String accountStatus) {
}
