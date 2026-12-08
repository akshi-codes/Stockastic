package com.stockastic.portfolio.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Persistence placeholder only. No migration or table is created by this scaffold.
 */
@Entity
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PortfolioScaffoldEntity {

    @Id
    private UUID id;
    private String reference;
    private Instant createdAtUtc;
}
