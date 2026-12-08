package com.stockastic.marketdata.importer.source;
/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Represents a single row in the catalog containing stock information.
 */
public record CatalogRow(String provider, String providerInstrumentCode, String symbol,
                         String name, String exchange, String market, String sector,
                         String currency, String instrumentType, String status) {
}
