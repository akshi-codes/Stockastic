package com.stockastic.portfolio.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.AssertTrue;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.gateway.only")
@Validated
public record GatewayAccessProperties(
        boolean enforced,
        @NotBlank(message = "GATEWAY_REQUEST_HEADER must not be blank")
        String headerName,
        String token,
        String serviceName) {

    @AssertTrue(message = "GATEWAY_REQUEST_TOKEN is required when Gateway-only enforcement is enabled")
    public boolean isTokenConfiguredWhenEnforced() {
        return !enforced || hasText(token);
    }

    @AssertTrue(message = "GATEWAY_SERVICE_NAME is required when Gateway-only enforcement is enabled")
    public boolean isServiceNameConfiguredWhenEnforced() {
        return !enforced || hasText(serviceName);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
