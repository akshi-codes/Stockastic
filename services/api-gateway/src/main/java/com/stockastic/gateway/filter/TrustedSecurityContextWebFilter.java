package com.stockastic.gateway.filter;

import java.util.List;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import reactor.core.publisher.Mono;

@Component
@Order(Ordered.LOWEST_PRECEDENCE - 10)
public class TrustedSecurityContextWebFilter implements WebFilter {

    static final String USER_ID_HEADER = "X-Authenticated-User-Id";
    static final String ROLE_HEADER = "X-Authenticated-Role";
    static final String ACCOUNT_STATUS_HEADER = "X-Authenticated-Account-Status";
    private static final List<String> TRUSTED_HEADERS = List.of(USER_ID_HEADER, ROLE_HEADER, ACCOUNT_STATUS_HEADER);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerWebExchange sanitized = exchange.mutate()
                .request(exchange.getRequest().mutate().headers(headers -> TRUSTED_HEADERS.forEach(headers::remove)).build())
                .build();
        return sanitized.getPrincipal()
                .ofType(Authentication.class)
                .filter(authentication -> authentication instanceof JwtAuthenticationToken)
                .map(authentication -> addTrustedHeaders(sanitized, (JwtAuthenticationToken) authentication))
                .defaultIfEmpty(sanitized)
                .flatMap(chain::filter);
    }

    private ServerWebExchange addTrustedHeaders(ServerWebExchange exchange, JwtAuthenticationToken authentication) {
        var jwt = authentication.getToken();
        String subject = jwt.getSubject();
        String role = jwt.getClaimAsString("role");
        if (!StringUtils.hasText(role)) {
            role = jwt.getClaimAsStringList("roles") == null
                    ? null
                    : jwt.getClaimAsStringList("roles").stream().findFirst().orElse(null);
        }
        String resolvedRole = role;
        String accountStatus = jwt.getClaimAsString("accountStatus");
        var request = exchange.getRequest().mutate().headers(headers -> {
            if (StringUtils.hasText(subject)) {
                headers.set(USER_ID_HEADER, subject);
            }
            if (StringUtils.hasText(resolvedRole)) {
                headers.set(ROLE_HEADER, resolvedRole);
            }
            if (StringUtils.hasText(accountStatus)) {
                headers.set(ACCOUNT_STATUS_HEADER, accountStatus);
            }
        }).build();
        return exchange.mutate().request(request).build();
    }
}
