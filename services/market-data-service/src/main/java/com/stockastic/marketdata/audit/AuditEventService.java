package com.stockastic.marketdata.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.importer.result.ImportSummary;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditEventService {
    private final ObjectProvider<AuditLogRepository> repositoryProvider;
    private final AuditRedactor redactor;
    private final AuditRequestContext requestContext;
    private final MarketDataProperties properties;

    @Transactional
    public AuditLogEntity append(String action, String entityType, UUID entityId, AuditOutcome outcome,
                                 String reasonCode, Map<String, ?> beforeData, Map<String, ?> afterData,
                                 Map<String, ?> metadata) {
        AuditEvent event = new AuditEvent(UUID.randomUUID(), properties.getService().getName(), 1,
                requestContext.actorType(), requestContext.actorId(), action, entityType, entityId, outcome,
                reasonCode, requestContext.correlationId(), requestContext.traceId(), requestContext.requestId(),
                redactor.redactState(beforeData), redactor.redactState(afterData), redactor.redactMetadata(metadata), Instant.now());
        AuditLogRepository repository = repositoryProvider.getIfAvailable();
        if (repository == null) throw new IllegalStateException("Audit persistence is not configured");
        return repository.save(new AuditLogEntity(event));
    }

    public AuditLogEntity appendStockImport(ImportSummary summary) {
        Map<String, Object> metadata = new java.util.LinkedHashMap<>();
        metadata.put("source", summary.source());
        metadata.put("catalogVersion", summary.catalogVersion());
        metadata.put("sourceFingerprint", summary.sourceFingerprint());
        metadata.put("totalRows", summary.totalRows());
        metadata.put("successfulRows", summary.successfulRows());
        metadata.put("rejectedRows", summary.rejectedRows());
        metadata.put("insertedRows", summary.insertedRows());
        metadata.put("unchangedRows", summary.unchangedRows());
        metadata.put("preservedRows", summary.preservedRows());
        metadata.put("conflictRows", summary.conflictRows());
        metadata.put("safeReasons", summary.safeReasons());
        metadata.put("preservationDetails", summary.preservationDetails());
        metadata.put("rejectedDetails", summary.rejectedDetails());
        metadata.put("outcome", summary.outcome());
        metadata.put("correlationId", summary.correlationId());
        metadata.put("actorType", summary.actorType());
        metadata.put("retryable", summary.retryable());
        metadata.put("target", "market_data.stock_master");
        metadata.put("schemaVersion", 1);
        AuditOutcome outcome = "SUCCESS".equals(summary.outcome()) ? AuditOutcome.SUCCESS : AuditOutcome.FAILURE;
        return append(MarketDataAuditAction.STOCK_IMPORTED, "StockMaster", null, outcome,
                summary.outcome(), null, null, metadata);
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_REVIEWER', 'SCOPE_ADMIN', 'SCOPE_REVIEWER')")
    @Transactional(readOnly = true)
    public Page<AuditLogEntity> findByTimeRange(Instant from, Instant to, Pageable pageable) {
        return repository().findByOccurredAtBetweenOrderByOccurredAtAscAuditIdAsc(from, to, pageable);
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_REVIEWER', 'SCOPE_ADMIN', 'SCOPE_REVIEWER')")
    @Transactional(readOnly = true)
    public Page<AuditLogEntity> findByCorrelation(UUID correlationId, Pageable pageable) {
        return repository().findByCorrelationIdOrderByOccurredAtAscAuditIdAsc(correlationId, pageable);
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_REVIEWER', 'SCOPE_ADMIN', 'SCOPE_REVIEWER')")
    @Transactional(readOnly = true)
    public Page<AuditLogEntity> findByEntity(String entityType, UUID entityId, Pageable pageable) {
        return repository().findByEntityTypeAndEntityIdOrderByOccurredAtAscAuditIdAsc(entityType, entityId, pageable);
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_REVIEWER', 'SCOPE_ADMIN', 'SCOPE_REVIEWER')")
    @Transactional(readOnly = true)
    public Page<AuditLogEntity> findByActor(UUID actorId, Pageable pageable) {
        return repository().findByActorIdOrderByOccurredAtAscAuditIdAsc(actorId, pageable);
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_REVIEWER', 'SCOPE_ADMIN', 'SCOPE_REVIEWER')")
    @Transactional(readOnly = true)
    public Page<AuditLogEntity> exportRedacted(Instant from, Instant to, Pageable pageable) {
        return repository().findForAuthorizedExport(from, to, pageable);
    }

    private AuditLogRepository repository() {
        AuditLogRepository repository = repositoryProvider.getIfAvailable();
        if (repository == null) throw new IllegalStateException("Audit persistence is not configured");
        return repository;
    }
}
