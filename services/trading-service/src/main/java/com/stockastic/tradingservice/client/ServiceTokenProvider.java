package com.stockastic.tradingservice.client;

@FunctionalInterface
public interface ServiceTokenProvider {
    String currentToken();
}
