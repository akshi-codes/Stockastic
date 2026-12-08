package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.context.ApplicationContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = {
        "gateway.rate-limit.enabled=false",
        "eureka.client.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "security.jwt.enabled=false"
})
@ActiveProfiles("test")
class GatewaySecurityContractTest {

    @Autowired
    private ApplicationContext applicationContext;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUpClient() {
        webTestClient = WebTestClient.bindToApplicationContext(applicationContext).build();
    }

    @Test
    void rejectsProtectedApiRoutesWithoutCredentials() {
        webTestClient.get()
                .uri("/api/v1/portfolio/holdings")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().exists("X-Correlation-Id")
                .expectHeader().valueEquals("WWW-Authenticate", "Bearer")
                .expectBody()
                .jsonPath("$.code").isEqualTo("UNAUTHORIZED")
                .jsonPath("$.retryable").isEqualTo(false);
    }

    @Test
    void protectsTradingOrderPreviewThroughTheExistingTradingRoute() {
        webTestClient.post()
                .uri("/api/v1/trading/orders/preview")
                .header("X-Correlation-Id", "preview-correlation")
                .bodyValue("{}").exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals("X-Correlation-Id", "preview-correlation")
                .expectBody().jsonPath("$.code").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void permitsRegistrationPolicyAndRecoveryLookupWithoutCredentials() {
        webTestClient.get()
                .uri("/api/v1/identity/auth/registration-policy")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(HttpStatus.UNAUTHORIZED));

        webTestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/identity/auth/registration-status")
                        .queryParam("email", "investor@example.com")
                        .queryParam("mobile", "+919876543210")
                        .build())
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void permitsTheApprovedLoginRouteWithoutCredentials() {
        webTestClient.post()
                .uri("/api/v1/identity/auth/login")
                .bodyValue("{\"identifier\":\"investor@example.com\",\"password\":\"password\"}")
                .exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void rejectsInternalRoutesWithoutExposingThem() {
        webTestClient.get()
                .uri("/internal/v1/portfolio/reservations")
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.NOT_FOUND)
                .expectHeader().contentType("application/json")
                .expectBody()
                .jsonPath("$.code").isEqualTo("NOT_FOUND")
                .jsonPath("$.retryable").isEqualTo(false);
    }

    @Test
    void rejectsUnapprovedOriginsBeforeForwarding() {
        webTestClient.get()
                .uri("/api/v1/market/stocks")
                .header(HttpHeaders.ORIGIN, "https://unapproved.example")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.code").isEqualTo("FORBIDDEN");
    }

    @Test
    void acceptsAndReturnsSafeCorrelationIds() {
        var result = webTestClient.get()
                .uri("/actuator/health")
                .header("X-Correlation-Id", "test-correlation-001")
                .exchange()
                .returnResult(String.class);

        assertThat(result.getResponseHeaders().getFirst("X-Correlation-Id"))
                .isEqualTo("test-correlation-001");
    }
}
