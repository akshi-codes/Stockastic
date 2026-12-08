package com.stockastic.portfolio.repository;

/**
 * JPQL and native SQL statements used by Portfolio repositories.
 */
public final class SqlConstants {

    private SqlConstants() {
    }

    public static final String AUDIT_LOG_SEARCH_QUERY = """
            select audit from AuditLogEntity audit
            where (:fromTime is null or audit.occurredAt >= :fromTime)
              and (:toTime is null or audit.occurredAt < :toTime)
              and (:correlationId is null or audit.correlationId = :correlationId)
              and (:entityType is null or audit.entityType = :entityType)
              and (:entityId is null or audit.entityId = :entityId)
              and (:actorId is null or audit.actorId = :actorId)
              and (:reasonCode is null or audit.reasonCode = :reasonCode)
            order by audit.occurredAt asc, audit.auditId asc
            """;
}
