package com.stockastic.tradingservice.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "stockastic.cache")
public record TradingCacheProperties(
        @NotBlank String readModelName,
        @Min(1) long maximumSize,
        @NotNull Duration ttl,
        boolean recordStats) {

    public TradingCacheProperties {
        if (ttl != null && (ttl.isZero() || ttl.isNegative())) {
            throw new IllegalArgumentException("stockastic.cache.ttl must be positive");
        }
    }
}
