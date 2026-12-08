package com.stockastic.marketdata.audit;

import org.junit.jupiter.api.Test;
import com.stockastic.marketdata.TestMarketDataProperties;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuditEventServiceTest {
    @Test
    void buildsUniformEnvelopeAndPersistsRedactedEvent() {
        var repository = mock(AuditLogRepository.class);
        var repositoryProvider = mock(org.springframework.beans.factory.ObjectProvider.class);
        when(repositoryProvider.getIfAvailable()).thenReturn(repository);
        var context = mock(AuditRequestContext.class);
        var redactor = new AuditRedactor();
        UUID correlation = UUID.randomUUID();
        when(context.correlationId()).thenReturn(correlation);
        when(context.traceId()).thenReturn("trace-1");
        when(context.requestId()).thenReturn("request-1");
        when(context.actorType()).thenReturn(AuditActorType.ADMIN);
        when(context.actorId()).thenReturn(UUID.randomUUID());
        when(repository.save(any(AuditLogEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var saved = new AuditEventService(repositoryProvider, redactor, context, TestMarketDataProperties.configured()).append(
                MarketDataAuditAction.STOCK_CREATED, "Stock", UUID.randomUUID(), AuditOutcome.SUCCESS, "NONE",
                Map.of("status", "PENDING", "password", "secret"), Map.of("status", "ACTIVE"),
                Map.of("operation", "stock-create", "token", "secret"));

        assertThat(saved.getServiceName()).isEqualTo("market-data-service");
        assertThat(saved.getSchemaVersion()).isEqualTo(1);
        assertThat(saved.getCorrelationId()).isEqualTo(correlation);
        assertThat(saved.getAfterData()).containsEntry("status", "ACTIVE");
        assertThat(saved.getMetadata()).doesNotContainKey("token");
        verify(repository).save(any(AuditLogEntity.class));
    }
}
