package com.stockastic.tradingservice.exception;

public class InvalidTradeOrderException extends RuntimeException {
    public InvalidTradeOrderException(String message) {
        super(message);
    }
}
