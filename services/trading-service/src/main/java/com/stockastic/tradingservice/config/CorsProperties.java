package com.stockastic.tradingservice.config;

import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
@ConfigurationProperties(prefix = "stockastic.cors")
public record CorsProperties(
        @NotEmpty List<String> allowedOrigins,
        @NotEmpty List<String> allowedMethods,
        @NotEmpty List<String> allowedHeaders,
        @NotEmpty List<String> exposedHeaders,
        boolean allowCredentials) {

    public CorsProperties {
        requireNoBlank("stockastic.cors.allowed-origins", allowedOrigins);
        requireNoBlank("stockastic.cors.allowed-methods", allowedMethods);
        requireNoBlank("stockastic.cors.allowed-headers", allowedHeaders);
        requireNoBlank("stockastic.cors.exposed-headers", exposedHeaders);
    }

    private static void requireNoBlank(String propertyName, List<String> values) {
        if (values != null && values.stream().anyMatch(value -> value == null || value.isBlank())) {
            throw new IllegalArgumentException(propertyName + " must not contain blank entries");
        }
    }
}
