package com.stockastic.tradingservice.entity;

import com.stockastic.tradingservice.config.TradingDatabaseConventions;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents a user's buy or sell order in the trading system.
 * Each order contains details such as the user, stock, order type,
 * quantity, prices, charges, status, and execution timestamps.
 */
@Entity
@Table(name = "trade_order", schema = TradingDatabaseConventions.OWNED_SCHEMA)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeOrder {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "stock_id", nullable = false)
    private UUID stockId;

    @Column(name = "order_side", nullable = false, length = 20)
    private String orderSide;

    @Column(name = "order_type", nullable = false, length = 30)
    private String orderType;

    @Column(name = "quantity", nullable = false, precision = 19, scale = 6)
    private BigDecimal quantity;

    @Column(name = "limit_price", precision = 19, scale = 6)
    private BigDecimal limitPrice;

    @Column(name = "indicative_price", precision = 19, scale = 6)
    private BigDecimal indicativePrice;

    @Column(name = "estimated_amount", precision = 19, scale = 6)
    private BigDecimal estimatedAmount;

    @Column(name = "charges", precision = 19, scale = 6)
    private BigDecimal charges;

    @Column(name = "order_status", nullable = false, length = 30)
    private String orderStatus;

    @Column(name = "market_session_status", length = 30)
    private String marketSessionStatus;

    @Column(name = "reservation_id")
    private UUID reservationId;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @CreationTimestamp
    @Column(name = "placed_at", nullable = false, updatable = false)
    private Instant placedAt;

    @Column(name = "executed_at")
    private Instant executedAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;




//    @Id
//    private UUID id;
//    private String symbol;
//    private String side;
//    private BigDecimal quantity;
//    private BigDecimal limitPrice;
//    private String status;
}
