package com.stockastic.marketdata.audit;

public final class MarketDataAuditAction {
    public static final String STOCK_CREATED = "stock.created";
    public static final String STOCK_UPDATED = "stock.updated";
    public static final String STOCK_ACTIVATED = "stock.activated";
    public static final String STOCK_DEACTIVATED = "stock.deactivated";
    public static final String STOCK_IMPORTED = "stock.imported";
    public static final String PROVIDER_AVAILABILITY_CHANGED = "provider.availability-changed";
    public static final String DATA_FRESHNESS_CHANGED = "data.freshness-changed";
    public static final String DELIVERY_REPLAYED = "delivery.replayed";
    public static final String DELIVERY_ATTEMPTED = "delivery.attempted";

    private MarketDataAuditAction() { }
}
