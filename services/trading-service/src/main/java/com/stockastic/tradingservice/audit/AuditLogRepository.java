package com.stockastic.tradingservice.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;

import java.util.UUID;

public interface AuditLogRepository extends Repository<AuditLogEntity, UUID>, JpaSpecificationExecutor<AuditLogEntity> {
    <S extends AuditLogEntity> S save(S entity);

    Page<AuditLogEntity> findByCorrelationIdOrderByOccurredAtDescAuditIdDesc(UUID correlationId, Pageable pageable);

    Page<AuditLogEntity> findByEntityTypeAndEntityIdOrderByOccurredAtDescAuditIdDesc(
            String entityType, UUID entityId, Pageable pageable);

    Page<AuditLogEntity> findByActorIdOrderByOccurredAtDescAuditIdDesc(UUID actorId, Pageable pageable);
}
