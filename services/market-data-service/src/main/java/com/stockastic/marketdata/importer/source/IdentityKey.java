package com.stockastic.marketdata.importer.source;

import com.stockastic.marketdata.constants.StockMasterConstants;
import com.stockastic.marketdata.importer.constants.StockImportConstants;
import com.stockastic.marketdata.importer.provider.StockProviderCode;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Represents a unique identity key for a stock based on provider, exchange, and symbol.
 */
public record IdentityKey(String provider, String exchange, String symbol) {
    public IdentityKey {
        provider = provider == null ? null : provider.trim().toLowerCase();
        exchange = exchange == null ? null : exchange.trim().toUpperCase();
        symbol = symbol == null ? null : symbol.trim().toUpperCase();
    }

    /** Resolves provider syntax at the importer boundary; repositories remain provider agnostic. */
    public String providerInstrumentCode() {
        if (!StockImportConstants.PROVIDER_YAHOO.equals(provider)
                || (!StockMasterConstants.EXCHANGE_NSE.equals(exchange)
                && !StockMasterConstants.EXCHANGE_BSE.equals(exchange))
                || symbol == null || symbol.isBlank()) return null;
        return StockProviderCode.yahoo(exchange, symbol);
    }
}
