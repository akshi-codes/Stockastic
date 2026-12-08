package com.stockastic.marketdata.importer.provider;

import com.stockastic.marketdata.constants.StockMasterConstants;
import com.stockastic.marketdata.importer.constants.StockImportConstants;

/**
 * Provides utility methods for constructing provider-specific stock codes.
 * Specifically, it builds the provider instrument code for the approved Yahoo
 * catalog format.
 * 
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public final class StockProviderCode {

    private StockProviderCode() {
    }

    /**
     * Returns the normalized Yahoo instrument code, or {@code null} when the
     * exchange or symbol is not supported by the approved catalog format.
     */
    public static String yahoo(String exchange, String symbol) {
        if (exchange == null || symbol == null || symbol.isBlank()) {
            return null;
        }

        String suffix;
        if (StockMasterConstants.EXCHANGE_NSE.equals(exchange)) {
            suffix = StockImportConstants.YAHOO_NSE_SUFFIX;
        } else if (StockMasterConstants.EXCHANGE_BSE.equals(exchange)) {
            suffix = StockImportConstants.YAHOO_BSE_SUFFIX;
        } else {
            return null;
        }

        return StockImportConstants.PROVIDER_NAMESPACE_YAHOO
                + ":" + exchange
                + ":" + symbol
                + suffix;
    }
}
