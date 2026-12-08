package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.importer.pipeline.StockImportRowProcessor;
import com.stockastic.marketdata.importer.service.impl.StockImportServiceImpl;
import com.stockastic.marketdata.importer.exception.*;
import com.stockastic.marketdata.importer.result.*;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.source.IdentityKey;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import org.mockito.InOrder;
import org.springframework.dao.DataIntegrityViolationException;
import com.stockastic.marketdata.importer.persistence.StockImportInsertExecutor;
import com.stockastic.marketdata.repository.StockRepository;
import com.stockastic.marketdata.entity.StockMaster;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

class StockMasterPersistenceFailureIntegrationTest {
    @Test void stopsWhenPersistenceProgressIsUnsafeAndMarksRetryable() {
        StockImportRowProcessor processor = mock(StockImportRowProcessor.class);
        when(processor.processCatalogEntryWithDetails(any(), any())).thenThrow(new ImportDependencyException(
                DependencyFailureClassification.DATABASE, SafeReasonCode.PERSISTENCE_FAILURE, true, "Stock row persistence failed"));
        StockImportServiceImpl importer = StockMasterMixedValidityIntegrationTest.importer(processor);
        ImportSummary summary = importer.importCatalogDocument("test", new CatalogDocument("v1", "fp", List.of(
                StockMasterMixedValidityIntegrationTest.row("ABC", "YAHOO:NSE:ABC.NS", "IT"),
                StockMasterMixedValidityIntegrationTest.row("DEF", "YAHOO:NSE:DEF.NS", "IT"))));
        assertThat(summary.retryable()).isTrue();
        assertThat(summary.outcome()).isEqualTo("FAILED");
        assertThat(summary.reasonCounts()).containsEntry(SafeReasonCode.PERSISTENCE_FAILURE, 1);
        verify(processor, times(1)).processCatalogEntryWithDetails(any(), any());
    }

    @Test void uniquenessRaceLooksUpWinnerOnlyAfterInsertTransactionFails() {
        StockRepository repository = mock(StockRepository.class);
        StockImportInsertExecutor insertExecutor = mock(StockImportInsertExecutor.class);
        CatalogRow row = StockMasterMixedValidityIntegrationTest.row("ABC", "YAHOO:NSE:ABC.NS", "IT");
        StockMaster winner = new StockMaster(UUID.randomUUID(), row.providerInstrumentCode(), row.symbol(), row.name(),
                row.exchange(), row.market(), row.sector(), row.currency(), row.instrumentType(), row.status(),
                OffsetDateTime.now(), OffsetDateTime.now());
        when(repository.findByProviderInstrumentCodeAndExchangeAndSymbol(
                row.providerInstrumentCode(), row.exchange(), row.symbol()))
                .thenReturn(Optional.empty(), Optional.of(winner));
        when(repository.findByProviderInstrumentCode(row.providerInstrumentCode())).thenReturn(Optional.empty());
        when(insertExecutor.insert(any())).thenThrow(new DataIntegrityViolationException("unique"));
        StockImportRowProcessor processor = new StockImportRowProcessor(repository, insertExecutor);

        var result = processor.processCatalogEntryWithDetails(row, winner);

        assertThat(result.outcome()).isEqualTo(RowOutcome.UNCHANGED);
        InOrder order = inOrder(insertExecutor, repository);
        order.verify(insertExecutor).insert(any());
        order.verify(repository).findByProviderInstrumentCodeAndExchangeAndSymbol(
                row.providerInstrumentCode(), row.exchange(), row.symbol());
    }
    @Test void providerCodeRaceForDifferentIdentityIsRejectedAsConflict() {
        StockRepository repository = mock(StockRepository.class);
        StockImportInsertExecutor insertExecutor = mock(StockImportInsertExecutor.class);
        CatalogRow row = StockMasterMixedValidityIntegrationTest.row("ABC", "YAHOO:NSE:ABC.NS", "IT");
        StockMaster otherIdentity = new StockMaster(UUID.randomUUID(), row.providerInstrumentCode(), "OTHER",
                "OTHER LIMITED", "BSE", "INDIA", "IT", "INR", "EQUITY", "ACTIVE",
                OffsetDateTime.now(), OffsetDateTime.now());
        when(repository.findByProviderInstrumentCodeAndExchangeAndSymbol(
                row.providerInstrumentCode(), row.exchange(), row.symbol()))
                .thenReturn(Optional.empty(), Optional.empty());
        when(repository.findByProviderInstrumentCode(row.providerInstrumentCode()))
                .thenReturn(Optional.empty(), Optional.of(otherIdentity));
        when(insertExecutor.insert(any())).thenThrow(new DataIntegrityViolationException("unique"));

        RowProcessingResult result = new StockImportRowProcessor(repository, insertExecutor)
                .processCatalogEntryWithDetails(row, otherIdentity);

        assertThat(result.outcome()).isEqualTo(RowOutcome.REJECTED_DUPLICATE);
        assertThat(result.reasonCode()).isEqualTo(SafeReasonCode.IDENTITY_CONFLICT);
        InOrder order = inOrder(insertExecutor, repository);
        order.verify(insertExecutor).insert(any());
        order.verify(repository).findByProviderInstrumentCodeAndExchangeAndSymbol(
                row.providerInstrumentCode(), row.exchange(), row.symbol());
        order.verify(repository).findByProviderInstrumentCode(row.providerInstrumentCode());
    }
}
