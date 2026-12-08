package com.stockastic.marketdata.delivery;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Opt-in producer worker. It never chooses a consumer: a record without an
 * explicitly approved destination remains pending until owner mapping exists.
 */
@Service
@Profile("database")
@ConditionalOnProperty(name = "stockastic.delivery.producer-worker.enabled", havingValue = "true")
@ConditionalOnBean(DeliveryTransport.class)
@RequiredArgsConstructor
public class MarketDataProducerOutboxWorker {
    private final MarketDataOutboxRepository repository;
    private final DeliveryTransport transport;
    private final DeliveryWorkerOperations operations;
    private final ObjectProvider<DeliveryWorkerMetrics> metrics;

    @Transactional
    public int deliverDue(OffsetDateTime now, OffsetDateTime deadlineAt) {
        List<MarketDataOutboxRecord> records = repository
                .findByDeliveryStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtUtcAsc(
                        ProducerOutboxStatus.PENDING, now, PageRequest.of(0, DeliveryPolicyV1.MAX_INSPECTION_PAGE_SIZE));
        int delivered = 0;
        for (MarketDataOutboxRecord record : records) {
            if (record.getDestination() == null || record.getDestination().isBlank()) {
                operations.increment("pending");
                metrics.ifAvailable(metric -> metric.record("pending"));
                continue;
            }
            if (!DeliveryPolicyV1.canAttempt(record.getAttemptCount(), now.toInstant(), deadlineAt.toInstant())) {
                operations.increment("exhausted");
                metrics.ifAvailable(metric -> metric.record("exhausted"));
                continue;
            }
            record.claim(now);
            operations.increment("claimed");
            metrics.ifAvailable(metric -> metric.record("claimed"));
            try {
                DeliveryAcknowledgementV1 acknowledgement = transport.deliver(toEnvelope(record), deadlineAt);
                if (acknowledgement == null
                        || !record.getEventId().equals(acknowledgement.eventId())
                        || record.getSchemaVersion() != acknowledgement.schemaVersion()
                        || !record.getCorrelationId().equals(acknowledgement.correlationId())) {
                    throw new DeliveryTransportException(400, false, "Acknowledgement identity did not match the delivery.");
                }
                record.recordAttempt(DeliveryFailureClassifier.Classification.SUCCESS, null, now);
                repository.save(record);
                operations.increment("delivered");
                delivered++;
            } catch (DeliveryTransportException exception) {
                DeliveryFailureClassifier.Classification classification = DeliveryFailureClassifier.classify(
                        exception.statusCode(), exception.timeout(), !now.isBefore(deadlineAt));
                record.recordAttempt(classification, operations.safeSummary(exception.getMessage()), now);
                repository.save(record);
                operations.increment(classification == DeliveryFailureClassifier.Classification.TRANSIENT
                        ? "retrying" : "failed");
                metrics.ifAvailable(metric -> metric.record("failureCounter"));
                if (classification == DeliveryFailureClassifier.Classification.TRANSIENT) {
                    metrics.ifAvailable(metric -> metric.record("retryCount"));
                }
                metrics.ifAvailable(metric -> metric.record(classification == DeliveryFailureClassifier.Classification.TRANSIENT
                        ? "retrying" : "failed"));
            }
        }
        return delivered;
    }

    private DeliveryEnvelopeV1 toEnvelope(MarketDataOutboxRecord record) {
        return new DeliveryEnvelopeV1(
                1,
                record.getEventId(),
                record.getEventType(),
                record.getSource(),
                record.getDestination(),
                record.getSchemaVersion(),
                record.getOccurredAtUtc(),
                record.getCorrelationId(),
                record.getDeliveryStatus().name(),
                record.getAttemptCount() + 1,
                DeliveryPolicyV1.MAX_ATTEMPTS,
                record.getPayload());
    }
}
