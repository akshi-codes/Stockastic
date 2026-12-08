package com.stockastic.marketdata.importer.exception;

/**
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 * Enum representing different classifications of dependency failures.
 */
public enum DependencyFailureClassification {
    CONFIGURATION,
    SOURCE,
    DATABASE,
    TRANSIENT_DEPENDENCY
}
