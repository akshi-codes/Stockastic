package com.stockastic.marketdata.delivery;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MarketDataOutboxRepository extends JpaRepository<MarketDataOutboxRecord, UUID> {
    List<MarketDataOutboxRecord> findByDeliveryStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtUtcAsc(
            ProducerOutboxStatus status, OffsetDateTime now, Pageable pageable);

    Optional<MarketDataOutboxRecord> findByEventId(UUID eventId);
}
