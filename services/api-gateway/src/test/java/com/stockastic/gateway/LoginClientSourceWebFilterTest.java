package com.stockastic.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.atomic.AtomicReference;

import com.stockastic.gateway.filter.LoginClientSourceWebFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

class LoginClientSourceWebFilterTest {
    @Test
    void replacesSpoofedBrowserSourceForTheLoginRoute() {
        LoginClientSourceWebFilter filter = new LoginClientSourceWebFilter();
        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/v1/identity/auth/login")
                .header(LoginClientSourceWebFilter.HEADER, "spoofed-client").build());

        filter.filter(exchange, next -> { captured.set(next); return Mono.empty(); }).block();

        assertThat(captured.get().getRequest().getHeaders().getFirst(LoginClientSourceWebFilter.HEADER)).isEqualTo("unknown-client");
    }

    @Test
    void leavesTrustedSourceHeaderOutOfNonLoginRequests() {
        LoginClientSourceWebFilter filter = new LoginClientSourceWebFilter();
        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/v1/identity/auth/register")
                .header(LoginClientSourceWebFilter.HEADER, "caller-value").build());

        filter.filter(exchange, next -> { captured.set(next); return Mono.empty(); }).block();

        assertThat(captured.get().getRequest().getHeaders().getFirst(LoginClientSourceWebFilter.HEADER)).isEqualTo("caller-value");
    }
}
