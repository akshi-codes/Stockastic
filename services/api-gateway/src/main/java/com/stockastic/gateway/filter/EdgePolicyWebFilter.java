package com.stockastic.gateway.filter;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import com.stockastic.gateway.config.CorsProperties;
import com.stockastic.gateway.config.RateLimitProperties;
import com.stockastic.gateway.error.GatewayResponseWriter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class EdgePolicyWebFilter implements WebFilter {

    private final CorsProperties corsProperties;
    private final RateLimitProperties rateLimitProperties;
    private final GatewayResponseWriter responseWriter;
    private final Cache<String, Window> windows;

    public EdgePolicyWebFilter(
            CorsProperties corsProperties,
            RateLimitProperties rateLimitProperties,
            GatewayResponseWriter responseWriter) {
        this.corsProperties = corsProperties;
        this.rateLimitProperties = rateLimitProperties;
        this.responseWriter = responseWriter;
        this.windows = Caffeine.newBuilder()
                .maximumSize(rateLimitProperties.maxClientEntries())
                .expireAfterAccess(java.time.Duration.ofSeconds(rateLimitProperties.windowSeconds() * 2L))
                .build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (path.startsWith("/internal/v1/")) {
            return responseWriter.write(exchange, HttpStatus.NOT_FOUND, "NOT_FOUND",
                    "The requested resource was not found.", false);
        }

        String origin = exchange.getRequest().getHeaders().getOrigin();
        if (origin != null && !corsProperties.isAllowed(origin)) {
            return responseWriter.write(exchange, HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "The request origin is not allowed.", false);
        }

        if (!rateLimitProperties.enabled() || !path.startsWith("/api/v1/")) {
            return chain.filter(exchange);
        }

        String key = clientKey(exchange);
        Window window = windows.get(key, ignored -> new Window(Instant.now().getEpochSecond()));
        int remaining;
        synchronized (window) {
            long now = Instant.now().getEpochSecond();
            if (now - window.startedAt >= rateLimitProperties.windowSeconds()) {
                window.startedAt = now;
                window.used = 0;
            }
            if (window.used >= rateLimitProperties.requests()) {
                long retryAfter = Math.max(1, rateLimitProperties.windowSeconds() - (now - window.startedAt));
                exchange.getResponse().getHeaders().set("Retry-After", Long.toString(retryAfter));
                return responseWriter.write(exchange, HttpStatus.TOO_MANY_REQUESTS, rateLimitCode(path),
                        "Too many requests. Try again later.", true);
            }
            window.used++;
            remaining = rateLimitProperties.requests() - window.used;
        }
        exchange.getResponse().getHeaders().set("X-RateLimit-Limit", Integer.toString(rateLimitProperties.requests()));
        exchange.getResponse().getHeaders().set("X-RateLimit-Remaining", Integer.toString(remaining));
        return chain.filter(exchange);
    }

    private String clientKey(ServerWebExchange exchange) {
        InetSocketAddress address = exchange.getRequest().getRemoteAddress();
        return address == null || address.getAddress() == null
                ? "unknown-client"
                : address.getAddress().getHostAddress();
    }

    // MD-005 fixes this public capability's machine-readable contract without changing the shared limiter policy.
    private String rateLimitCode(String path) {
        return path.startsWith("/api/v1/market/quotes/") ? "TOO_MANY_REQUESTS" : "RATE_LIMITED";
    }

    private static final class Window {
        private long startedAt;
        private int used;

        private Window(long startedAt) {
            this.startedAt = startedAt;
        }
    }
}
