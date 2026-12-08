package com.stockastic.portfolio.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;


/**
 * Represents a portfolio account entity.
 * Contains details such as the account ID, user ID, idempotency key, status, and timestamps.
 * Provides a JPA entity mapping for the portfolio_account table in the portfolio schema.
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 */
@Entity
@Table(name = "portfolio_account", schema = "portfolio")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PortfolioAccountEntity {

    @Id
    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "idempotency_key", nullable = false, unique = true)
    private UUID idempotencyKey;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at_utc", nullable = false)
    private Instant createdAtUtc;

    @Column(name = "updated_at_utc", nullable = false)
    private Instant updatedAtUtc;
}
