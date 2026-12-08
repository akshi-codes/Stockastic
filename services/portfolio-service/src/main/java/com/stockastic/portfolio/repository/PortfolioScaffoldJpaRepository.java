package com.stockastic.portfolio.repository;

import com.stockastic.portfolio.entity.PortfolioScaffoldEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * Spring Data repository for scaffold entity persistence.
 */
interface PortfolioScaffoldJpaRepository extends JpaRepository<PortfolioScaffoldEntity, UUID> {
}
