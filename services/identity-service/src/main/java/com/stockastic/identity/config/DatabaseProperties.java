package com.stockastic.identity.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;

/** Required database settings for the database profile; local mode does not create this bean. */
@ConfigurationProperties(prefix = "spring.datasource")
@Validated
@Profile("database")
public record DatabaseProperties(
        @NotBlank(message = "DB_URL is required when the database profile is active")
        String url,
        @NotBlank(message = "DB_USERNAME is required when the database profile is active")
        String username,
        @NotBlank(message = "DB_PASSWORD is required when the database profile is active")
        String password) {
}
