package com.stockastic.identity.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Service
@Profile("database")
@RequiredArgsConstructor
public class AuditEventService {
    private final AuditLogRepository repository;
    private final AuditRedactor redactor;

    /** Audit failure deliberately propagates so callers cannot report a durable success without evidence. */
    @Transactional
    public void record(AuditEventCommand command) { repository.saveAndFlush(new AuditLogEntity(command, redactor)); }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(AuditEventCommand command) {
        repository.saveAndFlush(new AuditLogEntity(command, redactor));
    }
}
