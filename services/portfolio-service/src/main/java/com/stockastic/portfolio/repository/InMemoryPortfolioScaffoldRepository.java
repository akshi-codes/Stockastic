package com.stockastic.portfolio.repository;

import com.stockastic.portfolio.entity.PortfolioScaffoldEntity;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory scaffold repository used by the local profile.
 */
@Repository
@Profile("local")
public class InMemoryPortfolioScaffoldRepository implements PortfolioScaffoldRepository {

    private final Map<UUID, PortfolioScaffoldEntity> records = new ConcurrentHashMap<>();

    /**
     * Stores or replaces a scaffold entity in memory.
     */
    @Override
    public PortfolioScaffoldEntity save(PortfolioScaffoldEntity entity) {
        records.put(entity.getId(), entity);
        return entity;
    }

    /**
     * Retrieves a scaffold entity from memory.
     */
    @Override
    public Optional<PortfolioScaffoldEntity> findById(UUID id) {
        return Optional.ofNullable(records.get(id));
    }
}
