package com.stockastic.gateway.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gateway.cors")
public record CorsProperties(
        String allowedOrigins,
        String allowedMethods,
        String allowedHeaders,
        boolean allowCredentials) {

    public List<String> origins() {
        return csv(allowedOrigins);
    }

    public List<String> methods() {
        return csv(allowedMethods);
    }

    public List<String> headers() {
        return csv(allowedHeaders);
    }

    public boolean isAllowed(String origin) {
        return origins().contains(origin);
    }

    private List<String> csv(String value) {
        return Arrays.stream((value == null ? "" : value).split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }
}
