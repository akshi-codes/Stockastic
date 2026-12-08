package com.stockastic.marketdata.importer.pipeline;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.importer.constants.StockImportMessages;
import com.stockastic.marketdata.importer.exception.DependencyFailureClassification;
import com.stockastic.marketdata.importer.exception.ImportDependencyException;
import com.stockastic.marketdata.importer.persistence.StockImportInsertExecutor;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.source.IdentityKey;
import com.stockastic.marketdata.importer.result.RowOutcome;
import com.stockastic.marketdata.importer.result.RowProcessingResult;
import com.stockastic.marketdata.importer.result.SafeReasonCode;
import com.stockastic.marketdata.repository.StockRepository;

import java.util.Optional;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Row transaction boundary. Each invocation is independently commit/rollback safe;
 * orchestration and validation remain outside this boundary.
 */
@Component
@Profile("database")
public class StockImportRowProcessor {
    private final StockRepository stockRepository;
    private final StockImportInsertExecutor insertExecutor;

    @Autowired
    public StockImportRowProcessor(StockRepository stockRepository, StockImportInsertExecutor insertExecutor) {
        this.stockRepository = stockRepository;
        this.insertExecutor = insertExecutor;
    }

    /** Compatibility constructor for focused non-Spring tests. */
    public StockImportRowProcessor(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
        this.insertExecutor = new StockImportInsertExecutor(stockRepository);
    }

    /**
     * Processes a catalog row and determines the appropriate outcome based on existing records and insertion results.
     * @param row the catalog row to be processed
     * @param candidate the candidate StockMaster entity to be inserted if no conflicts are found
     * @return the outcome of processing the row
     */
    public RowOutcome processCatalogEntry(CatalogRow catalogEntry, StockMaster stockMasterEntity) {
        return processCatalogEntryWithDetails(catalogEntry, stockMasterEntity).outcome();
    }

    /**
     * Processes a catalog row in detail, determining the appropriate outcome based on existing records and insertion results.
     * @param row the catalog row to be processed
     * @param candidate the candidate StockMaster entity to be inserted if no conflicts are found
     * @return the result of processing the row, including the outcome and any relevant messages
     */
    public RowProcessingResult processCatalogEntryWithDetails(CatalogRow catalogEntry, StockMaster stockMasterEntity) {
        IdentityKey stockIdentity = new IdentityKey(catalogEntry.provider(), catalogEntry.exchange(), catalogEntry.symbol());
        var existingStockMaster = findByIdentity(stockIdentity);
        // Check if an existing record with the same identity already exists in the repository
        if (existingStockMaster.isPresent()) {
            return hasSameStockMasterValues(existingStockMaster.get(), catalogEntry)
                    ? RowProcessingResult.of(RowOutcome.UNCHANGED)
                    : new RowProcessingResult(RowOutcome.EXISTING_RECORD_PRESERVED,
                    StockImportMessages.EXISTING_VALUES_PRESERVED);
        }
        // Check if a record with the same provider instrument code already exists in the repository
        if (stockRepository.findByProviderInstrumentCode(catalogEntry.providerInstrumentCode()).isPresent()) {
            return RowProcessingResult.rejected(RowOutcome.REJECTED_DUPLICATE,
                    SafeReasonCode.IDENTITY_CONFLICT,
                    StockImportMessages.PROVIDER_CODE_BELONGS_TO_ANOTHER_IDENTITY);
        }
        try {
            insertExecutor.insert(stockMasterEntity);
        } catch (DataIntegrityViolationException ex) {
            return classifyInsertFailure(stockIdentity, catalogEntry);
        } catch (RuntimeException ex) {
            if (containsDataIntegrityViolation(ex)) return classifyInsertFailure(stockIdentity, catalogEntry);
            throw new ImportDependencyException(DependencyFailureClassification.DATABASE,
                    SafeReasonCode.PERSISTENCE_FAILURE, true, StockImportMessages.STOCK_ROW_PERSISTENCE_FAILED);
        }
        return RowProcessingResult.of(RowOutcome.INSERTED);
    }

