package com.stockastic.marketdata.audit;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.TestMarketDataProperties;
import com.stockastic.marketdata.importer.result.*;
import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class StockImportAuditRedactionTest {
    @Test void keepsSafeImportMetadataAndDropsPayloadsAndSecrets() {
        AuditRedactor redactor = new AuditRedactor();
        Map<String, Object> result = redactor.redactMetadata(Map.of(
                "source", "classpath:stock-catalog/stock-universe-200.json", "totalRows", 200,
                "successfulRows", 199, "outcome", "PARTIAL", "retryable", false,
                "rawPayload", "provider payload", "password", "db-secret", "token", "access-token"));
        assertThat(result).containsEntry("totalRows", 200).containsEntry("outcome", "PARTIAL")
                .containsEntry("redactionApplied", true)
                .doesNotContainKeys("rawPayload", "password", "token");
        assertThat(result.toString()).doesNotContain("provider payload", "db-secret", "access-token");
    }

    @Test void jobContextProducesJobActorAndStableCorrelation() {
        AuditRequestContext context = new AuditRequestContext();
        java.util.UUID correlation = java.util.UUID.randomUUID();
        context.beginJob(correlation);
        try {
            assertThat(context.actorType()).isEqualTo(AuditActorType.JOB);
            assertThat(context.correlationId()).isEqualTo(correlation);
            assertThat(context.actorId()).isNull();
        } finally { context.clearJob(); }
    }
    @Test void appendsStockImportedWithJobActorAndSafeMetadata() {
        AuditLogRepository repository = mock(AuditLogRepository.class);
        ObjectProvider<AuditLogRepository> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(repository);
        when(repository.save(any(AuditLogEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        MarketDataProperties properties = TestMarketDataProperties.configured();
        AuditRequestContext context = new AuditRequestContext();
        AuditEventService service = new AuditEventService(provider, new AuditRedactor(), context, properties);
        UUID correlation = UUID.randomUUID();
        context.beginJob(correlation);
        try {
            ImportSummary summary = new ImportSummary("classpath:catalog.json", "v1", "fingerprint",
                    OffsetDateTime.now().minusSeconds(1), OffsetDateTime.now(), 2, 1, 1, 0, 0, 1, 2,
                    "PARTIAL", correlation.toString(), "JOB", false,
                    Map.of(SafeReasonCode.IDENTITY_CONFLICT, 1), List.of("IDENTITY_CONFLICT"),
                    List.of("row=1: preserved existing values"), List.of("row=2: IDENTITY_CONFLICT"));
            AuditLogEntity saved = service.appendStockImport(summary);
            assertThat(saved.getAction()).isEqualTo("stock.imported");
            assertThat(saved.getActorType()).isEqualTo(AuditActorType.JOB);
            assertThat(saved.getCorrelationId()).isEqualTo(correlation);
            assertThat(saved.getMetadata()).containsEntry("totalRows", 2)
                    .containsEntry("conflictRows", 2)
                    .containsEntry("safeReasons", List.of("IDENTITY_CONFLICT"))
                    .containsEntry("preservationDetails", List.of("row=1: preserved existing values"))
                    .doesNotContainKeys("rawPayload", "password", "token");
        } finally { context.clearJob(); }
    }
}
