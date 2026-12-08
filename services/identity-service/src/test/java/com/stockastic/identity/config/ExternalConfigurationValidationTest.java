package com.stockastic.identity.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import com.stockastic.identity.IdentityServiceApplication;

class ExternalConfigurationValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void disabledOptionalSecuritySettingsAllowSafeLocalDefaults() {
        assertThat(messages(new GatewayAccessProperties(false, "X-Gateway-Request", ""))).isEmpty();
        assertThat(messages(new InternalServiceAuthenticationProperties(false, "X-Internal-Service-Token", "", "",
                "stockastic", "identity-service", Duration.ofSeconds(60), List.of("trading-service"), Map.of())))
                .isEmpty();
        assertThat(messages(new LoginSessionProperties("refresh", "/api/v1/identity/auth", true,
                Duration.ofDays(30), Duration.ofMinutes(15), 5))).isEmpty();
        assertThat(messages(new JwtAuthenticationProperties(false, "", "", ""))).isEmpty();
    }

    @Test
    void enabledSecuritySettingsRequireExternalKeyMaterial() {
        assertThat(messages(new GatewayAccessProperties(true, "X-Gateway-Request", "")))
                .contains("Gateway token is required when gateway-only mode is enabled");
        assertThat(messages(new InternalServiceAuthenticationProperties(true, "X-Internal-Service-Token", "", "",
                "", "identity-service", Duration.ofSeconds(60), List.of("trading-service"), Map.of())))
                .contains("Internal authentication requires issuer, JWK source, and audience when enabled");
        assertThat(messages(new JwtAuthenticationProperties(true, "", "", "")))
                .contains(
                        "JWT_ENABLED=true requires JWT_ISSUER_URI or JWT_JWK_SET_URI",
                        "JWT_ENABLED=true requires JWT_AUDIENCE");
        assertThat(messages(new JwtIssuerProperties(true, "http://identity.example", "stockastic",
                Duration.ofSeconds(900), "", false))).isEmpty();
    }

    @Test
    void corsRejectsWildcardOriginsWhenCredentialsAreAllowed() {
        assertThat(messages(new CorsProperties("*", "GET", "Authorization")))
                .contains("CORS_ALLOWED_ORIGINS must contain explicit origins and not '*'");
    }

    @Test
    void databaseSettingsRequireExternalCredentials() {
        assertThat(messages(new DatabaseProperties("", "", "")))
                .contains(
                        "DB_URL is required when the database profile is active",
                        "DB_USERNAME is required when the database profile is active",
                        "DB_PASSWORD is required when the database profile is active");
    }

    @Test
    void identityServiceCannotBeConfiguredToOwnAnotherSchema() {
        assertThat(messages(new ServiceProperties(
                "identity-service",
                "Identity Service",
                8081,
                "market_data",
                "User identity")))
                .contains("Identity service must own only the identity schema");
    }

    @Test
    void databaseProfileFailsWithoutRequiredDatabaseSettings() {
        new ApplicationContextRunner()
                .withUserConfiguration(IdentityServiceApplication.class)
                .withPropertyValues(
                        "spring.profiles.active=database",
                        "spring.cloud.discovery.enabled=false",
                        "eureka.client.enabled=false",
                        "logging.structured.format.console=logstash")
                .run(context -> assertThat(context.getStartupFailure()).isNotNull());
    }

    private Set<String> messages(Object properties) {
        return validator.validate(properties).stream()
                .map(violation -> violation.getMessage())
                .collect(Collectors.toSet());
    }
}