    /**
     * Classifies the result after an insert failure, determining whether the failure was due to an existing record or a provider code conflict.
     * @param identity the identity key of the stock row
     * @param row the catalog row that was being processed
     * @return the result of processing the row after the insert failure
     */
    private RowProcessingResult classifyInsertFailure(IdentityKey stockIdentity, CatalogRow catalogEntry) {
        // Checks for existing records that might have caused the insert failure.
        var identityWinnerStockMaster = findByIdentity(stockIdentity);
        // If an existing record with the same identity is found, it is considered the winner.
        if (identityWinnerStockMaster.isPresent()) {
            return hasSameStockMasterValues(identityWinnerStockMaster.get(), catalogEntry)
                    ? RowProcessingResult.of(RowOutcome.UNCHANGED)
                    : new RowProcessingResult(RowOutcome.EXISTING_RECORD_PRESERVED,
                    StockImportMessages.CONCURRENT_WINNER_PRESERVED);
        }
        var providerCodeWinnerStockMaster = stockRepository
                .findByProviderInstrumentCode(catalogEntry.providerInstrumentCode());
        // If we reach here, it means the insert failed but no existing record matches the identity.
        if (providerCodeWinnerStockMaster.isPresent()) {
            // The insert failed due to a provider code conflict. Check if the existing record has the same identity.
            if (hasSameStockIdentity(providerCodeWinnerStockMaster.get(), catalogEntry)) {
                return hasSameStockMasterValues(providerCodeWinnerStockMaster.get(), catalogEntry)
                        ? RowProcessingResult.of(RowOutcome.UNCHANGED)
                        : new RowProcessingResult(RowOutcome.EXISTING_RECORD_PRESERVED,
                        StockImportMessages.CONCURRENT_WINNER_PRESERVED);
            }
            // If it is a different identity, it is a provider code conflict with another identity.
            return RowProcessingResult.rejected(RowOutcome.REJECTED_DUPLICATE,
                    SafeReasonCode.IDENTITY_CONFLICT,
                    StockImportMessages.PROVIDER_CODE_BELONGS_TO_ANOTHER_IDENTITY);
        }
        throw new ImportDependencyException(DependencyFailureClassification.DATABASE,
                SafeReasonCode.PERSISTENCE_FAILURE, true, StockImportMessages.STOCK_ROW_PERSISTENCE_FAILED);
    }

    private Optional<StockMaster> findByIdentity(IdentityKey stockIdentity) {
        String providerInstrumentCode = stockIdentity.providerInstrumentCode();
        if (providerInstrumentCode == null) {
            return Optional.empty();
        }
        return stockRepository.findByProviderInstrumentCodeAndExchangeAndSymbol(
                providerInstrumentCode, stockIdentity.exchange(), stockIdentity.symbol());
    }

    /**
     * Checks if the given failure is caused by a data integrity violation.
     * @param failure the throwable to check
     * @return true if the failure is a data integrity violation, false otherwise
     */
    private static boolean containsDataIntegrityViolation(Throwable failure) {
        for (Throwable current = failure; current != null; current = current.getCause()) {
            if (current instanceof DataIntegrityViolationException) return true;
        }
        return false;
    }

    /**
     * Checks if the existing stock master record has the same values as the catalog row.
     * @param existing the existing stock master record
     * @param row the catalog row to compare against
     * @return true if all relevant fields match, false otherwise
     */
    private static boolean hasSameStockMasterValues(StockMaster existingStockMaster, CatalogRow catalogEntry) {
        return java.util.Objects.equals(existingStockMaster.getProviderInstrumentCode(), catalogEntry.providerInstrumentCode())
                && java.util.Objects.equals(existingStockMaster.getSymbol(), catalogEntry.symbol())
                && java.util.Objects.equals(existingStockMaster.getName(), catalogEntry.name())
                && java.util.Objects.equals(existingStockMaster.getExchange(), catalogEntry.exchange())
                && java.util.Objects.equals(existingStockMaster.getMarket(), catalogEntry.market())
                && java.util.Objects.equals(existingStockMaster.getSector(), catalogEntry.sector())
                && java.util.Objects.equals(existingStockMaster.getCurrency(), catalogEntry.currency())
                && java.util.Objects.equals(existingStockMaster.getInstrumentType(), catalogEntry.instrumentType())
                && java.util.Objects.equals(existingStockMaster.getStatus(), catalogEntry.status());
    }

    /**
     * Checks if the existing stock master record has the same identity as the catalog row.
     * @param existing the existing stock master record
     * @param row the catalog row to compare against
     * @return true if the identity fields match, false otherwise
     */
    private static boolean hasSameStockIdentity(StockMaster existingStockMaster, CatalogRow catalogEntry) {
        return java.util.Objects.equals(existingStockMaster.getProviderInstrumentCode(), catalogEntry.providerInstrumentCode())
                && java.util.Objects.equals(existingStockMaster.getSymbol(), catalogEntry.symbol())
                && java.util.Objects.equals(existingStockMaster.getExchange(), catalogEntry.exchange());
    }
}
