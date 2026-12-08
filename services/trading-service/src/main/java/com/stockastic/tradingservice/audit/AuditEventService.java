package com.stockastic.tradingservice.audit;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class AuditEventService {
    private static final Pattern REASON_CODE = Pattern.compile("(?:NONE|[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)*)");
    private static final String SERVICE_NAME = "trading-service";
    private final ObjectProvider<AuditLogRepository> repositoryProvider;
    private final AuditRedactor redactor;
    private final AuditAccessPolicy accessPolicy;

    public AuditEventService(ObjectProvider<AuditLogRepository> repositoryProvider,
                             AuditRedactor redactor,
                             AuditAccessPolicy accessPolicy) {
        this.repositoryProvider = repositoryProvider;
        this.redactor = redactor;
        this.accessPolicy = accessPolicy;
    }

    @Transactional
    public AuditLogEntity record(AuditEventRequest request) {
        validate(request);
        AuditLogRepository repository = repositoryProvider.getIfAvailable();
        if (repository == null) {
            throw new AuditPersistenceException("Trading audit persistence is unavailable");
        }

        AuditRedactor.RedactedData<Map<String, String>> before = redactor.redactState(request.beforeData());
        AuditRedactor.RedactedData<Map<String, String>> after = redactor.redactState(request.afterData());
        AuditRedactor.RedactedData<Map<String, Object>> metadata = redactor.redactMetadata(request.metadata());
        Map<String, Object> safeMetadata = new LinkedHashMap<>(metadata.value());
        if (before.redactionApplied() || after.redactionApplied() || metadata.redactionApplied()) {
            safeMetadata.put("redactionApplied", true);
        }

        AuditLogEntity entity = AuditLogEntity.builder()
                .auditId(UUID.randomUUID())
                .serviceName(SERVICE_NAME)
                .schemaVersion(1)
                .actorType(request.actorType().name())
                .actorId(request.actorId())
                .action(request.action().value())
                .entityType(request.action().entityType())
                .entityId(request.entityId())
                .outcome(request.outcome().name())
                .reasonCode(request.reasonCode())
                .correlationId(request.context().correlationId())
                .traceId(request.context().traceId())
                .requestId(request.context().requestId())
                .beforeData(before.value().isEmpty() ? null : before.value())
                .afterData(after.value().isEmpty() ? null : after.value())
                .metadata(Map.copyOf(safeMetadata))
                .occurredAt(request.occurredAt() == null ? Instant.now() : request.occurredAt())
                .build();
        try {
            return repository.save(entity);
        } catch (RuntimeException exception) {
            throw new AuditPersistenceException("Trading audit event could not be persisted", exception);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AuditLogEntity recordFailure(AuditEventRequest request) {
        return record(request);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogEntity> find(AuditQuery query, Pageable pageable) {
        accessPolicy.requireReadAccess();
        Specification<AuditLogEntity> specification = (root, ignored, cb) -> cb.conjunction();
        if (query.correlationId() != null) {
            specification = specification.and((root, ignored, cb) -> cb.equal(root.get("correlationId"), query.correlationId()));
        }
        if (query.entityType() != null) {
            specification = specification.and((root, ignored, cb) -> cb.equal(root.get("entityType"), query.entityType()));
        }
        if (query.entityId() != null) {
            specification = specification.and((root, ignored, cb) -> cb.equal(root.get("entityId"), query.entityId()));
        }
        if (query.actorId() != null) {
            specification = specification.and((root, ignored, cb) -> cb.equal(root.get("actorId"), query.actorId()));
        }
        if (query.outcome() != null) {
            specification = specification.and((root, ignored, cb) -> cb.equal(root.get("outcome"), query.outcome().name()));
        }
        if (query.reasonCode() != null) {
            specification = specification.and((root, ignored, cb) -> cb.equal(root.get("reasonCode"), query.reasonCode()));
        }
        if (query.from() != null) {
            specification = specification.and((root, ignored, cb) -> cb.greaterThanOrEqualTo(root.get("occurredAt"), query.from()));
        }
        if (query.to() != null) {
            specification = specification.and((root, ignored, cb) -> cb.lessThanOrEqualTo(root.get("occurredAt"), query.to()));
        }
        AuditLogRepository repository = repositoryProvider.getIfAvailable();
        if (repository == null) {
            throw new AuditPersistenceException("Trading audit persistence is unavailable");
        }
        return repository.findAll(specification, pageable);
    }

    private void validate(AuditEventRequest request) {
        if (request == null || request.action() == null || request.actorType() == null || request.outcome() == null
                || request.context() == null || request.reasonCode() == null
                || request.reasonCode().length() > 100 || !REASON_CODE.matcher(request.reasonCode()).matches()) {
            throw new IllegalArgumentException("Audit event envelope is invalid");
        }
        if (request.actorId() == null && request.actorType() == AuditActorType.USER) {
            // An authenticated subject may be unavailable at a boundary; the event remains safe without actorId.
        }
    }

    public record AuditQuery(Instant from, Instant to, UUID correlationId, String entityType,
                             UUID entityId, UUID actorId, AuditOutcome outcome, String reasonCode) {
    }
}
