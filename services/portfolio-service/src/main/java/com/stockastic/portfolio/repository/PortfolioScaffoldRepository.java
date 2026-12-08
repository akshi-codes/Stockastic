package com.stockastic.portfolio.repository;

import com.stockastic.portfolio.entity.PortfolioScaffoldEntity;

import java.util.Optional;
import java.util.UUID;

/**
 * Persistence boundary for the scaffold example. The local profile uses memory;
 * the future database profile uses a Spring Data JPA adapter.
 */
public interface PortfolioScaffoldRepository {

    /**
     * Persists a scaffold entity.
     */
    PortfolioScaffoldEntity save(PortfolioScaffoldEntity entity);

    /**
     * Finds a scaffold entity by its identifier.
     */
    Optional<PortfolioScaffoldEntity> findById(UUID id);
}
