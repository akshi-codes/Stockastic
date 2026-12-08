package com.stockastic.gateway.filter;

import com.stockastic.gateway.config.InternalServiceAuthenticationProperties;
import com.stockastic.gateway.error.GatewayResponseWriter;
import com.stockastic.gateway.security.InternalServiceTokenSupplier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.http.HttpStatus;

import reactor.core.publisher.Mono;

/** Adds the signed Gateway identity only after the external caller is authenticated. */
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 15)
@ConditionalOnProperty(name = "stockastic.security.internal.enabled", havingValue = "true")
public final class InternalServiceTokenWebFilter implements WebFilter {

    private final InternalServiceAuthenticationProperties properties;
    private final InternalServiceTokenSupplier tokenProvider;
    private final GatewayResponseWriter responseWriter;

    public InternalServiceTokenWebFilter(
            InternalServiceAuthenticationProperties properties,
            InternalServiceTokenSupplier tokenProvider,
            GatewayResponseWriter responseWriter) {
        this.properties = properties;
        this.tokenProvider = tokenProvider;
        this.responseWriter = responseWriter;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (!properties.enabled() || !isApplicationRequest(exchange)) {
            return chain.filter(exchange);
        }

        return exchange.getPrincipal()
                .ofType(JwtAuthenticationToken.class)
                .flatMap(ignored -> tokenProvider.token()
                        .flatMap(token -> chain.filter(withToken(exchange, token)))
                        .onErrorResume(ignoredError -> responseWriter.write(
                                exchange,
                                HttpStatus.SERVICE_UNAVAILABLE,
                                "DEPENDENCY_UNAVAILABLE",
                                "The Gateway could not authenticate with the Identity service.",
                                true)))
                .switchIfEmpty(chain.filter(exchange));
    }

    private boolean isApplicationRequest(ServerWebExchange exchange) {
        String path = exchange.getRequest().getURI().getPath();
        return path.startsWith("/api/v1/") || path.equals("/api/v1/market/stream");
    }

    private ServerWebExchange withToken(ServerWebExchange exchange, String token) {
        var request = exchange.getRequest().mutate()
                .header(properties.headerName(), token)
                .build();
        return exchange.mutate().request(request).build();
    }
}
