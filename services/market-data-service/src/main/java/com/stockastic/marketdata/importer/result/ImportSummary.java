package com.stockastic.marketdata.importer.result;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Represents a summary of the import process, including statistics and details about the import outcome.
 */
public record ImportSummary(String source, String catalogVersion, String sourceFingerprint,
                            OffsetDateTime startedAt, OffsetDateTime completedAt,
                            int totalRows, int successfulRows, int rejectedRows,
                            int insertedRows, int unchangedRows, int preservedRows,
                            int conflictRows, String outcome, String correlationId,
                            String actorType, boolean retryable,
                            Map<SafeReasonCode, Integer> reasonCounts,
                            List<String> safeReasons,
                            List<String> preservationDetails,
                            List<String> rejectedDetails) {
    public ImportSummary(String source, String catalogVersion, String sourceFingerprint,
                         OffsetDateTime startedAt, OffsetDateTime completedAt,
                         int totalRows, int successfulRows, int rejectedRows,
                         int insertedRows, int unchangedRows, int preservedRows,
                         int conflictRows, String outcome, String correlationId,
                         String actorType, boolean retryable,
                         Map<SafeReasonCode, Integer> reasonCounts,
                         List<String> safeReasons) {
        this(source, catalogVersion, sourceFingerprint, startedAt, completedAt, totalRows, successfulRows,
                rejectedRows, insertedRows, unchangedRows, preservedRows, conflictRows, outcome, correlationId,
                actorType, retryable, reasonCounts, safeReasons, List.of(), List.of());
    }

    public ImportSummary {
        reasonCounts = reasonCounts == null ? Map.of() : Map.copyOf(reasonCounts);
        safeReasons = safeReasons == null ? List.of() : List.copyOf(safeReasons);
        preservationDetails = preservationDetails == null ? List.of() : List.copyOf(preservationDetails);
        rejectedDetails = rejectedDetails == null ? List.of() : List.copyOf(rejectedDetails);
    }
}
