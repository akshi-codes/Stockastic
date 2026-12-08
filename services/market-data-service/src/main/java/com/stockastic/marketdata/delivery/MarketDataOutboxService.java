package com.stockastic.marketdata.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import com.stockastic.marketdata.audit.AuditEventService;
import com.stockastic.marketdata.audit.AuditOutcome;
import com.stockastic.marketdata.audit.MarketDataAuditAction;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.annotation.Profile;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import org.springframework.beans.factory.ObjectProvider;

/** Owner-local producer outbox operations; no consumer endpoint is created here. */
@Service
@Profile("database")
@RequiredArgsConstructor
public class MarketDataOutboxService {
    private final MarketDataOutboxRepository repository;
    private final ObjectProvider<AuditEventService> auditEventService;

    /** Call from the same transaction as the finalized candle persistence. */
    @Transactional
    public MarketDataOutboxRecord enqueueFinalizedCandle(UUID eventId, UUID candleId, UUID correlationId,
                                                         OffsetDateTime occurredAtUtc, JsonNode payload) {
        return repository.save(new MarketDataOutboxRecord(eventId, candleId, correlationId, occurredAtUtc, payload));
    }

    @Transactional(readOnly = true)
    public List<MarketDataOutboxRecord> inspect(int requestedPageSize, OffsetDateTime now) {
        int pageSize = DeliveryPolicyV1.boundedPageSize(requestedPageSize);
        return repository.findByDeliveryStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtUtcAsc(
                ProducerOutboxStatus.FAILED, now, PageRequest.of(0, pageSize));
    }

    @Transactional
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN', 'ROLE_REVIEWER', 'SCOPE_ADMIN', 'SCOPE_REVIEWER')")
    public MarketDataOutboxRecord replay(UUID eventId, String operator, OffsetDateTime now) {
        if (operator == null || operator.isBlank()) {
            throw new IllegalArgumentException("Authorized replay requires an operator identity");
        }
        MarketDataOutboxRecord record = repository.findByEventId(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Outbox event was not found"));
        record.replay(operator, now);
        MarketDataOutboxRecord saved = repository.save(record);
        AuditEventService audit = auditEventService.getIfAvailable();
        if (audit != null) {
            audit.append(MarketDataAuditAction.DELIVERY_REPLAYED, "MarketDataOutbox", eventId,
                    AuditOutcome.SUCCESS, "NONE", null, null,
                    Map.of("actor", operator, "target", eventId.toString(), "schemaVersion", 1,
                            "replayCount", saved.getReplayCount()));
        }
        return saved;
    }

    @Transactional
    public MarketDataOutboxRecord attempt(UUID eventId, DeliveryFailureClassifier.Classification classification,
                                          String safeSummary, OffsetDateTime now) {
        MarketDataOutboxRecord record = repository.findByEventId(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Outbox event was not found"));
        record.recordAttempt(classification, safeSummary, now);
        MarketDataOutboxRecord saved = repository.save(record);
        AuditEventService audit = auditEventService.getIfAvailable();
        if (audit != null) {
            audit.append(MarketDataAuditAction.DELIVERY_ATTEMPTED, "MarketDataOutbox", eventId,
                    classification == DeliveryFailureClassifier.Classification.SUCCESS
                            ? AuditOutcome.SUCCESS : AuditOutcome.FAILURE,
                    classification.name(), null, null,
                    Map.of("target", eventId.toString(), "schemaVersion", saved.getSchemaVersion(),
                            "attempt", saved.getAttemptCount()));
        }
        return saved;
    }
}
