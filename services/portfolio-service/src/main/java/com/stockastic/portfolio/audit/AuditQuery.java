package com.stockastic.portfolio.audit;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.UUID;


/**
 * Represents a query for audit events with various filtering and pagination options.
 * @param fromTime            the start time for the query range
 * @param toTime              the end time for the query range
 * @param correlationId       the correlation identifier for tracing requests
 * @param entityType          the type of entity to filter by
 * @param entityId            the unique identifier of the entity to filter by
 * @param actorId             the unique identifier of the actor to filter by
 * @param reasonCode          the reason code to filter by
 * @param page                the page number for pagination
 * @param size                the page size for pagination
 */
public record AuditQuery(
        Instant fromTime,
        Instant toTime,
        UUID correlationId,
        String entityType,
        UUID entityId,
        UUID actorId,
        String reasonCode,
        int page,
        int size) {


    public AuditQuery {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Audit queries must be page 0+ with size 1-100");
        }
        if (fromTime != null && toTime != null && !fromTime.isBefore(toTime)) {
            throw new IllegalArgumentException("fromTime must be before toTime");
        }
    }

    public Pageable pageable() {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "occurredAt", "auditId"));
    }
}
