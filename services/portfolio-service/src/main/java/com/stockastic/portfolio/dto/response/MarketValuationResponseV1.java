package com.stockastic.portfolio.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;


/**
 * Represents the response containing market valuation details for multiple stocks.
 *
 * @param valuations the list of stock valuations
 */
public record MarketValuationResponseV1(List<Valuation> valuations) {

    /**
     * Represents the valuation details of a stock, including its price, currency, timestamp, freshness, and reason.
     * This record is used to encapsulate the market valuation information for a specific stock.
     *
     * @param stockId the unique identifier of the stock
     * @param currency the currency of the stock price
     * @param price the market valuation price of the stock
     * @param valuationTimestampUtc the timestamp when the valuation was recorded
     * @param freshness the freshness status of the valuation (e.g., LIVE, DELAYED, STALE, UNAVAILABLE)
     * @param reason the reason or context for the valuation

     */
    public record Valuation(UUID stockId, String currency,
                            @JsonInclude(JsonInclude.Include.ALWAYS) BigDecimal price,
                            OffsetDateTime valuationTimestampUtc,
                            Freshness freshness, String reason) {
    }



    /**
     * Represents the freshness status of a stock's market valuation.
     * Possible values indicate whether the valuation is live, delayed, stale, or unavailable.
     */
    public enum Freshness { LIVE, DELAYED, STALE, UNAVAILABLE }
}
