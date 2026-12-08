package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.gateway.config.InternalServiceAuthenticationProperties;
import com.stockastic.gateway.error.GatewayResponseWriter;
import com.stockastic.gateway.filter.InternalServiceTokenWebFilter;
import com.stockastic.gateway.security.InternalServiceTokenSupplier;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

class InternalServiceTokenWebFilterTest {

    @Test
    void replacesClientTokenWithIdentityIssuedTokenForAuthenticatedApiCalls() {
        var properties = new InternalServiceAuthenticationProperties(
                true,
                "X-Internal-Service-Token",
                "lb://identity-service/internal/v1/identity/token",
                "api-gateway",
                "secret",
                Duration.ofSeconds(3),
                Duration.ofSeconds(5));
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        InternalServiceTokenSupplier provider = () -> {
            calls.incrementAndGet();
            return Mono.just("identity-issued-token");
        };
        var filter = new InternalServiceTokenWebFilter(
                properties,
                provider,
                new GatewayResponseWriter(new ObjectMapper()));
        Jwt userJwt = Jwt.withTokenValue("user-token")
                .header("alg", "RS256")
                .issuer("https://gateway.example")
                .audience(java.util.List.of("stockastic"))
                .subject("user-1")
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(
                        MockServerHttpRequest.get("/api/v1/trading/orders")
                                .header("X-Internal-Service-Token", "client-spoof")
                                .build())
                .mutate()
                .principal(Mono.just(new JwtAuthenticationToken(userJwt)))
                .build();
        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();

        filter.filter(exchange, next -> {
            captured.set(next);
            return Mono.empty();
        }).block();

        assertThat(calls).hasValue(1);
        assertThat(captured.get().getRequest().getHeaders().getFirst("X-Internal-Service-Token"))
                .isEqualTo("identity-issued-token");
    }

}
