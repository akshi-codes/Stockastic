package com.stockastic.marketdata.importer.result;
/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Represents the possible safe reason codes for import outcomes.
 */
public enum SafeReasonCode {
    NONE,
    INVALID_ROW,
    MISSING_REQUIRED_FIELD,
    INVALID_ENUM_VALUE,
    INVALID_PROVIDER_CODE,
    DUPLICATE_INPUT,
    IDENTITY_CONFLICT,
    MALFORMED_CATALOG,
    MALFORMED_DOCUMENT,
    SOURCE_UNREADABLE,
    REQUIRED_FIELD_MISSING,
    INVALID_FIELD,
    DUPLICATE_IDENTITY,
    PROVIDER_CODE_CONFLICT,
    PERSISTENCE_FAILURE,
    DEPENDENCY_UNAVAILABLE,
    CONFIGURATION_INVALID
}
