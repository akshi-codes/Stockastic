package com.stockastic.identity.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "security.gateway")
@Validated
public record GatewayAccessProperties(
        boolean onlyEnabled,
        @NotBlank(message = "GATEWAY_REQUEST_HEADER must not be blank")
        String headerName,
        String requiredValue) {

    @AssertTrue(message = "Gateway token is required when gateway-only mode is enabled")
    public boolean isTokenConfiguredWhenEnabled() {
        return !onlyEnabled || (requiredValue != null && !requiredValue.isBlank());
    }
}
