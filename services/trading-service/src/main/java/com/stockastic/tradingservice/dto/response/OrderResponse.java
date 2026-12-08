package com.stockastic.tradingservice.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrderResponse(UUID orderId,
                            UUID userId,
                            UUID stockId,
                            String orderSide,
                            String orderType,
                            BigDecimal quantity,
                            BigDecimal limitPrice,
                            BigDecimal indicativePrice,
                            BigDecimal estimatedAmount,
                            BigDecimal charges,
                            String orderStatus,
                            String marketSessionStatus,
                            UUID reservationId,
                            String idempotencyKey,
                            String rejectionReason,
                            Instant placedAt,
                            Instant executedAt,
                            Instant updatedAt) {
}
