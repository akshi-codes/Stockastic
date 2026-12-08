package com.stockastic.portfolio.repository;

import com.stockastic.portfolio.entity.PortfolioScaffoldEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Database-backed scaffold repository used outside the local profile.
 */
@Repository
@Profile("!local")
@RequiredArgsConstructor
public class JpaPortfolioScaffoldRepository implements PortfolioScaffoldRepository {

    private final PortfolioScaffoldJpaRepository delegate;

    /**
     * Persists a scaffold entity through Spring Data JPA.
     */
    @Override
    public PortfolioScaffoldEntity save(PortfolioScaffoldEntity entity) {
        return delegate.save(entity);
    }

    /**
     * Retrieves a scaffold entity through Spring Data JPA.
     */
    @Override
    public Optional<PortfolioScaffoldEntity> findById(UUID id) {
        return delegate.findById(id);
    }
}
