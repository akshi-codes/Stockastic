package com.stockastic.portfolio.audit;


/**
 * Thrown when an attempt to access audit information is denied due to insufficient permissions.
 *
 * @class AuditAccessDeniedException
 * @brief Exception thrown when audit access is denied due to insufficient permissions.
 */
public class AuditAccessDeniedException extends RuntimeException {

    public AuditAccessDeniedException() {
        super("Audit access is restricted to authorized administrators and services");
    }
}
