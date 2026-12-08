package com.stockastic.marketdata.constants;

import java.util.Map;
import java.util.Set;

public final class StockDiscoveryConstants {
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;
    public static final Map<String, String> SORT_FIELDS = Map.of("symbol", "symbol", "name", "name", "exchange", "exchange", "market", "market", "sector", "sector");
    public static final Set<String> EXCHANGES = Set.of("NSE", "BSE");
    public static final Set<String> MARKETS = Set.of("INDIA");
    public static final Set<String> SECTORS = Set.of("Automobile and Auto Components", "Capital Goods", "Chemicals", "Commodities", "Construction", "Construction Materials", "Consumer Discretionary", "Consumer Durables", "Consumer Services", "Energy", "Fast Moving Consumer Goods", "Financial Services", "Healthcare", "Industrials", "Information Technology", "Metals & Mining", "Oil Gas & Consumable Fuels", "Power", "Realty", "Services", "Telecommunication", "Utilities");
    private StockDiscoveryConstants() { }
}
