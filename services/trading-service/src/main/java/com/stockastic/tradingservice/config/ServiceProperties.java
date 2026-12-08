package com.stockastic.tradingservice.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "stockastic.service")
public record ServiceProperties(
        @NotBlank String displayName,
        @NotBlank String ownedSchema,
        @NotBlank String responsibilities,
        @NotBlank String apiVersion,
        @Min(1) int port) {
}
