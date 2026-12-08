package com.stockastic.marketdata.delivery;

public enum ProducerOutboxStatus {
    PENDING,
    CLAIMED,
    DELIVERED,
    FAILED
}
