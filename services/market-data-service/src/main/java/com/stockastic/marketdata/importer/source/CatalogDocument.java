package com.stockastic.marketdata.importer.source;

import java.util.List;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Represents a catalog document containing stock information.
 */
public record CatalogDocument(String catalogVersion, String sourceFingerprint,
                              List<CatalogRow> stocks) {
    public CatalogDocument {
        stocks = stocks == null ? List.of() : List.copyOf(stocks);
    }
}
