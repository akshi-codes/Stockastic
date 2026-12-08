package com.stockastic.tradingservice.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "stockastic.security")
public record SecurityProperties(
        boolean gatewayOnly,
        @Valid Jwt jwt,
        @Valid Gateway gateway) {

    public record Jwt(
            boolean enabled,
            String issuerUri,
            String jwkSetUri,
            String audience) {

        public Jwt {
            if (enabled && !hasText(issuerUri) && !hasText(jwkSetUri)) {
                throw new IllegalArgumentException(
                        "JWT_ENABLED=true requires JWT_ISSUER_URI or JWT_JWK_SET_URI");
            }
            if (enabled && !hasText(audience)) {
                throw new IllegalArgumentException(
                        "JWT_ENABLED=true requires JWT_AUDIENCE");
            }
        }

        private static boolean hasText(String value) {
            return value != null && !value.isBlank();
        }
    }

    public record Gateway(
            @NotBlank String headerName,
            String token,
            @NotBlank String serviceName,
            @NotBlank String markerHeader) {
    }

}
