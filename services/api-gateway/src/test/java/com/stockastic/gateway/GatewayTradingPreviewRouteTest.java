package com.stockastic.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

/** Explicit evidence for the existing generic Trading Gateway route and correlation boundary. */
@SpringBootTest(properties = {
        "gateway.rate-limit.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "security.jwt.enabled=false"
})
@ActiveProfiles("test")
class GatewayTradingPreviewRouteTest {
    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void previewUsesGatewayAuthenticationAndCorrelationBoundary() {
        WebTestClient.bindToApplicationContext(applicationContext).build()
                .post().uri("/api/v1/trading/orders/preview")
                .header("X-Correlation-Id", "preview-route-correlation")
                .bodyValue("{}").exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals("X-Correlation-Id", "preview-route-correlation")
                .expectBody().jsonPath("$.code").isEqualTo("UNAUTHORIZED");
    }
}
