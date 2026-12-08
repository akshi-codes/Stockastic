package com.stockastic.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class GatewayRoutes {

    @Bean
    @LoadBalanced
    WebClient.Builder loadBalancedWebClientBuilder() {
        return WebClient.builder();
    }

    @Bean
    RouteLocator publicRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("identity-jwks", route -> route.path("/.well-known/jwks.json")
                        .uri("lb://identity-service"))
                .route("identity", route -> route.path("/api/v1/identity/**")
                        // CORS is evaluated at the public Gateway boundary.  Passing the
                        // browser Origin downstream would make Identity evaluate it a
                        // second time against its service-local policy.
                        .filters(filters -> filters.removeRequestHeader(HttpHeaders.ORIGIN))
                        .uri("lb://identity-service"))
                .route("admin-kyc", route -> route.path("/api/v1/admin/kyc/**")
                        .filters(filters -> filters.removeRequestHeader(HttpHeaders.ORIGIN))
                        .uri("lb://identity-service"))
                .route("market-stream", route -> route.path("/api/v1/market/stream")
                        .uri("lb:ws://market-data-service"))
                .route("market", route -> route.path("/api/v1/market/**")
                        .uri("lb://market-data-service"))
                .route("trading", route -> route.path("/api/v1/trading/**")
                        .uri("lb://trading-service"))
                .route("portfolio", route -> route.path("/api/v1/portfolio/**")
                        .uri("lb://portfolio-service"))
                .route("notification-stream", route -> route.path("/api/v1/notifications/ws")
                        .uri("lb:ws://notification-service"))
                .route("notifications", route -> route.path("/api/v1/notifications/**")
                        .uri("lb://notification-service"))
                .route("market-ai", route -> route.path("/api/v1/ai/**")
                        .uri("lb://market-ai-service"))
                .build();
    }
}
