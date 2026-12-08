package com.stockastic.portfolio.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.discovery")
@Validated
public record ServiceDiscoveryProperties(
        boolean enabled,
        boolean eurekaEnabled,
        @NotBlank(message = "EUREKA_SERVER_URL must not be blank")
        String serverUrl,
        @NotBlank(message = "EUREKA_INSTANCE_ID must not be blank")
        String instanceId,
        boolean preferIpAddress,
        @Positive(message = "EUREKA_REGISTRY_FETCH_INTERVAL_SECONDS must be positive")
        int registryFetchIntervalSeconds,
        @Positive(message = "EUREKA_INITIAL_REPLICATION_INTERVAL_SECONDS must be positive")
        int initialReplicationIntervalSeconds) {

    @AssertTrue(message = "EUREKA_ENABLED=true requires EUREKA_SERVER_URL")
    public boolean isServerConfiguredWhenEnabled() {
        return !eurekaEnabled || (serverUrl != null && !serverUrl.isBlank());
    }
}
