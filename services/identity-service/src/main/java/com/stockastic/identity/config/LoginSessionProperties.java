package com.stockastic.identity.config;

import java.time.Duration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "identity.security.login")
@Validated
public record LoginSessionProperties(
        @NotBlank String refreshCookieName,
        @NotBlank String refreshCookiePath,
        boolean secureCookie,
        @NotNull Duration refreshTokenTtl,
        @NotNull Duration failedAttemptWindow,
        @Positive int maxFailedAttempts) {
}
