package com.stockastic.marketdata.importer;

import com.stockastic.marketdata.importer.service.StockImportService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Import job for stock master data.
 * This job is responsible for importing stock master data from the configured source.
 * This class implements the ApplicationRunner interface to execute the import job at application startup.
 * This class is intended for internal use and is opt-in via configuration.
 * 
 * Configuration property: stockastic.importer.enabled (default: false)
 * Usage: Enable the import job by setting the configuration property to true.
 * Note: This job will run automatically at application startup if enabled.
 * Internal use only; not exposed via HTTP.
 * 
 * @see StockImportService
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
@Component
@ConditionalOnProperty(prefix = "stockastic.importer", name = "enabled", havingValue = "true")
public class StockMasterImportJob implements ApplicationRunner {
    private final StockImportService importer;

    public StockMasterImportJob(StockImportService importer) {
        this.importer = importer;
    }

    @Override
    public void run(ApplicationArguments args) {
        importer.importConfiguredCatalog();
    }
}
