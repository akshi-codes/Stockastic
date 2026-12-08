package com.stockastic.portfolio.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;


/**
 * Represents a request to scaffold a portfolio.
 * Contains the reference information required for the scaffolding process.
 *
 * @param reference the reference information for the portfolio scaffolding process
 */
public record PortfolioScaffoldRequest(
        @NotBlank(message = "reference must not be blank")
        @Size(max = 100, message = "reference must not exceed 100 characters")
        String reference) {
}
