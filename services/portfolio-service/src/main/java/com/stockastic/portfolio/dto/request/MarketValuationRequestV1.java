package com.stockastic.portfolio.dto.request;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

/**
 * Represents a request to retrieve market valuation for a list of stocks.
 * Contains the stock IDs for which the market valuation is requested.
 *
 * @param stockIds the list of unique identifiers of the stocks
 */
@JsonIgnoreProperties(ignoreUnknown = false)
public record MarketValuationRequestV1(@NotEmpty List<UUID> stockIds) {
}
