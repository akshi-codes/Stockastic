package com.stockastic.marketdata.delivery;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Producer-owned finalized-candle delivery intent in the Market Data schema. */
@Entity
@Table(name = "MARKET_PRICE_OUTBOX", schema = "market_data")
@Getter
@NoArgsConstructor
public class MarketDataOutboxRecord {
    public static final String FINALIZED_CANDLE_EVENT = "MARKET_5M_CANDLE_CLOSED";

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;
    @Column(name = "schema_version", nullable = false, updatable = false)
    private int schemaVersion;
    @Column(name = "event_type", nullable = false, updatable = false, length = 100)
    private String eventType;
    @Column(name = "source", nullable = false, updatable = false, length = 100)
    private String source;
    /** Null until a separately approved consumer mapping supplies a destination. */
    @Column(name = "destination", length = 100)
    private String destination;
    @Column(name = "aggregate_type", nullable = false, updatable = false, length = 100)
    private String aggregateType;
    @Column(name = "aggregate_id", nullable = false, updatable = false)
    private UUID aggregateId;
    @Column(name = "occurred_at_utc", nullable = false, updatable = false)
    private OffsetDateTime occurredAtUtc;
    @Column(name = "correlation_id", nullable = false, updatable = false)
    private UUID correlationId;
    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 32)
    private ProducerOutboxStatus deliveryStatus;
    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;
    @Column(name = "next_attempt_at", nullable = false)
    private OffsetDateTime nextAttemptAt;
    @Column(name = "last_error_class", length = 32)
    private String lastErrorClass;
    @Column(name = "last_error_safe_summary", length = 500)
    private String lastErrorSafeSummary;
    @Column(name = "replay_count", nullable = false)
    private int replayCount;
    @Column(name = "replayed_by", length = 100)
    private String replayedBy;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private JsonNode payload;
    @Column(name = "created_at_utc", nullable = false, updatable = false)
    private OffsetDateTime createdAtUtc;
    @Column(name = "updated_at_utc", nullable = false)
    private OffsetDateTime updatedAtUtc;
    @Version
    @Column(name = "record_version", nullable = false)
    private long recordVersion;

    public MarketDataOutboxRecord(UUID eventId, UUID aggregateId, UUID correlationId,
                                  OffsetDateTime occurredAtUtc, JsonNode payload) {
        if (eventId == null || aggregateId == null || correlationId == null || occurredAtUtc == null || payload == null) {
            throw new IllegalArgumentException("Finalized candle outbox record is missing a required field");
        }
        this.eventId = eventId;
        this.schemaVersion = 1;
        this.eventType = FINALIZED_CANDLE_EVENT;
        this.source = "market-data-service";
        this.aggregateType = "MARKET_5M_CANDLE";
        this.aggregateId = aggregateId;
        this.occurredAtUtc = occurredAtUtc;
        this.correlationId = correlationId;
        this.deliveryStatus = ProducerOutboxStatus.PENDING;
        this.nextAttemptAt = occurredAtUtc;
        this.payload = payload;
    }

    public void claim(OffsetDateTime now) {
        if (deliveryStatus != ProducerOutboxStatus.PENDING || now.isBefore(nextAttemptAt)) {
            throw new IllegalStateException("Outbox record is not eligible for claim");
        }
        deliveryStatus = ProducerOutboxStatus.CLAIMED;
    }

    public void recordAttempt(DeliveryFailureClassifier.Classification classification,
                              String safeSummary, OffsetDateTime now) {
        attemptCount++;
        lastErrorClass = classification.name();
        lastErrorSafeSummary = safeSummary == null ? null : safeSummary.substring(0, Math.min(500, safeSummary.length()));
        if (classification == DeliveryFailureClassifier.Classification.SUCCESS) {
            deliveryStatus = ProducerOutboxStatus.DELIVERED;
        } else if (classification == DeliveryFailureClassifier.Classification.BUSINESS
                || classification == DeliveryFailureClassifier.Classification.EXPIRED
                || attemptCount >= DeliveryPolicyV1.MAX_ATTEMPTS) {
            deliveryStatus = ProducerOutboxStatus.FAILED;
        } else {
            deliveryStatus = ProducerOutboxStatus.PENDING;
            nextAttemptAt = now.plus(DeliveryPolicyV1.backoffAfterAttempt(attemptCount));
        }
    }

    public void replay(String operator, OffsetDateTime now) {
        if (!DeliveryPolicyV1.canReplay(replayCount)) {
            throw new IllegalStateException("Replay limit has been exhausted");
        }
        replayCount++;
        replayedBy = operator;
        deliveryStatus = ProducerOutboxStatus.PENDING;
        nextAttemptAt = now;
    }

    @PrePersist
    void initializeTimestamps() {
        OffsetDateTime now = OffsetDateTime.now();
        if (createdAtUtc == null) createdAtUtc = now;
        if (updatedAtUtc == null) updatedAtUtc = now;
    }

    @PreUpdate
    void touchTimestamp() {
        updatedAtUtc = OffsetDateTime.now();
    }
}
