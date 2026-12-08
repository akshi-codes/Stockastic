package com.stockastic.tradingservice.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Read-only order preview input. It shares the order identity names used by
 * order placement while excluding server-owned and submit-only fields.
 */
@JsonIgnoreProperties(ignoreUnknown = false)
public record OrderPreviewRequest(
        @NotNull UUID stockId,
        @NotBlank
        @Size(max = 10)
        @Pattern(regexp = "(?i)BUY|SELL", message = "Order side must be BUY or SELL")
        String orderSide,
        @NotBlank @Size(max = 10) String orderType,
        @NotNull @Positive BigDecimal quantity,
        @DecimalMin(value = "0.01") BigDecimal limitPrice) {
}
