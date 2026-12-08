package com.stockastic.portfolio.exception;

import java.util.UUID;

public class PortfolioScaffoldNotFoundException extends RuntimeException {

    public PortfolioScaffoldNotFoundException(UUID id) {
        super("Portfolio scaffold record was not found: " + id);
    }
}
