package com.stockastic.portfolio.audit;

import com.stockastic.portfolio.config.ServiceProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Service boundary for Portfolio audit writes and authorized local reads.
 * Call record from the same REQUIRED transaction as the Portfolio mutation.
 */
@Service
@Profile("database")
public class AuditEventService {

    private final AuditLogRepository repository;
    private final ServiceProperties serviceProperties;
    private final AuditRedactor redactor;

    public AuditEventService(AuditLogRepository repository, ServiceProperties serviceProperties,
                             AuditRedactor redactor) {
        this.repository = repository;
        this.serviceProperties = serviceProperties;
        this.redactor = redactor;
    }

    /**
     * Records a new audit event based on the provided request. The request is first redacted to ensure sensitive information is protected before persisting the event.
     * @param request the audit event request containing details of the event to be recorded
     * @return the recorded audit event
     */
    @Transactional
    public AuditEvent record(AuditEventRequest request) {
        AuditRedactor.RedactedPayload safe = redactor.redact(request);
        AuditEvent event = new AuditEvent(
                UUID.randomUUID(),
                serviceProperties.name(),
                1,
                request.actorType(),
                request.actorId(),
                request.action(),
                request.entityType(),
                request.entityId(),
                request.outcome(),
                request.reasonCode(),
                request.correlationId(),
                request.traceId(),
                request.requestId(),
                safe.beforeData(),
                safe.afterData(),
                safe.metadata(),
                request.occurredAt() == null ? Instant.now() : request.occurredAt());
        repository.save(AuditLogEntity.from(event));
        return event;
    }


    /**
     * Searches for audit events based on the provided query and the access rights of the principal.
     * @param query the audit query containing filtering and pagination options
     * @param principal the principal (actor) requesting the search
     * @return a page of audit log entities matching the query and accessible by the principal
     */
    @Transactional(readOnly = true)
    public Page<AuditLogEntity> search(AuditQuery query, AuditPrincipal principal) {
        requireReadAccess(principal);
        return repository.search(query.fromTime(), query.toTime(), query.correlationId(), query.entityType(),
                query.entityId(), query.actorId(), query.reasonCode(), query.pageable());
    }


   /**
    * Plans an export of audit events based on the provided query and the access rights of the principal.
    * @param query the audit query containing filtering and pagination options for the export
    * @param principal the principal (actor) requesting the export
    * @return an audit export plan detailing how the export will be carried out
    */
    @Transactional(readOnly = true)
    public AuditExportPlan planExport(AuditQuery query, AuditPrincipal principal) {
        requireReadAccess(principal);
        return new AuditExportPlan(UUID.randomUUID(), Instant.now(), "ASYNC_REQUIRED",
                "Local portfolio audit data only; access-check at request and retrieval time; redact before output");
    }


    /**
     * Retrieves the current audit retention policy.
     * @return the audit retention policy
     */
    public AuditRetentionPolicy retentionPolicy() {
        return AuditRetentionPolicy.unresolved();
    }


    /**
     * Ensures that the given principal has read access to audit events.
     * @param principal the principal (actor) whose access rights are being checked
     * @throws AuditAccessDeniedException if the principal does not have read access
     */
    private void requireReadAccess(AuditPrincipal principal) {
        if (principal == null || !principal.canReadAudit()) {
            throw new AuditAccessDeniedException();
        }
    }
}
