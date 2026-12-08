package com.stockastic.tradingservice.repository;

import com.stockastic.tradingservice.entity.TradeOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Repository interface for performing database operations on TradeOrder entities.
 * It inherits standard CRUD operations from JpaRepository and provides
 * a custom method to check whether an idempotency key already exists.
 */
public interface TradeOrderRepository extends JpaRepository<TradeOrder, UUID>
{
    boolean existsByIdempotencyKey(String idempotencyKey);
}
