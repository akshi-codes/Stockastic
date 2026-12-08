package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class IdentityCurrentUserRouteContractTest {
    @Test
    void meUsesTheIdentityDiscoveryRouteAndRetainsGatewayBearerEnforcement() throws Exception {
        String routes = Files.readString(Path.of("src/main/java/com/stockastic/gateway/config/GatewayRoutes.java"));
        String security = Files.readString(Path.of("src/main/java/com/stockastic/gateway/config/GatewaySecurityConfig.java"));
        String correlation = Files.readString(Path.of("src/main/java/com/stockastic/gateway/filter/CorrelationIdWebFilter.java"));

        assertThat(routes).contains("/api/v1/identity/**", "lb://identity-service");
        assertThat(security).contains("/api/v1/identity/auth/refresh", ".pathMatchers(\"/api/v1/**\").authenticated()");
        assertThat(security.indexOf("/api/v1/identity/auth/refresh")).isLessThan(security.indexOf("/api/v1/**"));
        assertThat(correlation).contains("X-Correlation-Id");
        assertThat(routes).doesNotContain("Cookie");
    }
}
