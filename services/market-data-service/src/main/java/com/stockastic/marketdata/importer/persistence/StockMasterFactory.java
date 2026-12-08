package com.stockastic.marketdata.importer.persistence;

import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.importer.source.CatalogRow;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.UUID;


/**
 * @author Aparna Baliga Mangalpady
 * @since 1.0
 * Creates StockMaster instances from CatalogRow data.
 * This factory encapsulates the creation logic for StockMaster entities, ensuring that all necessary fields are populated correctly.
 */
@Component
public class StockMasterFactory {
    public StockMaster createStockMasterEntity(CatalogRow catalogEntry) {
        OffsetDateTime creationTimestamp = OffsetDateTime.now();
        return new StockMaster(UUID.randomUUID(), catalogEntry.providerInstrumentCode(), catalogEntry.symbol(), catalogEntry.name(), catalogEntry.exchange(),
                catalogEntry.market(), catalogEntry.sector(), catalogEntry.currency(), catalogEntry.instrumentType(), catalogEntry.status(),
                creationTimestamp, creationTimestamp);
    }
}
