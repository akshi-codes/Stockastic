package com.stockastic.marketdata.service;

import java.util.Map;
import java.util.Set;

public final class StockDiscoveryPolicy {
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;
    public static final Set<String> FILTERS = Set.of("NSE", "BSE");
    public static final Map<String, String> SORT_FIELDS = Map.of(
            "symbol", "symbol",
            "name", "name",
            "exchange", "exchange",
            "market", "market",
            "sector", "sector");

    private StockDiscoveryPolicy() { }
}
