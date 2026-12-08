package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.stockastic.gateway.config.RateLimitProperties;
import com.stockastic.gateway.filter.EdgePolicyWebFilter;
import com.stockastic.gateway.error.GatewayResponseWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

class IdentityRegistrationRouteContractTest {
    @Test
    void registrationIsRateLimitedWithStableSafe429Envelope() {
        var filter = new EdgePolicyWebFilter(
                new com.stockastic.gateway.config.CorsProperties("https://app.example", "GET,POST", "Content-Type", false),
                new RateLimitProperties(true, 1, 60, 10),
                new GatewayResponseWriter(new ObjectMapper()));
        var chain = (org.springframework.web.server.WebFilterChain) exchange -> Mono.empty();

        filter.filter(exchange("/api/v1/identity/auth/register"), chain).block();
        var second = exchange("/api/v1/identity/auth/register");
        filter.filter(second, chain).block();

        assertThat(second.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(second.getResponse().getHeaders().getFirst("Retry-After")).isNotBlank();
        assertThat(second.getResponse().getBodyAsString().block()).contains("RATE_LIMITED");
    }

    private MockServerWebExchange exchange(String path) {
        return MockServerWebExchange.from(MockServerHttpRequest.post(path)
                .remoteAddress(new InetSocketAddress("192.0.2.20", 12345))
                .build());
    }
}
