package com.stockastic.gateway.filter;

import java.net.InetSocketAddress;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

/** Supplies Identity with a Gateway-derived source key for the login failure window. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class LoginClientSourceWebFilter implements WebFilter {
    public static final String HEADER = "X-Stockastic-Client-Source";
    private static final String LOGIN_PATH = "/api/v1/identity/auth/login";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (exchange.getRequest().getMethod() != HttpMethod.POST || !LOGIN_PATH.equals(exchange.getRequest().getPath().value())) {
            return chain.filter(exchange);
        }
        InetSocketAddress remoteAddress = exchange.getRequest().getRemoteAddress();
        String source = remoteAddress == null || remoteAddress.getAddress() == null
                ? "unknown-client" : remoteAddress.getAddress().getHostAddress();
        ServerWebExchange sanitized = exchange.mutate().request(exchange.getRequest().mutate().headers(headers -> {
            headers.remove(HEADER);
            headers.set(HEADER, source);
        }).build()).build();
        return chain.filter(sanitized);
    }
}
