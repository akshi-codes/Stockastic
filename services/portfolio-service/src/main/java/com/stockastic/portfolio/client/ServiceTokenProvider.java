package com.stockastic.portfolio.client;

/** Supplies a short-lived token obtained through the approved Identity flow. */
@FunctionalInterface
public interface ServiceTokenProvider {
    String currentToken();
}
