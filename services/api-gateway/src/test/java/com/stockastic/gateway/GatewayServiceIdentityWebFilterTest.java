package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;

import com.stockastic.gateway.config.GatewayServiceIdentityProperties;
import com.stockastic.gateway.filter.GatewayServiceIdentityWebFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

class GatewayServiceIdentityWebFilterTest {

    @Test
    void stripsClientIdentityHeadersAndAddsOnlyTheConfiguredGatewayProof() {
        var properties = new GatewayServiceIdentityProperties(
                true,
                "X-Gateway-Request",
                "api-gateway",
                "gateway-proof");
        var filter = new GatewayServiceIdentityWebFilter(properties);
        var captured = new AtomicReference<ServerWebExchange>();
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/portfolio/holdings")
                .header("X-Gateway-Request", "spoofed-proof")
                .header("X-Internal-Service", "spoofed-service")
                .header("X-Internal-Service-Token", "spoofed-service-token")
                .header("X-Authenticated-Service", "spoofed-marker")
                .build());

        filter.filter(exchange, nextExchange -> {
            captured.set(nextExchange);
            return Mono.empty();
        }).block();

        var headers = captured.get().getRequest().getHeaders();
        assertThat(headers.getFirst("X-Gateway-Request")).isEqualTo("gateway-proof");
        assertThat(headers.getFirst("X-Authenticated-Service")).isEqualTo("api-gateway");
        assertThat(headers.getFirst("X-Internal-Service")).isNull();
        assertThat(headers.getFirst("X-Internal-Service-Token")).isNull();
    }

    @Test
    void removesIdentityHeadersWhenGatewayProofIsDisabled() {
        var filter = new GatewayServiceIdentityWebFilter(new GatewayServiceIdentityProperties(
                false,
                "X-Gateway-Request",
                "api-gateway",
                ""));
        var captured = new AtomicReference<ServerWebExchange>();
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/market/stocks")
                .header("X-Gateway-Request", "spoofed-proof")
                .header("X-Authenticated-Service", "spoofed-marker")
                .build());

        filter.filter(exchange, nextExchange -> {
            captured.set(nextExchange);
            return Mono.empty();
        }).block();

        assertThat(captured.get().getRequest().getHeaders().getFirst("X-Gateway-Request")).isNull();
        assertThat(captured.get().getRequest().getHeaders().getFirst("X-Authenticated-Service"))
                .isNull();
    }
}
