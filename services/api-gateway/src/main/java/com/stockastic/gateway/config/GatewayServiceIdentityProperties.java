package com.stockastic.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration for the defense-in-depth Gateway proof sent to downstream services. */
@ConfigurationProperties(prefix = "gateway.service-identity")
public record GatewayServiceIdentityProperties(
        boolean enabled,
        String headerName,
        String serviceName,
        String token) {

    public GatewayServiceIdentityProperties {
        if (enabled) {
            if (!hasText(headerName)) {
                throw new IllegalArgumentException(
                        "GATEWAY_REQUEST_HEADER must not be blank when Gateway service identity is enabled");
            }
            if (!hasText(serviceName)) {
                throw new IllegalArgumentException(
                        "SERVICE_NAME must not be blank when Gateway service identity is enabled");
            }
            if (!hasText(token)) {
                throw new IllegalArgumentException(
                        "GATEWAY_REQUEST_TOKEN is required when Gateway service identity is enabled");
            }
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
