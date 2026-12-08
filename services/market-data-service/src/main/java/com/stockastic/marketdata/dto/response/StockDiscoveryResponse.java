package com.stockastic.marketdata.dto.response;

import java.util.List;
import java.util.UUID;

public record StockDiscoveryResponse(List<Item> items, PageMetadata page) {
    public record Item(UUID stockId, String symbol, String listingCode, String name, String exchange, String market, String sector,
                       String currency, String instrumentType, String status) { }

    public record PageMetadata(int number, int pageSize, long totalItems, int totalPages,
                               boolean hasNext, boolean hasPrevious) { }
}
