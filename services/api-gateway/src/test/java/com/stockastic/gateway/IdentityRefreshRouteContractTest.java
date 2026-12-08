package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.reactive.function.client.WebClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "logging.structured.format.console=logstash")
class IdentityRefreshRouteContractTest {
    private static final AtomicReference<String> COOKIE = new AtomicReference<>();
    private static final AtomicReference<String> CORRELATION = new AtomicReference<>();
    private static final HttpServer IDENTITY = backend();

    @LocalServerPort private int gatewayPort;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("eureka.client.enabled", () -> false);
        registry.add("spring.cloud.discovery.enabled", () -> true);
        registry.add("spring.cloud.loadbalancer.enabled", () -> true);
        registry.add("security.jwt.enabled", () -> false);
        registry.add("gateway.rate-limit.enabled", () -> false);
        registry.add("gateway.service-identity.enabled", () -> false);
        registry.add("spring.cloud.discovery.client.simple.instances.identity-service[0].uri",
                () -> "http://127.0.0.1:" + IDENTITY.getAddress().getPort());
    }

    @AfterAll static void stop() { IDENTITY.stop(0); }

    @Test
    void publiclyRoutesCredentialedRefreshAndPreservesSafeHeaders() {
        var response = WebClient.create("http://127.0.0.1:" + gatewayPort).post()
                .uri("/api/v1/identity/auth/refresh")
                .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                .header(HttpHeaders.COOKIE, "stockastic_refresh=opaque")
                .header("X-Correlation-Id", "refresh-correlation")
                .exchangeToMono(result -> result.toEntity(String.class)).block();

        assertThat(response).isNotNull();
        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getHeaders().getFirst("X-Correlation-Id")).isEqualTo("refresh-correlation");
        assertThat(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE)).contains("stockastic_refresh=replacement");
        assertThat(COOKIE.get()).isEqualTo("stockastic_refresh=opaque");
        assertThat(CORRELATION.get()).isEqualTo("refresh-correlation");
    }

    @Test
    void rejectsAnUntrustedBrowserOriginBeforeForwarding() {
        var response = WebClient.create("http://127.0.0.1:" + gatewayPort).post()
                .uri("/api/v1/identity/auth/refresh")
                .header(HttpHeaders.ORIGIN, "https://evil.test")
                .exchangeToMono(result -> result.toEntity(String.class)).block();
        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody()).contains("FORBIDDEN");
    }

    private static HttpServer backend() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/api/v1/identity/auth/refresh", exchange -> {
                COOKIE.set(exchange.getRequestHeaders().getFirst(HttpHeaders.COOKIE));
                CORRELATION.set(exchange.getRequestHeaders().getFirst("X-Correlation-Id"));
                byte[] body = "{\"accessToken\":\"access\",\"tokenType\":\"Bearer\",\"expiresIn\":900,\"user\":{\"role\":\"INVESTOR\",\"status\":\"ACTIVE\"}}"
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
                exchange.getResponseHeaders().add(HttpHeaders.SET_COOKIE,
                        "stockastic_refresh=replacement; Path=/api/v1/identity/auth; HttpOnly; SameSite=Lax");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
