package com.stockastic.tradingservice.integration.marketdata;

import com.stockastic.tradingservice.eligibility.StockEligibilityDecision;
import com.stockastic.tradingservice.integration.DependencyRequestMetadata;

import java.util.UUID;

@FunctionalInterface
public interface MarketStockEligibilityClient {
    StockEligibilityDecision getEligibility(UUID stockId, DependencyRequestMetadata metadata);
}
