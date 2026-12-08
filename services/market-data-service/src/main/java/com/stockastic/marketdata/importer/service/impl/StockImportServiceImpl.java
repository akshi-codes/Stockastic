package com.stockastic.marketdata.importer.service.impl;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.constants.StockMasterConstants;
import com.stockastic.marketdata.importer.pipeline.StockCatalogParser;
import com.stockastic.marketdata.importer.pipeline.StockImportRowProcessor;
import com.stockastic.marketdata.importer.persistence.StockMasterFactory;
import com.stockastic.marketdata.importer.constants.StockImportLogMessages;
import com.stockastic.marketdata.importer.constants.StockImportMessages;
import com.stockastic.marketdata.importer.exception.StockImportException;
import com.stockastic.marketdata.importer.exception.ImportDependencyException;
import com.stockastic.marketdata.importer.exception.DependencyFailureClassification;
import com.stockastic.marketdata.importer.result.*;
import com.stockastic.marketdata.importer.source.CatalogDocument;
import com.stockastic.marketdata.importer.source.CatalogRow;
import com.stockastic.marketdata.importer.service.StockImportService;
import com.stockastic.marketdata.importer.validation.StockCatalogDuplicateTracker;
import com.stockastic.marketdata.importer.validation.StockCatalogRowValidator;
import com.stockastic.marketdata.importer.validation.StockCatalogValidationResult;
import com.stockastic.marketdata.audit.AuditEventService;
import com.stockastic.marketdata.audit.AuditRequestContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Internal application service for additive stock-master catalog imports.
 * This is the main coordinator for the stock master import process.
 * This service is responsible for parsing, validating, and processing stock
 * master data from various sources.
 * It delegates the actual processing of each stock import row to the configured
 * row processor.
 * 
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
@Service
@Profile("database")
public class StockImportServiceImpl implements StockImportService {
    private static final Logger LOGGER = LoggerFactory.getLogger(StockImportServiceImpl.class);
    private final StockCatalogParser parser;
    private final StockCatalogRowValidator validator;
    private final StockMasterFactory factory;
    private final StockImportRowProcessor rowProcessor;
    private final MarketDataProperties properties;
    private final ObjectProvider<AuditEventService> auditServiceProvider;
    private final AuditRequestContext auditRequestContext;

    @Autowired
    public StockImportServiceImpl(StockCatalogParser parser, StockCatalogRowValidator validator,
            StockMasterFactory factory, StockImportRowProcessor rowProcessor, MarketDataProperties properties,
            ObjectProvider<AuditEventService> auditServiceProvider, AuditRequestContext auditRequestContext) {
        this.parser = parser;
        this.validator = validator;
        this.factory = factory;
        this.rowProcessor = rowProcessor;
        this.properties = properties;
        this.auditServiceProvider = auditServiceProvider;
        this.auditRequestContext = auditRequestContext;
    }

    public StockImportServiceImpl(StockCatalogParser parser, StockCatalogRowValidator validator,
            StockMasterFactory factory, StockImportRowProcessor rowProcessor, MarketDataProperties properties) {
        this(parser, validator, factory, rowProcessor, properties, null, null);
    }

    /**
     * It reads stock master data from the configured source.
     * Then delegates the actual processing of each stock import row to the
     * configured row processor.
     * It returns an ImportSummary detailing the outcome of the import operation.
     * 
     * @return an ImportSummary detailing the outcome of the import operation
     */
    public ImportSummary importConfiguredCatalog() {
        return importCatalogSource(properties.getImporter().getSource());
    }

    /**
     * Here, the source is parsed into a CatalogDocument, validated, and then
     * processed row by row.
     *
     * @param source the source from which to import stock master data
     * @return an ImportSummary detailing the outcome of the import operation
     */
    public ImportSummary importCatalogSource(String source) {
        try {
            CatalogDocument document = parser.parseCatalogSource(source); // complete structural read before any
                                                                          // mutation
            return importCatalogDocument(source, document, source.equals(properties.getImporter().getSource()));
        } catch (StockImportException ex) {
            LOGGER.warn(StockImportLogMessages.FAILED_BEFORE_MUTATION,
                    sanitizeCatalogSource(source), ex.getReasonCode(), ex.isRetryable());
            ImportSummary summary = createFailedImportSummary(source, ex.getReasonCode(), ex.isRetryable(), null, null);
            appendStockImportAudit(summary);
            return summary;
        }
    }

