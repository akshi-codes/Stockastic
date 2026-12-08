package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "gateway.rate-limit.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "security.jwt.enabled=false"
})
@ActiveProfiles("test")
class GatewayRouteContractTest {

    @Autowired
    private RouteLocator routeLocator;

    @Test
    void mapsEveryApprovedPublicRouteToOneOwningService() {
        Map<String, Route> routes = routeLocator.getRoutes()
                .collectList()
                .block()
                .stream()
                .collect(Collectors.toMap(Route::getId, route -> route));

        assertThat(routes).containsKeys("identity", "admin-kyc", "market", "market-stream",
                "trading", "portfolio", "notifications", "notification-stream", "market-ai");
        assertThat(routes.get("identity").getUri().toString()).isEqualTo("lb://identity-service");
        assertThat(routes.get("admin-kyc").getUri().toString()).isEqualTo("lb://identity-service");
        assertThat(routes.get("market").getUri().toString()).isEqualTo("lb://market-data-service");
        assertThat(routes.get("market-stream").getUri().toString()).isEqualTo("lb:ws://market-data-service");
        assertThat(routes.get("trading").getUri().toString()).isEqualTo("lb://trading-service");
        assertThat(routes.get("portfolio").getUri().toString()).isEqualTo("lb://portfolio-service");
        assertThat(routes.get("notifications").getUri().toString()).isEqualTo("lb://notification-service");
        assertThat(routes.get("notification-stream").getUri().toString()).isEqualTo("lb:ws://notification-service");
        assertThat(routes.get("market-ai").getUri().toString()).isEqualTo("lb://market-ai-service");
    }
}
