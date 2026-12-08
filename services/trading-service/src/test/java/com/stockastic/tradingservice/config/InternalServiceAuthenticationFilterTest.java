package com.stockastic.tradingservice.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

class InternalServiceAuthenticationFilterTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void mapsSignedPermissionWithoutReplacingCallerIdentity() throws Exception {
        Jwt jwt = Jwt.withTokenValue("signed-token")
                .header("alg", "RS256")
                .subject("portfolio-service")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .claim("token_type", "service")
                .claim("scope", "internal")
                .claim("service_name", "portfolio-service")
                .claim("permissions", List.of("portfolio.reservations.funds.reserve"))
                .build();
        var properties = new InternalServiceAuthenticationProperties(true, "X-Internal-Service-Token",
                "https://identity.example", "https://identity.example/jwks", "stockastic",
                "trading-service", Duration.ofSeconds(60), List.of("portfolio-service"));
        var filter = new InternalServiceAuthenticationFilter(properties, token -> jwt);
        var request = new MockHttpServletRequest("GET", "/internal/v1/trading/orders");
        request.addHeader("X-Internal-Service-Token", "signed-token");
        AtomicReference<Authentication> seen = new AtomicReference<>();

        filter.doFilter(request, new MockHttpServletResponse(),
                (servletRequest, servletResponse) -> seen.set(SecurityContextHolder.getContext().getAuthentication()));

        assertThat(seen.get()).isNotNull();
        assertThat(seen.get().getAuthorities()).extracting("authority")
                .containsExactlyInAnyOrder("SERVICE_IDENTITY", "SERVICE_CALLER_PORTFOLIO_SERVICE",
                        "portfolio.reservations.funds.reserve", "SCOPE_portfolio.reservations.funds.reserve");
    }
}
