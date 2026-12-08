package com.stockastic.portfolio.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.service")
@Validated
public record ServiceProperties(
        @NotBlank(message = "SERVICE_NAME must not be blank")
        @Pattern(regexp = "[a-z][a-z0-9-]*", message = "SERVICE_NAME must be kebab-case")
        String name,
        @NotBlank(message = "SERVICE_DISPLAY_NAME must not be blank")
        String displayName,
        @Min(value = 1, message = "SERVICE_PORT must be greater than zero")
        @Max(value = 65535, message = "SERVICE_PORT must be a valid TCP port")
        int port,
        @NotBlank(message = "OWNED_SCHEMA must not be blank")
        @Pattern(regexp = "portfolio", message = "OWNED_SCHEMA must be exactly portfolio")
        String ownedSchema,
        @NotBlank(message = "SERVICE_RESPONSIBILITIES must not be blank")
        String responsibilities) {
}
