package com.stockastic.marketdata.exception;

import java.util.UUID;

public class StockNotFoundException extends RuntimeException {
    public StockNotFoundException(UUID id) {
        super("Stock was not found: " + id);
    }
}
