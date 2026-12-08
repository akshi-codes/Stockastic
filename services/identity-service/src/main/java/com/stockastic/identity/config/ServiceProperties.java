package com.stockastic.identity.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "service")
@Validated
public record ServiceProperties(
        @NotBlank(message = "SERVICE_NAME must not be blank")
        @Pattern(regexp = "[a-z][a-z0-9-]*", message = "SERVICE_NAME must be kebab-case")
        String name,
        @NotBlank(message = "SERVICE_DISPLAY_NAME must not be blank")
        String displayName,
        @Positive(message = "SERVICE_PORT must be greater than zero")
        int port,
        @NotBlank(message = "OWNED_SCHEMA must not be blank")
        @Pattern(regexp = "[a-z][a-z0-9_]*", message = "OWNED_SCHEMA must be a lowercase schema name")
        String ownedSchema,
        @NotBlank(message = "SERVICE_RESPONSIBILITIES must not be blank")
        String responsibilities) {

    @AssertTrue(message = "Identity service must own only the identity schema")
    public boolean isIdentitySchemaOwnedByThisService() {
        return "identity".equals(ownedSchema);
    }
}
