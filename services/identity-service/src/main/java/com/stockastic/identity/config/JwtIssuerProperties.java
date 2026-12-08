package com.stockastic.identity.config;

import java.time.Duration;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "security.jwt")
@Validated
public record JwtIssuerProperties(
        boolean enabled,
        @NotBlank String issuer,
        @NotBlank String audience,
        Duration accessTokenTtl,
        String signingJwk,
        boolean allowEphemeralSigning) { }
