package com.stockastic.marketdata.importer.persistence;

import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.repository.StockRepository;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 *          Executes only the insert in its own transaction so a uniqueness
 *          failure rolls back before recovery lookup.
 */
@Service
@Profile("database")
public class StockImportInsertExecutor {
    private final StockRepository stockRepository;

    public StockImportInsertExecutor(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    /**
     * Inserts the given StockMaster entity into the repository within a new
     * transaction.
     * 
     * @param stockMasterEntity the StockMaster entity to insert
     * @return the inserted StockMaster entity
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public StockMaster insert(StockMaster stockMasterEntity) {
        return stockRepository.saveAndFlush(stockMasterEntity);
    }
}
