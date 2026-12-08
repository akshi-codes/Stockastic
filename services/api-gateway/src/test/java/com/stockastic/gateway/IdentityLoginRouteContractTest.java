package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.reactive.function.client.WebClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "logging.structured.format.console=logstash")
class IdentityLoginRouteContractTest {
    private static final AtomicReference<String> CORRELATION_ID = new AtomicReference<>();
    private static final HttpServer IDENTITY_BACKEND = backend();

    @LocalServerPort private int gatewayPort;

    @DynamicPropertySource
    static void gatewayProperties(DynamicPropertyRegistry registry) {
        registry.add("eureka.client.enabled", () -> false);
        registry.add("spring.cloud.discovery.enabled", () -> true);
        registry.add("spring.cloud.loadbalancer.enabled", () -> true);
        registry.add("security.jwt.enabled", () -> false);
        registry.add("gateway.rate-limit.enabled", () -> false);
        registry.add("gateway.service-identity.enabled", () -> false);
        registry.add("spring.cloud.discovery.client.simple.instances.identity-service[0].uri",
                () -> "http://127.0.0.1:" + IDENTITY_BACKEND.getAddress().getPort());
    }

    @AfterAll
    static void stopBackend() {
        IDENTITY_BACKEND.stop(0);
    }

    @Test
    void forwardsTheApprovedLoginResponseCookieAndCorrelationThroughGateway() {
        var response = WebClient.create("http://127.0.0.1:" + gatewayPort).post()
                .uri("/api/v1/identity/auth/login")
                .header("X-Correlation-Id", "login-route-correlation")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"identifier\":\"investor@example.com\",\"password\":\"ValidPassword!123\"}")
                .exchangeToMono(result -> result.toEntity(String.class)).block();

        assertThat(response).isNotNull();
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getFirst("X-Correlation-Id")).isEqualTo("login-route-correlation");
        assertThat(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE))
                .contains("stockastic_refresh=opaque", "HttpOnly", "SameSite=Lax");
        assertThat(response.getBody()).contains("accessToken", "expiresIn");
        assertThat(CORRELATION_ID.get()).isEqualTo("login-route-correlation");
    }

    private static HttpServer backend() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/v1/identity/auth/login", exchange -> {
                CORRELATION_ID.set(exchange.getRequestHeaders().getFirst("X-Correlation-Id"));
                byte[] body = "{\"accessToken\":\"access-token\",\"tokenType\":\"Bearer\",\"expiresIn\":900,\"user\":{\"role\":\"INVESTOR\",\"status\":\"ACTIVE\"}}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
                exchange.getResponseHeaders().add(HttpHeaders.SET_COOKIE,
                        "stockastic_refresh=opaque; Path=/api/v1/identity/auth; HttpOnly; SameSite=Lax");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (java.io.IOException exception) {
            throw new IllegalStateException("Could not start the test Identity backend", exception);
        }
    }
}
