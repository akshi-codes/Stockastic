package com.stockastic.portfolio.audit;

import java.time.Instant;
import java.util.UUID;


/**
 * Represents an audit export plan in the system.
 * This record encapsulates all relevant information for an audit export plan, including export ID, request timestamp, status, and output policy.
 * AuditExportPlan
 * @param exportId the unique identifier for the audit export plan
 * @param requestedAt the timestamp when the export was requested
 * @param status the current status of the export plan
 * @param outputPolicy the output policy associated with the export plan
 */
public record AuditExportPlan(UUID exportId, Instant requestedAt, String status, String outputPolicy) {
}
