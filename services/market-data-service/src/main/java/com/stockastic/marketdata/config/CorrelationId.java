package com.stockastic.marketdata.config;

public final class CorrelationId {
    public static final String HEADER_NAME = "X-Correlation-Id";
    public static final String REQUEST_ATTRIBUTE = "stockastic.correlationId";

    private CorrelationId() {
    }
}
