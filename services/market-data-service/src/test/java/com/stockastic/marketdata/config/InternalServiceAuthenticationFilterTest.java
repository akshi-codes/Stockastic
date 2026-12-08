package com.stockastic.marketdata.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

class InternalServiceAuthenticationFilterTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesAllowedCallerWithServiceAuthorities() throws Exception {
        Jwt jwt = Jwt.withTokenValue("signed-token")
                .header("alg", "RS256")
                .issuer("https://identity.example")
                .audience(List.of("stockastic"))
                .subject("trading-service")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .claim("token_type", "service")
                .claim("scope", "internal")
                .claim("service_name", "trading-service")
                .claim("permissions", List.of("portfolio.reservations.funds.reserve"))
                .build();
        InternalServiceAuthenticationFilter filter = new InternalServiceAuthenticationFilter(properties(), token -> jwt);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/v1/market/quotes");
        request.addHeader("X-Internal-Service-Token", "signed-token");
        AtomicReference<Authentication> seen = new AtomicReference<>();

        filter.doFilter(request, new MockHttpServletResponse(), chain(seen));

        assertThat(seen.get()).isNotNull();
        assertThat(seen.get().getName()).isEqualTo("trading-service");
        assertThat(seen.get().getAuthorities()).extracting("authority")
                .containsExactlyInAnyOrder("SERVICE_IDENTITY", "SERVICE_CALLER_TRADING_SERVICE",
                        "portfolio.reservations.funds.reserve", "SCOPE_portfolio.reservations.funds.reserve");
    }

    @Test
    void rejectsUnknownCallerAndDecoderFailures() throws Exception {
        Jwt unknownCaller = Jwt.withTokenValue("unknown")
                .header("alg", "RS256")
                .issuer("https://identity.example")
                .audience(List.of("stockastic"))
                .subject("unknown-service")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .claim("token_type", "service")
                .claim("scope", "internal")
                .claim("service_name", "unknown-service")
                .build();
        InternalServiceAuthenticationFilter filter = new InternalServiceAuthenticationFilter(
                properties(), token -> unknownCaller);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/v1/market/quotes");
        request.addHeader("X-Internal-Service-Token", "unknown");
        filter.doFilter(request, new MockHttpServletResponse(), new org.springframework.mock.web.MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();

        SecurityContextHolder.clearContext();
        InternalServiceAuthenticationFilter invalid = new InternalServiceAuthenticationFilter(
                properties(), token -> { throw new JwtException("invalid signature"); });
        request = new MockHttpServletRequest("GET", "/internal/v1/market/quotes");
        request.addHeader("X-Internal-Service-Token", "forged");
        invalid.doFilter(request, new MockHttpServletResponse(), new org.springframework.mock.web.MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void rejectsAServiceNameThatDoesNotMatchTheTokenSubject() throws Exception {
        Jwt mismatched = Jwt.withTokenValue("mismatch")
                .header("alg", "RS256")
                .issuer("https://identity.example")
                .audience(List.of("stockastic"))
                .subject("another-service")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .claim("token_type", "service")
                .claim("scope", "internal")
                .claim("service_name", "trading-service")
                .build();
        InternalServiceAuthenticationFilter filter = new InternalServiceAuthenticationFilter(
                properties(), token -> mismatched);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/v1/market/quotes");
        request.addHeader("X-Internal-Service-Token", "mismatch");

        filter.doFilter(request, new MockHttpServletResponse(), new org.springframework.mock.web.MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    private InternalServiceAuthenticationProperties properties() {
        return new InternalServiceAuthenticationProperties(true, "X-Internal-Service-Token",
                "https://identity.example", "https://identity.example/jwks", "stockastic",
                "market-data-service", Duration.ofSeconds(60), List.of("trading-service"));
    }

    private FilterChain chain(AtomicReference<Authentication> seen) {
        return (request, response) -> seen.set(SecurityContextHolder.getContext().getAuthentication());
    }
}
