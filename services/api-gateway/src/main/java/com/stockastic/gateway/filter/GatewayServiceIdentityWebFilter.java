package com.stockastic.gateway.filter;

import java.util.List;

import com.stockastic.gateway.config.GatewayServiceIdentityProperties;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

/** Removes spoofable identity headers and adds the configured Gateway marker when enabled. */
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 20)
public class GatewayServiceIdentityWebFilter implements WebFilter {

    private static final List<String> UNTRUSTED_IDENTITY_HEADERS = List.of(
            "X-Gateway-Request",
            "X-Internal-Service",
            "X-Internal-Service-Token",
            "X-Authenticated-Service");

    private final GatewayServiceIdentityProperties properties;

    public GatewayServiceIdentityWebFilter(GatewayServiceIdentityProperties properties) {
        this.properties = properties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerWebExchange sanitized = exchange.mutate()
                .request(exchange.getRequest().mutate().headers(headers -> {
                    UNTRUSTED_IDENTITY_HEADERS.forEach(headers::remove);
                    headers.remove(properties.headerName());
                }).build())
                .build();

        if (!properties.enabled()) {
            return chain.filter(sanitized);
        }

        var request = sanitized.getRequest().mutate()
                .header(properties.headerName(), properties.token())
                .header("X-Authenticated-Service", properties.serviceName())
                .build();
        return chain.filter(sanitized.mutate().request(request).build());
    }
}
