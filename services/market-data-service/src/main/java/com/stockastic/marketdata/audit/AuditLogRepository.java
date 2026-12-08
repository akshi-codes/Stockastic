package com.stockastic.marketdata.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface AuditLogRepository extends Repository<AuditLogEntity, UUID> {
    AuditLogEntity save(AuditLogEntity entity);
    Page<AuditLogEntity> findByOccurredAtBetweenOrderByOccurredAtAscAuditIdAsc(Instant from, Instant to, Pageable pageable);
    Page<AuditLogEntity> findByCorrelationIdOrderByOccurredAtAscAuditIdAsc(UUID correlationId, Pageable pageable);
    Page<AuditLogEntity> findByEntityTypeAndEntityIdOrderByOccurredAtAscAuditIdAsc(String entityType, UUID entityId, Pageable pageable);
    Page<AuditLogEntity> findByActorIdOrderByOccurredAtAscAuditIdAsc(UUID actorId, Pageable pageable);

    @Query("select a from AuditLogEntity a where a.occurredAt >= :from and a.occurredAt < :to order by a.occurredAt asc, a.auditId asc")
    Page<AuditLogEntity> findForAuthorizedExport(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);
}
