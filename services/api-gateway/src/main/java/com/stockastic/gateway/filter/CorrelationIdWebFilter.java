package com.stockastic.gateway.filter;

import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdWebFilter implements WebFilter {

    public static final String HEADER_NAME = "X-Correlation-Id";
    public static final String CORRELATION_ID_ATTRIBUTE = "stockastic.correlationId";
    private static final Pattern SAFE_CORRELATION_ID = Pattern.compile("[A-Za-z0-9._:-]{1,128}");

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String supplied = exchange.getRequest().getHeaders().getFirst(HEADER_NAME);
        String correlationId = isSafe(supplied) ? supplied : UUID.randomUUID().toString();
        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(HEADER_NAME, correlationId)
                .build();
        ServerWebExchange enriched = exchange.mutate().request(request).build();
        enriched.getAttributes().put(CORRELATION_ID_ATTRIBUTE, correlationId);
        enriched.getResponse().getHeaders().set(HEADER_NAME, correlationId);
        try (MDC.MDCCloseable ignored = MDC.putCloseable("correlationId", correlationId)) {
            return chain.filter(enriched);
        }
    }

    private boolean isSafe(String value) {
        return StringUtils.hasText(value) && SAFE_CORRELATION_ID.matcher(value).matches();
    }
}
