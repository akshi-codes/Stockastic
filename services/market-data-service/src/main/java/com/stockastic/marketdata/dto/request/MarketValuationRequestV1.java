package com.stockastic.marketdata.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

/** Versioned, read-only request owned by Market Data for Portfolio valuation reads. */
@JsonIgnoreProperties(ignoreUnknown = false)
public record MarketValuationRequestV1(
        @NotEmpty(message = "stockIds must contain at least one stock identifier")
        List<@Valid UUID> stockIds) {
}
