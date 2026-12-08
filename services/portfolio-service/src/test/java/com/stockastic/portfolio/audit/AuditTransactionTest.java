package com.stockastic.portfolio.audit;

import com.stockastic.portfolio.config.ServiceProperties;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditTransactionTest {

    @Test
    void auditWriteIsRequiredAndParticipatesInTheCallerTransaction() throws NoSuchMethodException {
        assertThat(AuditEventService.class.getMethod("record", AuditEventRequest.class)
                .isAnnotationPresent(Transactional.class)).isTrue();

        AuditLogRepository repository = Mockito.mock(AuditLogRepository.class);
        Mockito.when(repository.save(Mockito.any())).thenThrow(new DataAccessException("write failed") { });
        AuditEventService service = new AuditEventService(repository,
                new ServiceProperties("portfolio-service", "Portfolio Service", 8084, "portfolio", "Portfolio"),
                new AuditRedactor());

        assertThatThrownBy(() -> service.record(new AuditEventRequest(
                ActorType.SYSTEM, null, AuditAction.LEDGER_MUTATED, "Ledger", UUID.randomUUID(),
                AuditOutcome.SUCCESS, "NONE", UUID.randomUUID(), "trace", "request",
                null, null, Map.of(), null)))
                .isInstanceOf(DataAccessException.class);
    }
}
