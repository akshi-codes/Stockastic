package com.stockastic.portfolio.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

import com.stockastic.portfolio.PortfolioServiceApplication;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ExternalConfigurationValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void validConfigurationAcceptsSafeServiceAndIntegrationDefaults() {
        assertThat(messages(new ServiceProperties("portfolio-service", "Portfolio Service", 8084,
                "portfolio", "Portfolio scaffold"))).isEmpty();
        assertThat(messages(new DatabaseProperties("jdbc:postgresql://localhost:5432/stockastic",
                "admin", "configured"))).isEmpty();
        assertThat(messages(new JwtAuthenticationProperties(false, "", "", ""))).isEmpty();
        assertThat(messages(new JwtAuthenticationProperties(true, "https://issuer.example",
                "https://issuer.example/.well-known/jwks.json", "stockastic")))
                .isEmpty();
        assertThat(messages(new InternalServiceAuthenticationProperties(false, "X-Internal-Service-Token", "", "",
                "stockastic", "portfolio-service", Duration.ofSeconds(60), List.of("trading-service"))))
                .isEmpty();
        assertThat(messages(new InternalServiceAuthenticationProperties(true, "X-Internal-Service-Token",
                "https://internal-issuer.example", "https://internal-issuer.example/jwks",
                "stockastic", "portfolio-service", Duration.ofSeconds(60), List.of("trading-service"))))
                .isEmpty();
        assertThat(messages(new CorsProperties("http://localhost:5173", "GET,POST", "Authorization")))
                .isEmpty();
        assertThat(messages(new GatewayAccessProperties(false, "X-Gateway-Request", "", "api-gateway"))).isEmpty();
        assertThat(messages(new ServiceDiscoveryProperties(false, false,
                "http://localhost:8761/eureka/", "portfolio-service:8084", true, 30, 10)))
                .isEmpty();
    }

    @Test
    void invalidConfigurationIsRejected() {
        assertThat(messages(new ServiceProperties("Portfolio Service", "", 70000,
                "Portfolio", "")))
                .contains("SERVICE_NAME must be kebab-case", "SERVICE_DISPLAY_NAME must not be blank",
                        "SERVICE_PORT must be a valid TCP port", "OWNED_SCHEMA must be exactly portfolio",
                        "SERVICE_RESPONSIBILITIES must not be blank");
        assertThat(messages(new ServiceProperties("portfolio-service", "Portfolio Service", 8084,
                "identity", "Portfolio scaffold")))
                .containsExactly("OWNED_SCHEMA must be exactly portfolio");
        assertThat(messages(new CorsProperties("*", "", "")))
                .contains("CORS_ALLOWED_ORIGINS must contain explicit origins and not '*'");
        assertThat(messages(new ServiceDiscoveryProperties(true, true, "", "", true, 0, -1)))
                .contains("EUREKA_SERVER_URL must not be blank", "EUREKA_INSTANCE_ID must not be blank",
                        "EUREKA_REGISTRY_FETCH_INTERVAL_SECONDS must be positive",
                        "EUREKA_INITIAL_REPLICATION_INTERVAL_SECONDS must be positive");
    }

    @Test
    void enabledSecuritySettingsRequireExternalValues() {
        assertThat(messages(new JwtAuthenticationProperties(true, "", "", "")))
                .contains("JWT_ENABLED=true requires JWT_ISSUER_URI or JWT_JWK_SET_URI",
                        "JWT_ENABLED=true requires JWT_AUDIENCE");
        assertThat(messages(new InternalServiceAuthenticationProperties(true, "X-Internal-Service-Token", "", "",
                "", "portfolio-service", Duration.ofSeconds(60), List.of("trading-service"))))
                .contains("Internal authentication requires issuer, JWK source, and audience when enabled");
        assertThat(messages(new DatabaseProperties("", "", "")))
                .contains("DB_URL is required when the database profile is active",
                        "DB_USERNAME is required when the database profile is active",
                        "DB_PASSWORD is required when the database profile is active");
    }

    @Test
    void databaseProfileFailsStartupWithoutDatabaseValues() {
        new ApplicationContextRunner()
                .withUserConfiguration(PortfolioServiceApplication.class)
                .withPropertyValues(
                        "spring.profiles.active=database",
                        "spring.cloud.discovery.enabled=false",
                        "eureka.client.enabled=false",
                        "DB_URL=",
                        "DB_USERNAME=",
                        "DB_PASSWORD=")
                .run(context -> assertThat(context.getStartupFailure()).isNotNull());
    }

    private Set<String> messages(Object properties) {
        return validator.validate(properties).stream()
                .map(violation -> violation.getMessage())
                .collect(Collectors.toSet());
    }
}
