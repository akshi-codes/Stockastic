package com.stockastic.tradingservice.config;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class TradingConfigurationValidator implements SmartInitializingSingleton {
    private final Environment environment;
    private final SecurityProperties securityProperties;

    public TradingConfigurationValidator(Environment environment, SecurityProperties securityProperties) {
        this.environment = environment;
        this.securityProperties = securityProperties;
    }

    @Override
    public void afterSingletonsInstantiated() {
        validateOwnedSchema();
        validateDatabaseProfile();
        validateSecurity();
    }

    private void validateOwnedSchema() {
        String configuredSchema = environment.getProperty("stockastic.service.owned-schema");
        if (!TradingDatabaseConventions.OWNED_SCHEMA.equals(configuredSchema)) {
            throw new IllegalStateException("OWNED_SCHEMA must be "
                    + TradingDatabaseConventions.OWNED_SCHEMA + " for trading-service");
        }
    }

    private void validateDatabaseProfile() {
        if (!hasActiveProfile("database")) {
            return;
        }

        requireProperty("spring.datasource.url", "DB_URL");
        requireProperty("spring.datasource.username", "DB_USERNAME");
        requireProperty("spring.datasource.password", "DB_PASSWORD");
        requireProperty("stockastic.service.owned-schema", "OWNED_SCHEMA");
        requireProperty("spring.flyway.default-schema", "OWNED_SCHEMA");
        requireProperty("spring.flyway.schemas", "OWNED_SCHEMA");
        requireProperty("spring.jpa.properties.hibernate.default_schema", "OWNED_SCHEMA");

        requireOwnedSchema("spring.flyway.default-schema");
        requireOwnedSchema("spring.flyway.schemas");
        requireOwnedSchema("spring.jpa.properties.hibernate.default_schema");

        if (!environment.getProperty("spring.flyway.enabled", Boolean.class, false)) {
            throw new IllegalStateException("FLYWAY_ENABLED must be true when the database profile is active");
        }
    }

    private void validateSecurity() {
        SecurityProperties.Gateway gateway = securityProperties.gateway();
        if (securityProperties.gatewayOnly() && (gateway == null || isBlank(gateway.token()))) {
            throw new IllegalStateException("GATEWAY_REQUEST_TOKEN is required when Gateway-only enforcement is enabled");
        }
        if (gateway == null || isBlank(gateway.headerName())) {
            throw new IllegalStateException("GATEWAY_REQUEST_HEADER must not be blank");
        }
        if (gateway == null || isBlank(gateway.serviceName())) {
            throw new IllegalStateException("GATEWAY_SERVICE_NAME must not be blank");
        }

        SecurityProperties.Jwt jwt = securityProperties.jwt();
        if (jwt != null && jwt.enabled() && isBlank(jwt.issuerUri()) && isBlank(jwt.jwkSetUri())) {
            throw new IllegalStateException("JWT_ISSUER_URI or JWT_JWK_SET_URI is required when JWT authentication is enabled");
        }
        if (jwt != null && jwt.enabled() && isBlank(jwt.audience())) {
            throw new IllegalStateException("JWT_AUDIENCE is required when JWT authentication is enabled");
        }
    }

    private boolean hasActiveProfile(String profile) {
        return Arrays.asList(environment.getActiveProfiles()).contains(profile);
    }

    private void requireProperty(String propertyName, String environmentName) {
        if (isBlank(environment.getProperty(propertyName))) {
            throw new IllegalStateException(environmentName + " is required when the database profile is active");
        }
    }

    private void requireOwnedSchema(String propertyName) {
        if (!TradingDatabaseConventions.OWNED_SCHEMA.equals(environment.getProperty(propertyName))) {
            throw new IllegalStateException(propertyName + " must be "
                    + TradingDatabaseConventions.OWNED_SCHEMA + " for trading-service");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
