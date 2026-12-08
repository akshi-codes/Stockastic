package com.stockastic.marketdata.constants;

/**
 * Field and path names used exclusively when decoding Yahoo Chart responses.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public final class YahooChartConstants {
    public static final String CHART_PATH = "/v8/finance/chart/";
    public static final String CHART = "chart";
    public static final String RESULT = "result";
    public static final String META = "meta";
    public static final String TIMESTAMP = "timestamp";
    public static final String INDICATORS = "indicators";
    public static final String QUOTE = "quote";
    public static final String CLOSE = "close";
    public static final String OPEN = "open";
    public static final String REGULAR_MARKET_PRICE = "regularMarketPrice";
    public static final String REGULAR_MARKET_OPEN = "regularMarketOpen";
    public static final String PREVIOUS_CLOSE = "previousClose";
    public static final String CHART_PREVIOUS_CLOSE = "chartPreviousClose";

    private YahooChartConstants() {
    }
}
