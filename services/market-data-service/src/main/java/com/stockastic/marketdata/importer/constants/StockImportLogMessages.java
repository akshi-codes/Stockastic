package com.stockastic.marketdata.importer.constants;

/**
 * Logger templates used by the stock import workflow.
 */
public final class StockImportLogMessages {
    public static final String FAILED_BEFORE_MUTATION =
            "stock import failed before mutation: source={}, reason={}, retryable={}";
    public static final String COMPLETED =
            "stock import completed: source={}, version={}, fingerprint={}, total={}, successful={}, rejected={}, inserted={}, unchanged={}, preserved={}, outcome={}, correlationId={}, retryable={}";
    public static final String AUDIT_APPEND_FAILED =
            "stock import audit append failed: correlationId={}";
    public static final String FAILED =
            "stock import failed: source={}, reason={}, outcome=FAILED, correlationId={}, retryable={}";
    public static final String WORKER_NOT_TERMINATED =
            "stock import row worker did not terminate after cancellation";

    private StockImportLogMessages() {
    }
}
