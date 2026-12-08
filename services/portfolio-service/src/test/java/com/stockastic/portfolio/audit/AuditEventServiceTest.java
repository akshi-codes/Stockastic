package com.stockastic.portfolio.audit;

import com.stockastic.portfolio.config.ServiceProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditEventServiceTest {

    @Mock
    private AuditLogRepository repository;

    @Test
    void buildsUniformEnvelopeAndPersistsTheRedactedEntity() {
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        AuditEventService service = service();
        UUID correlationId = UUID.randomUUID();

        AuditEvent event = service.record(new AuditEventRequest(
                ActorType.USER, UUID.randomUUID(), AuditAction.RESERVATION_COMMITTED, "Reservation", UUID.randomUUID(),
                AuditOutcome.SUCCESS, "NONE", correlationId, "trace-1", "request-1",
                Map.of("state", "RESERVED"), Map.of("state", "COMMITTED"), Map.of("operation", "commit"), null));

        assertThat(event.auditId()).isNotNull();
        assertThat(event.serviceName()).isEqualTo("portfolio-service");
        assertThat(event.schemaVersion()).isOne();
        assertThat(event.action()).isEqualTo(AuditAction.RESERVATION_COMMITTED);
        assertThat(event.outcome()).isEqualTo(AuditOutcome.SUCCESS);
        assertThat(event.correlationId()).isEqualTo(correlationId);
        assertThat(event.metadata()).containsEntry("operation", "commit");
        verify(repository).save(any(AuditLogEntity.class));
    }

    @Test
    void rejectsMissingRequiredEnvelopeFields() {
        AuditEventService service = service();

        assertThatThrownBy(() -> service.record(new AuditEventRequest(
                null, null, AuditAction.WALLET_FUNDED, "Wallet", null, AuditOutcome.SUCCESS, "NONE",
                UUID.randomUUID(), "trace", "request", null, null, Map.of(), null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("actorType");
    }

    @Test
    void doesNotReportSuccessWhenAuditPersistenceFails() {
        when(repository.save(any())).thenThrow(new DataAccessResourceFailureException("database unavailable"));

        assertThatThrownBy(() -> service().record(validRequest()))
                .isInstanceOf(DataAccessResourceFailureException.class);
    }

    @Test
    void exportHookRequiresAuthorizedPrincipalAndDeclaresAsyncRedactedOutput() {
        AuditEventService service = service();

        assertThatThrownBy(() -> service.planExport(query(), new AuditPrincipal(ActorType.USER, UUID.randomUUID())))
                .isInstanceOf(AuditAccessDeniedException.class);
        assertThat(service.planExport(query(), new AuditPrincipal(ActorType.ADMIN, UUID.randomUUID())).status())
                .isEqualTo("ASYNC_REQUIRED");
        assertThat(service.retentionPolicy().status()).isEqualTo("UNRESOLVED");
    }

    private AuditEventService service() {
        return new AuditEventService(repository,
                new ServiceProperties("portfolio-service", "Portfolio Service", 8084, "portfolio", "Portfolio"),
                new AuditRedactor());
    }

    private AuditEventRequest validRequest() {
        return new AuditEventRequest(ActorType.SYSTEM, null, AuditAction.SETTLEMENT_FAILED, "Settlement", null,
                AuditOutcome.FAILURE, "DEPENDENCY_UNAVAILABLE", UUID.randomUUID(), "trace", "request",
                null, null, Map.of(), null);
    }

    private AuditQuery query() {
        return new AuditQuery(null, null, null, null, null, null, null, 0, 25);
    }
}