    /**
     * Imports the given catalog document, validating it and processing each row.
     * This method is typically used when the source is already known and parsed
     * into a CatalogDocument.
     *
     * @param source   the source from which the catalog document was obtained
     * @param document the catalog document to import
     * @return an ImportSummary detailing the outcome of the import operation
     */
    public ImportSummary importCatalogDocument(String source, CatalogDocument document) {
        return importCatalogDocument(source, document, false);
    }

    /**
     * Imports the given catalog document, validating it and processing each row.
     * The import process includes row-level validation, duplicate detection, and
     * normalization of stock data.
     * Returns an ImportSummary detailing the outcome of the import operation.
     * Throws a StockImportException if the document is malformed or does not meet
     * the expected structure for an initial catalog.
     * 
     * @param source         the source from which the catalog document was obtained
     * @param document       the catalog document to import
     * @param initialCatalog whether the catalog is an initial catalog
     * @return an ImportSummary detailing the outcome of the import operation
     */
    private ImportSummary importCatalogDocument(String source, CatalogDocument document, boolean initialCatalog) {
        OffsetDateTime started = OffsetDateTime.now();
        String correlationId = UUID.randomUUID().toString();
        try {
            validateDocument(document, initialCatalog); // structural gate: no row processor has run yet
        } catch (StockImportException ex) {
            ImportSummary summary = createFailedImportSummary(source, ex.getReasonCode(), ex.isRetryable(),
                    document == null ? null : document.catalogVersion(),
                    document == null ? null : document.sourceFingerprint(),
                    started, correlationId);
            appendStockImportAudit(summary);
            return summary;
        }

        // This map keeps track of the count of each rejection reason encountered during
        // the import process.
        Map<SafeReasonCode, Integer> reasons = new EnumMap<>(SafeReasonCode.class);
        // Lists to store details of preserved and rejected rows
        List<String> preservationDetails = new ArrayList<>(), rejectedDetails = new ArrayList<>();
        // List to store normalized catalog rows, initialized with nulls for each stock
        // in the document
        List<CatalogRow> normalized = new ArrayList<>(Collections.nCopies(document.stocks().size(), null));
        // Tracker to detect duplicate stock identities within the catalog
        StockCatalogDuplicateTracker duplicates = new StockCatalogDuplicateTracker();
        for (int i = 0; i < document.stocks().size(); i++) {
            StockCatalogValidationResult validation = validator.validate(i + 1, document.stocks().get(i),
                    properties.getImporter().getApprovedProvider());
            // If the row is not valid according to the initial validation, record the
            // rejection and skip further processing.
            if (!validation.valid()) {
                recordRejection(validation, reasons, rejectedDetails);
                continue;
            }
            // Check for duplicate stock identities within the catalog using the duplicate
            // tracker.
            StockCatalogValidationResult occurrence = duplicates.checkForDuplicateCatalogEntry(i + 1,
                    validation.normalizedRow());
            if (!occurrence.valid()) {
                recordRejection(occurrence, reasons, rejectedDetails);
                continue;
            }
            normalized.set(i, validation.normalizedRow());
        }
        // Summarize the results of the import process, including
        // number of new db rows inserted,
        // number of rows already existing in the database,
        // number of rows whose existing records were preserved, conflicts, and rejected
        // rows during validation.
        int inserted = 0, unchanged = 0, preserved = 0, conflicts = conflictCount(reasons),
                rejected = rejectedDetails.size();
        boolean retryableFailure = false;
        int batchSize = properties.getImporter().getProcessing().getBatchSize();
        long rowTimeoutNanos = TimeUnit.SECONDS.toNanos(
                properties.getImporter().getProcessing().getRowTimeoutSeconds());
        // Create a single-threaded executor for processing rows with a timeout.
        ExecutorService rowExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread worker = new Thread(r, "stock-import-row");
            // Set the worker thread as a daemon so it doesn't prevent JVM shutdown.
            worker.setDaemon(true);
            return worker;
        });
        try {
            // Process each batch of rows within the normalized catalog, handling inserts,
            // conflicts, and rejections.
            for (int batchStart = 0; batchStart < normalized.size(); batchStart += batchSize) {
                int batchEnd = Math.min(normalized.size(), batchStart + batchSize);
                for (int i = batchStart; i < batchEnd; i++) {
                    CatalogRow row = normalized.get(i);
                    // invalid or duplicate rows are represented as null in the normalized list
                    if (row == null)
                        continue;
                    try {
                        // Process the current row with a timeout, handling potential insert conflicts
                        // and rejections.
                        RowProcessingResult result = processRowWithTimeout(rowExecutor, row, rowTimeoutNanos);
                        switch (result.outcome()) {
                            case INSERTED -> inserted++;
                            case UNCHANGED -> unchanged++;
                            case EXISTING_RECORD_PRESERVED -> {
                                preserved++;
                                conflicts++;
                                preservationDetails
                                        .add("row=" + (i + 1) + ": " + sanitizeFailureDetail(result.conflictDetail(),
                                                StockImportMessages.SEED_DIFFERENCES_NOT_APPLIED));
                            }
                            default -> {
                                rejected++;
                                SafeReasonCode reason = result.reasonCode() == SafeReasonCode.NONE
                                        ? SafeReasonCode.INVALID_ROW
                                        : result.reasonCode();
                                increment(reasons, reason);
                                if (isConflict(reason, result.outcome()))
                                    conflicts++;
                                rejectedDetails.add("row=" + (i + 1) + ": " + reason.name());
                            }
                        }
                    } catch (StockImportException ex) {
                        rejected++;
                        increment(reasons, ex.getReasonCode());
                        rejectedDetails.add("row=" + (i + 1) + ": " + ex.getReasonCode().name());
                        retryableFailure |= ex.isRetryable();
                        if (ex.isRetryable())
                            break; // unsafe dependency failure: stop, never reconcile omissions
                    }
                }
                if (retryableFailure)
                    break;
            }
        } finally {
            shutdownRowExecutor(rowExecutor, retryableFailure);
        }
        int successful = inserted + unchanged + preserved;
        String outcome = retryableFailure ? (successful > 0 ? "PARTIAL" : "FAILED")
                : rejected == 0 ? "SUCCESS" : successful > 0 ? "PARTIAL" : "FAILED";
        ImportSummary summary = new ImportSummary(sanitizeCatalogSource(source), document.catalogVersion(),
                document.sourceFingerprint(), started, OffsetDateTime.now(),
                document.stocks().size(), successful, rejected, inserted, unchanged, preserved, conflicts, outcome,
                correlationId, "JOB", retryableFailure, reasons,
                reasons.keySet().stream().map(Enum::name).toList(), preservationDetails, rejectedDetails);
        LOGGER.info(
                StockImportLogMessages.COMPLETED,
                summary.source(), summary.catalogVersion(), summary.sourceFingerprint(), summary.totalRows(),
                summary.successfulRows(),
                summary.rejectedRows(), summary.insertedRows(), summary.unchangedRows(), summary.preservedRows(),
                summary.outcome(),
                summary.correlationId(), summary.retryable());
        appendStockImportAudit(summary);
        return summary;
    }

    /**
     * Processes a single catalog row with a specified timeout.
     * If the processing exceeds the timeout, an ImportDependencyException is
     * thrown.
     *
     * @param rowExecutor  the executor service used to process the row
     * @param row          the catalog row to process
     * @param timeoutNanos the maximum time allowed for processing the row, in
     *                     nanoseconds
     * @return the result of processing the row
     * @throws ImportDependencyException if the processing fails due to timeout,
     *                                   interruption, or execution errors
     */
    private RowProcessingResult processRowWithTimeout(ExecutorService rowExecutor, CatalogRow row,
            long timeoutNanos) {
        Future<RowProcessingResult> future = rowExecutor.submit(
                () -> rowProcessor.processCatalogEntryWithDetails(row, factory.createStockMasterEntity(row)));
        try {
            return future.get(timeoutNanos, TimeUnit.NANOSECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            awaitWorkerTermination(rowExecutor);
            throw new ImportDependencyException(DependencyFailureClassification.DATABASE,
                    SafeReasonCode.DEPENDENCY_UNAVAILABLE, true,
                    StockImportMessages.STOCK_ROW_PROCESSING_TIMEOUT);
        } catch (InterruptedException ex) {
            future.cancel(true);
            awaitWorkerTermination(rowExecutor);
            Thread.currentThread().interrupt();
            throw new ImportDependencyException(DependencyFailureClassification.DATABASE,
                    SafeReasonCode.DEPENDENCY_UNAVAILABLE, true,
                    StockImportMessages.STOCK_ROW_PROCESSING_INTERRUPTED);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof StockImportException stockImportException)
                throw stockImportException;
            throw new ImportDependencyException(DependencyFailureClassification.DATABASE,
                    SafeReasonCode.PERSISTENCE_FAILURE, true,
                    StockImportMessages.STOCK_ROW_PERSISTENCE_FAILED);
        }
    }

    /**
     * Awaits the termination of the worker threads in the given executor service.
     * This method repeatedly attempts to shut down the executor and waits for its
     * termination.
     * If the current thread is interrupted during the wait, it will restore the
     * interrupt status.
     * 
     * @param rowExecutor the executor service handling row processing
     */
    private static void awaitWorkerTermination(ExecutorService rowExecutor) {
        rowExecutor.shutdownNow();
        boolean restoreInterrupt = false;
        for (;;) {
            try {
                if (rowExecutor.awaitTermination(100, TimeUnit.MILLISECONDS)) {
                    if (restoreInterrupt)
                        Thread.currentThread().interrupt();
                    return;
                }
            } catch (InterruptedException ex) {
                restoreInterrupt = true;
            }
        }
    }

    /**
     * Shuts down the row executor service, either immediately if the import failed
     * or gracefully otherwise.
     * 
     * @param rowExecutor the executor service handling row processing
     * @param failed      whether the import has failed
     */
    private void shutdownRowExecutor(ExecutorService rowExecutor, boolean failed) {
        if (failed)
            rowExecutor.shutdownNow();
        else
            rowExecutor.shutdown();
        try {
            if (!rowExecutor.awaitTermination(100, TimeUnit.MILLISECONDS)) {
                LOGGER.warn(StockImportLogMessages.WORKER_NOT_TERMINATED);
            }
        } catch (InterruptedException ex) {
            rowExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Validates the structure of the given catalog document.
     * Throws a StockImportException if the document is malformed or does not meet
     * the expected structure for an initial catalog.
     * This includes checking that the catalog has rows and, for initial catalogs,
     * that it has the expected number of rows for each exchange.
     * 
     * @param document       the catalog document to validate
     * @param initialCatalog whether the catalog is an initial catalog
     */
    private void validateDocument(CatalogDocument document, boolean initialCatalog) {
        if (document == null || document.stocks() == null || document.stocks().isEmpty())
            throw new StockImportException(SafeReasonCode.MALFORMED_CATALOG, false,
                    StockImportMessages.CATALOG_NO_ROWS);
        if (initialCatalog) {
            int expected = properties.getImporter().getInitialCatalogSize();
            long nse = document.stocks().stream()
                    .filter(r -> r != null && StockMasterConstants.EXCHANGE_NSE.equalsIgnoreCase(r.exchange()))
                    .count();
            long bse = document.stocks().stream()
                    .filter(r -> r != null && StockMasterConstants.EXCHANGE_BSE.equalsIgnoreCase(r.exchange()))
                    .count();
            if (document.stocks().size() != expected || nse != expected / 2 || bse != expected / 2)
                throw new StockImportException(SafeReasonCode.MALFORMED_CATALOG, false,
                        StockImportMessages.INITIAL_CATALOG_INVALID);
        }
    }

    /**
     * Records a rejection for the given validation result, updating the reasons map
     * and details list accordingly.
     * 
     * @param result  the validation result for the rejected row
     * @param reasons the map of reason codes to their counts
     * @param details the list of detailed rejection messages
     */
    private static void recordRejection(StockCatalogValidationResult result, Map<SafeReasonCode, Integer> reasons,
            List<String> details) {
        increment(reasons, result.reasonCode());
        details.add("row=" + result.rowNumber() + ": " + result.reasonCode().name()
                + (result.field() == null ? "" : ": field=" + result.field()));
    }

    /**
     * Increments the count for the given reason code in the reasons map.
     * 
     * @param reasons the map of reason codes to their counts
     * @param code    the reason code to increment
     */
    private static void increment(Map<SafeReasonCode, Integer> reasons, SafeReasonCode code) {
        reasons.merge(code, 1, Integer::sum);
    }

    /**
     * Checks if the given reason and outcome indicate a conflict.
     * 
     * @param reason  the reason code for the row rejection
     * @param outcome the outcome of the row processing
     * @return true if the reason and outcome indicate a conflict, false otherwise
     */
    private static boolean isConflict(SafeReasonCode reason, RowOutcome outcome) {
        return reason == SafeReasonCode.IDENTITY_CONFLICT || reason == SafeReasonCode.DUPLICATE_INPUT
                || outcome == RowOutcome.REJECTED_DUPLICATE;
    }

    /**
     * Returns the count of conflicts based on the given reasons map.
     * 
     * @param reasons the map of reason codes to their counts
     * @return the total count of conflicts
     */
    private static int conflictCount(Map<SafeReasonCode, Integer> reasons) {
        return reasons.entrySet().stream()
                .filter(entry -> entry.getKey() == SafeReasonCode.IDENTITY_CONFLICT
                        || entry.getKey() == SafeReasonCode.DUPLICATE_INPUT)
                .mapToInt(Map.Entry::getValue).sum();
    }

    /**
     * Returns a safe detail string, using the fallback if the detail is null or
     * blank, and truncating it to 160 characters if necessary.
     * 
     * @param detail   the detail string to be sanitized
     * @param fallback the fallback string to use if the detail is null or blank
     * @return a safe detail string, truncated to 160 characters if necessary
     */
    private static String sanitizeFailureDetail(String detail, String fallback) {
        if (detail == null || detail.isBlank())
            return fallback;
        return detail.length() > 160 ? detail.substring(0, 160) : detail;
    }

    /**
     * Appends an audit event for the given import summary.
     * 
     * @param summary the import summary to be audited
     */
    private void appendStockImportAudit(ImportSummary summary) {
        if (auditServiceProvider == null || auditRequestContext == null)
            return;
        AuditEventService audit = auditServiceProvider.getIfAvailable();
        if (audit == null)
            return;
        auditRequestContext.beginJob(UUID.fromString(summary.correlationId()));
        try {
            audit.appendStockImport(summary);
        } catch (RuntimeException ex) {
            LOGGER.warn(StockImportLogMessages.AUDIT_APPEND_FAILED, summary.correlationId());
        } finally {
            auditRequestContext.clearJob();
        }
    }

    /**
     * Returns a safe source string, redacting sensitive information and truncating
     * it to 200 characters if necessary.
     * 
     * @param source the source string to be sanitized
     * @return a safe source string, truncated to 200 characters if necessary
     */
    private static String sanitizeCatalogSource(String source) {
        if (source == null)
            return StockImportMessages.UNKNOWN_SOURCE;
        String value = source.replaceAll("(?i)(password|token|secret|key)=[^& ]+", "$1=[REDACTED]");
        return value.length() > 200 ? value.substring(0, 200) : value;
    }

    /**
     * Creates a failed import summary with the given details.
     * 
     * @param source      the source of the import
     * @param reason      the reason for the failure
     * @param retryable   whether the failure is retryable
     * @param version     the version of the import
     * @param fingerprint the fingerprint of the import
     * @return an import summary representing the failed import
     */
    private ImportSummary createFailedImportSummary(String source, SafeReasonCode reason, boolean retryable,
            String version, String fingerprint) {
        return createFailedImportSummary(source, reason, retryable, version, fingerprint,
                OffsetDateTime.now(), UUID.randomUUID().toString());
    }

    /**
     * Creates a failed import summary with the given details, including the start
     * time and correlation ID.
     * 
     * @param source        the source of the import
     * @param reason        the reason for the failure
     * @param retryable     whether the failure is retryable
     * @param version       the version of the import
     * @param fingerprint   the fingerprint of the import
     * @param started       the start time of the import
     * @param correlationId the correlation ID of the import
     * @return an import summary representing the failed import
     */
    private ImportSummary createFailedImportSummary(String source, SafeReasonCode reason, boolean retryable,
            String version, String fingerprint,
            OffsetDateTime started, String correlationId) {
        Map<SafeReasonCode, Integer> reasons = new EnumMap<>(SafeReasonCode.class);
        reasons.put(reason, 1);
        ImportSummary summary = new ImportSummary(sanitizeCatalogSource(source), version, fingerprint, started,
                OffsetDateTime.now(),
                0, 0, 0, 0, 0, 0, 0, "FAILED", correlationId, "JOB", retryable, reasons,
                List.of(reason.name()), List.of(), List.of());
        LOGGER.warn(StockImportLogMessages.FAILED,
                summary.source(), reason, summary.correlationId(), retryable);
        return summary;
    }
}
