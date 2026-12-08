package com.stockastic.tradingservice.config;

import java.time.Duration;
import java.util.List;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Canonical configuration for signed service-to-service authentication. */
@ConfigurationProperties(prefix = "stockastic.security.internal")
@Validated
public record InternalServiceAuthenticationProperties(
        boolean enabled,
        @NotBlank(message = "INTERNAL_AUTH_HEADER must not be blank") String headerName,
        String issuerUri,
        String jwkSetUri,
        String audience,
        @NotBlank(message = "SERVICE_NAME must not be blank") String serviceName,
        Duration tokenTtl,
        List<String> allowedCallers) {

    public InternalServiceAuthenticationProperties {
        tokenTtl = tokenTtl == null ? Duration.ofSeconds(60) : tokenTtl;
        allowedCallers = allowedCallers == null ? List.of() : List.copyOf(allowedCallers);
    }

    @AssertTrue(message = "Internal authentication requires issuer, JWK source, and audience when enabled")
    public boolean isCompleteWhenEnabled() {
        return !enabled
                || hasText(issuerUri)
                && (hasText(jwkSetUri) || hasText(issuerUri))
                && hasText(audience)
                && tokenTtl != null
                && !tokenTtl.isNegative()
                && !tokenTtl.isZero();
    }

    @AssertTrue(message = "Internal authentication requires at least one allowed caller when enabled")
    public boolean hasAllowedCallersWhenEnabled() {
        return !enabled || !allowedCallers.isEmpty();
    }

    public boolean isCallerAllowed(String caller) {
        return caller != null && allowedCallers.contains(caller);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
