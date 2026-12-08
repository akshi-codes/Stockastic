package com.stockastic.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "gateway.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        int requests,
        int windowSeconds,
        long maxClientEntries) {

    public RateLimitProperties {
        if (requests < 1) {
            throw new IllegalArgumentException("gateway.rate-limit.requests must be positive");
        }
        if (windowSeconds < 1) {
            throw new IllegalArgumentException("gateway.rate-limit.window-seconds must be positive");
        }
        if (maxClientEntries < 1) {
            throw new IllegalArgumentException("gateway.rate-limit.max-client-entries must be positive");
        }
    }
}
