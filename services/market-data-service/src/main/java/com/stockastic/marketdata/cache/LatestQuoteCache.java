package com.stockastic.marketdata.cache;

import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;

import java.util.Optional;
import java.util.UUID;

/**
 * Interface for caching the latest normalized quote snapshots.
 * This cache helps improve performance by reducing the need to repeatedly fetch the latest quote data from the primary data source.
 * It includes methods to find, store, and evict the latest quote snapshots for a given stock ID.
 * 
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public interface LatestQuoteCache {
    Optional<NormalizedQuoteSnapshot> findByStockId(UUID stockId);

    void store(NormalizedQuoteSnapshot snapshot);

    void evict(UUID stockId);
}
