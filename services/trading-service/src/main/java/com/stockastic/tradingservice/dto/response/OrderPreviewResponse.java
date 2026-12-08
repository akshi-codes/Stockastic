package com.stockastic.tradingservice.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Side-effect-free order preview response using the placement order identity names. */
public record OrderPreviewResponse(
        UUID stockId,
        String symbol,
        String orderSide,
        String orderType,
        BigDecimal quantity,
        String currency,
        BigDecimal indicativePrice,
        BigDecimal estimatedAmount,
        BigDecimal charges,
        BigDecimal totalDebitOrCredit,
        BigDecimal availableBalance,
        String marketSessionStatus,
        List<String> warnings,
        Instant quotedAtUtc) {

    public OrderPreviewResponse {
        warnings = warnings == null ? List.of() : List.copyOf(warnings);
    }
}
