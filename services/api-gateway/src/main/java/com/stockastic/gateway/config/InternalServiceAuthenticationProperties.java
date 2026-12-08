package com.stockastic.gateway.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration used by the Gateway to obtain its signed service credential. */
@ConfigurationProperties(prefix = "stockastic.security.internal")
public record InternalServiceAuthenticationProperties(
        boolean enabled,
        String headerName,
        String tokenEndpointUri,
        String clientId,
        String clientSecret,
        Duration requestTimeout,
        Duration tokenRefreshSkew) {

    public InternalServiceAuthenticationProperties {
        requestTimeout = requestTimeout == null ? Duration.ofSeconds(3) : requestTimeout;
        tokenRefreshSkew = tokenRefreshSkew == null ? Duration.ofSeconds(5) : tokenRefreshSkew;
        if (enabled) {
            if (!hasText(headerName)) {
                throw new IllegalArgumentException("INTERNAL_AUTH_HEADER must not be blank when internal auth is enabled");
            }
            if (!hasText(tokenEndpointUri)) {
                throw new IllegalArgumentException("INTERNAL_AUTH_TOKEN_ENDPOINT_URI is required when internal auth is enabled");
            }
            if (!hasText(clientId)) {
                throw new IllegalArgumentException("INTERNAL_CLIENT_ID is required when internal auth is enabled");
            }
            if (!hasText(clientSecret)) {
                throw new IllegalArgumentException("INTERNAL_CLIENT_SECRET is required when internal auth is enabled");
            }
            if (requestTimeout.isZero() || requestTimeout.isNegative()) {
                throw new IllegalArgumentException("INTERNAL_AUTH_REQUEST_TIMEOUT must be positive when internal auth is enabled");
            }
            if (tokenRefreshSkew.isNegative()) {
                throw new IllegalArgumentException("INTERNAL_AUTH_TOKEN_REFRESH_SKEW must not be negative");
            }
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
