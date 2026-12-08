package com.stockastic.identity.config;

import java.time.Duration;
import java.util.List;
import java.util.Map;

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
        List<String> allowedCallers,
        Map<String, String> clientSecrets) {

    public InternalServiceAuthenticationProperties {
        tokenTtl = tokenTtl == null ? Duration.ofSeconds(60) : tokenTtl;
        allowedCallers = allowedCallers == null ? List.of() : List.copyOf(allowedCallers);
        clientSecrets = clientSecrets == null ? Map.of() : Map.copyOf(clientSecrets);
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

    @AssertTrue(message = "Internal authentication requires client secrets for every configured caller when enabled")
    public boolean hasClientSecretsForConfiguredCallers() {
        return !enabled
                || !allowedCallers.isEmpty()
                && allowedCallers.stream().allMatch(caller -> hasText(clientSecrets.get(caller)));
    }

    public boolean isCallerAllowed(String caller) {
        return caller != null && allowedCallers.contains(caller);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
