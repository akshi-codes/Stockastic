package com.stockastic.marketdata.importer.service;

import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.result.ImportSummary;

/**
 * Application service boundary for stock-master catalog imports.
 */
public interface StockImportService {
    ImportSummary importConfiguredCatalog();

    ImportSummary importCatalogSource(String source);

    ImportSummary importCatalogDocument(String source, CatalogDocument document);
}
