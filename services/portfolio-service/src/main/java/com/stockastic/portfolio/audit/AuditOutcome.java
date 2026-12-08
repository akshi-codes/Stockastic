package com.stockastic.portfolio.audit;


/**
 * Represents the possible outcomes of an audit operation.
 *
 * Possible values include:
 * - SUCCESS: The audit operation was successful.
 * - FAILURE: The audit operation failed.
 * - DENIED: The audit operation was denied.
 * - NOOP: No operation was performed as part of the audit.
 *
 * @enum AuditOutcome
 * @brief Enumerates the possible outcomes of an audit operation.
 */
public enum AuditOutcome {
    SUCCESS,
    FAILURE,
    DENIED,
    NOOP
}
