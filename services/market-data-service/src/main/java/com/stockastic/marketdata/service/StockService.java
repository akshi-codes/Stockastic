package com.stockastic.marketdata.service;

import com.stockastic.marketdata.dto.response.StockResponse;
import com.stockastic.marketdata.dto.request.StockDiscoveryRequest;
import com.stockastic.marketdata.dto.response.StockDiscoveryResponse;

import java.util.UUID;

public interface StockService {
    StockResponse getById(UUID id);
    StockDiscoveryResponse discover(StockDiscoveryRequest request);
}
