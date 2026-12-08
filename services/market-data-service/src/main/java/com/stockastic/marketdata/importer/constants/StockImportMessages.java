package com.stockastic.marketdata.importer.constants;

/**
 * Human-readable messages used by the stock import workflow.
 */
public final class StockImportMessages {
    public static final String ROW_MISSING = "Row is missing";
    public static final String PROVIDER_CODE_INVALID = "Provider code is invalid";
    public static final String PROVIDER_EXCHANGE_INVALID = "Provider exchange is invalid";
    public static final String PROVIDER_IDENTITY_INVALID = "Provider identity is invalid";
    public static final String CATALOG_CLASSIFICATION_INVALID = "Catalog classification is invalid";
    public static final String REQUIRED_FIELD_MISSING_TEMPLATE = "Required field is missing: %s";

    public static final String CATALOG_SOURCE_EMPTY = "Catalog source is empty";
    public static final String CATALOG_DOCUMENT_INVALID = "Catalog document is invalid";
    public static final String CATALOG_DOCUMENT_NOT_OBJECT = "Catalog document is not an object";
    public static final String CATALOG_STOCKS_NOT_ARRAY = "Catalog stocks member is not an array";
    public static final String CATALOG_NON_OBJECT_ROW = "Catalog contains a non-object row";
    public static final String CATALOG_SOURCE_UNREADABLE = "Catalog source could not be read";
    public static final String CATALOG_NO_ROWS = "Catalog has no rows";
    public static final String INITIAL_CATALOG_INVALID = "Initial catalog structure is invalid";
    public static final String HASH_ALGORITHM_UNAVAILABLE = "SHA-256 unavailable";
    public static final String UNKNOWN_SOURCE = "unknown";

    public static final String ROW_REJECTED = "Row rejected";
    public static final String VALID_ROW = "Valid";
    public static final String DUPLICATE_IDENTITY = "Duplicate input identity; first occurrence is retained";
    public static final String PROVIDER_CODE_CONFLICT_INPUT =
            "Provider code conflicts with an earlier input row";
    public static final String EXISTING_VALUES_PRESERVED =
            "Existing record values preserved for canonical identity";
    public static final String CONCURRENT_WINNER_PRESERVED =
            "Concurrent winner preserved for canonical identity";
    public static final String PROVIDER_CODE_BELONGS_TO_ANOTHER_IDENTITY =
            "Provider code belongs to another identity";
    public static final String STOCK_ROW_PERSISTENCE_FAILED = "Stock row persistence failed";
    public static final String SEED_DIFFERENCES_NOT_APPLIED =
            "preserved existing values; seed differences not applied";
    public static final String STOCK_ROW_PROCESSING_TIMEOUT =
            "Stock row processing exceeded configured timeout";
    public static final String STOCK_ROW_PROCESSING_INTERRUPTED =
            "Stock row processing was interrupted";

    private StockImportMessages() {
    }
}
