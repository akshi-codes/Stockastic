package com.stockastic.portfolio.config;

import jakarta.validation.constraints.AssertTrue;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.security.jwt")
@Validated
public record JwtAuthenticationProperties(
        boolean enabled,
        String issuerUri,
        String jwkSetUri,
        String audience) {

    @AssertTrue(message = "JWT_ENABLED=true requires JWT_ISSUER_URI or JWT_JWK_SET_URI")
    public boolean isIssuerConfiguredWhenEnabled() {
        return !enabled || hasText(issuerUri) || hasText(jwkSetUri);
    }

    @AssertTrue(message = "JWT_ENABLED=true requires JWT_ISSUER_URI or JWT_JWK_SET_URI")
    public boolean isJwkSetConfiguredWhenEnabled() {
        return !enabled || hasText(issuerUri) || hasText(jwkSetUri);
    }

    @AssertTrue(message = "JWT_ENABLED=true requires JWT_AUDIENCE")
    public boolean isAudienceConfiguredWhenEnabled() {
        return !enabled || hasText(audience);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
