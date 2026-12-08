package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.gateway.config.CorsProperties;
import com.stockastic.gateway.config.RateLimitProperties;
import com.stockastic.gateway.error.GatewayResponseWriter;
import com.stockastic.gateway.filter.EdgePolicyWebFilter;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import reactor.core.publisher.Mono;

class EdgePolicyContractTest {

    @Test
    void rejectsTheRequestAfterTheConfiguredClientWindowIsConsumed() {
        var filter = new EdgePolicyWebFilter(
                new CorsProperties("https://app.example", "GET", "Content-Type", false),
                new RateLimitProperties(true, 1, 60, 10),
                new GatewayResponseWriter(new ObjectMapper()));
        var chain = (org.springframework.web.server.WebFilterChain) exchange -> Mono.empty();

        var first = exchange("/api/v1/market/stocks");
        filter.filter(first, chain).block();
        assertThat(first.getResponse().getStatusCode()).isNull();

        var second = exchange("/api/v1/market/stocks");
        filter.filter(second, chain).block();
        assertThat(second.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(second.getResponse().getHeaders().getFirst("Retry-After")).isNotBlank();
    }

    @Test
    void quoteRouteReturnsTheApproved429EnvelopeBeforeAnyDownstreamInvocation() {
        var filter = new EdgePolicyWebFilter(
                new CorsProperties("https://app.example", "GET", "Content-Type", false),
                new RateLimitProperties(true, 1, 60, 10),
                new GatewayResponseWriter(new ObjectMapper()));
        AtomicInteger downstreamCalls = new AtomicInteger();
        var chain = (org.springframework.web.server.WebFilterChain) exchange -> { downstreamCalls.incrementAndGet(); return Mono.empty(); };

        filter.filter(exchange("/api/v1/market/quotes/RELIANCE.NS"), chain).block();
        var blocked = exchange("/api/v1/market/quotes/RELIANCE.NS");
        filter.filter(blocked, chain).block();

        assertThat(blocked.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(blocked.getResponse().getHeaders().getFirst("Retry-After")).isNotBlank();
        assertThat(blocked.getResponse().getBodyAsString().block()).contains("TOO_MANY_REQUESTS", "timestamp", "status");
        assertThat(downstreamCalls).hasValue(1);
    }

    private MockServerWebExchange exchange(String path) {
        return MockServerWebExchange.from(MockServerHttpRequest.get(path)
                .remoteAddress(new InetSocketAddress("192.0.2.10", 12345))
                .build());
    }
}
