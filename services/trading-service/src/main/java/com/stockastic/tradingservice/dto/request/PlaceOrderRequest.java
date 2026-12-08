package com.stockastic.tradingservice.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = false)
public record PlaceOrderRequest(
    UUID userId,
    UUID stockId,
    String orderSide,
    String orderType,
    BigDecimal quantity,
    BigDecimal limitPrice,
    BigDecimal indicativePrice,
    BigDecimal estimatedAmount,
    BigDecimal charges,
    String marketSessionStatus,
    UUID reservationId,
    String idempotencyKey) {
}
