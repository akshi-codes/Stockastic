package com.stockastic.marketdata.service;

import com.stockastic.marketdata.dto.response.MarketValuationResponseV1;

import java.util.List;
import java.util.UUID;

public interface MarketValuationService {
    MarketValuationResponseV1 value(List<UUID> stockIds);
}
