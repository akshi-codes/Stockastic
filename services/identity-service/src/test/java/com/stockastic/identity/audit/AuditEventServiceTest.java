package com.stockastic.identity.audit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditEventServiceTest {
    @Mock private AuditLogRepository repository;

    @Test
    void persistsAnAppendOnlyEnvelope() {
        AuditEventService service = new AuditEventService(repository, new AuditRedactor());
        service.record(new AuditEventCommand("ANONYMOUS", null, "authentication.failed", "authentication", null,
                "FAILURE", "INVALID_CREDENTIALS", UUID.randomUUID(), "trace", "request", Map.of(), Map.of(),
                Map.of("channel", "gateway", "password", "never-persist"), Instant.now()));
        verify(repository).saveAndFlush(any(AuditLogEntity.class));
    }
}
