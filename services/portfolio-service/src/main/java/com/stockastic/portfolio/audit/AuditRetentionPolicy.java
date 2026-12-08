package com.stockastic.portfolio.audit;

/** Retention is intentionally unresolved until Portfolio and Privacy owners approve policy. */
public record AuditRetentionPolicy(String status, Integer retentionDays, boolean legalHoldSupported) {

    public static AuditRetentionPolicy unresolved() {
        return new AuditRetentionPolicy("UNRESOLVED", null, false);
    }
}
