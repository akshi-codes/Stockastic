package com.stockastic.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "security.jwt")
public record JwtProperties(
        boolean enabled,
        String issuerUri,
        String jwkSetUri,
        String audience) {

    public JwtProperties {
        if (enabled) {
            if (!hasText(issuerUri) && !hasText(jwkSetUri)) {
                throw new IllegalArgumentException(
                        "JWT_ENABLED=true requires JWT_ISSUER_URI or JWT_JWK_SET_URI");
            }
            if (!hasText(audience)) {
                throw new IllegalArgumentException("JWT_ENABLED=true requires JWT_AUDIENCE");
            }
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
