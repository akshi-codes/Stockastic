package com.stockastic.marketdata.exception;

public class PersistenceNotConfiguredException extends RuntimeException {
    public PersistenceNotConfiguredException() {
        super("Market-data persistence is not configured for this profile");
    }
}
