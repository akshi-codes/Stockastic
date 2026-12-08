package com.stockastic.portfolio.config;

import java.util.Arrays;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.cors")
@Validated
public record CorsProperties(
        @NotBlank(message = "CORS_ALLOWED_ORIGINS must not be blank")
        String allowedOrigins,
        @NotBlank(message = "CORS_ALLOWED_METHODS must not be blank")
        String allowedMethods,
        @NotBlank(message = "CORS_ALLOWED_HEADERS must not be blank")
        String allowedHeaders) {

    @AssertTrue(message = "CORS_ALLOWED_ORIGINS must contain explicit origins and not '*'")
    public boolean isExplicitAllowListConfigured() {
        return allowedOrigins != null && !allowedOrigins.isBlank()
                && Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .noneMatch("*"::equals);
    }
}
