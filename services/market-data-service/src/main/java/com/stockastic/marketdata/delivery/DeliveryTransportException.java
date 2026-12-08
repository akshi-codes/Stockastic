package com.stockastic.marketdata.delivery;

public final class DeliveryTransportException extends RuntimeException {
    private final Integer statusCode;
    private final boolean timeout;

    public DeliveryTransportException(Integer statusCode, boolean timeout, String safeMessage) {
        super(safeMessage);
        this.statusCode = statusCode;
        this.timeout = timeout;
    }

    public Integer statusCode() {
        return statusCode;
    }

    public boolean timeout() {
        return timeout;
    }
}
