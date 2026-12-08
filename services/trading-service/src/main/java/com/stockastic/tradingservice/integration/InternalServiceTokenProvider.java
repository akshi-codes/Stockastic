package com.stockastic.tradingservice.integration;

/** Port for obtaining a short-lived Identity-issued token for internal calls. */
@FunctionalInterface
public interface InternalServiceTokenProvider {
    String tokenFor(String targetService);
}
