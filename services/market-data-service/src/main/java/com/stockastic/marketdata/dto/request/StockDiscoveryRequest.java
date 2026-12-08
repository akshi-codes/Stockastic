package com.stockastic.marketdata.dto.request;

public record StockDiscoveryRequest(
        String q,
        String exchange,
        String market,
        String sector,
        String sort,
        Integer page,
        Integer pageSize) {

    public StockDiscoveryRequest normalized(int defaultPageSize) {
        return new StockDiscoveryRequest(normalize(q), normalize(exchange), normalize(market), normalize(sector),
                normalize(sort), page == null ? 1 : page, pageSize == null ? defaultPageSize : pageSize);
    }

    private static String normalize(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
