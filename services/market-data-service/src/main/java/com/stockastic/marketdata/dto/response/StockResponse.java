package com.stockastic.marketdata.dto.response;

import java.util.UUID;

public record StockResponse(UUID id, String symbol, String name, String exchange, String market, String sector, String currency, String instrumentType, String status) {
}
