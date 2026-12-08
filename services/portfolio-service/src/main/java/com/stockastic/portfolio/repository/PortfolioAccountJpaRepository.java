package com.stockastic.portfolio.repository;

import com.stockastic.portfolio.entity.PortfolioAccountEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data repository for portfolio account persistence.
 */
public interface PortfolioAccountJpaRepository extends JpaRepository<PortfolioAccountEntity, UUID> {

    /**
     * Finds the account owned by a user.
     */
    Optional<PortfolioAccountEntity> findByUserId(UUID userId);

    /**
     * Finds the account associated with an idempotency key.
     */
    Optional<PortfolioAccountEntity> findByIdempotencyKey(UUID idempotencyKey);
}
