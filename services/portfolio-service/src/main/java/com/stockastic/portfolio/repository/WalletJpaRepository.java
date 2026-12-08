package com.stockastic.portfolio.repository;

import com.stockastic.portfolio.entity.WalletEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data repository for wallet persistence.
 */
public interface WalletJpaRepository extends JpaRepository<WalletEntity, UUID> {

    /**
     * Finds the wallet associated with a portfolio account.
     */
    Optional<WalletEntity> findByAccountId(UUID accountId);
}
