package com.stockastic.marketdata.constants;

/**
 * Stable public error codes for selected-stock quote outcomes.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public final class QuoteErrorConstants {
    public static final String INVALID_SYMBOL = "INVALID_SYMBOL";
    public static final String STOCK_NOT_FOUND = "STOCK_NOT_FOUND";
    public static final String PROVIDER_UNAVAILABLE = "PROVIDER_UNAVAILABLE";
    public static final String MARKET_DATA_UNAVAILABLE = "MARKET_DATA_UNAVAILABLE";
    public static final String QUOTE_REFRESH_TIMEOUT = "QUOTE_REFRESH_TIMEOUT";
    public static final String MALFORMED_PROVIDER_RESPONSE = "MALFORMED_PROVIDER_RESPONSE";

    private QuoteErrorConstants() {
    }
}
