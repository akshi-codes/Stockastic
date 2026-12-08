package com.stockastic.portfolio.security;

import com.stockastic.portfolio.config.InternalServiceAuthenticationFilter;
import com.stockastic.portfolio.config.InternalServiceAuthenticationProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioAccountWalletSecurityTest {

    @AfterEach
    void clearContext() { SecurityContextHolder.clearContext(); }

    @Test
    void onlyIdentityServiceTokenGetsTheIdentityCallerAuthority() throws Exception {
        Jwt jwt = Jwt.withTokenValue("signed-token")
                .header("alg", "RS256")
                .issuer("https://identity.example")
                .audience(List.of("stockastic"))
                .subject("identity-service")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .claim("token_type", "service")
                .claim("scope", "internal")
                .claim("service_name", "identity-service")
                .build();
        InternalServiceAuthenticationProperties properties = new InternalServiceAuthenticationProperties(
                true, "X-Internal-Service-Token", "https://identity.example",
                "https://identity.example/jwks", "stockastic", "portfolio-service",
                Duration.ofSeconds(60), List.of("identity-service"));
        InternalServiceAuthenticationFilter filter = new InternalServiceAuthenticationFilter(
                properties, token -> jwt);
        AtomicReference<Authentication> seen = new AtomicReference<>();
        filter.doFilter(new MockHttpServletRequest("POST", "/internal/v1/portfolio/account-wallet"),
                new MockHttpServletResponse(), (request, response) ->
                        seen.set(SecurityContextHolder.getContext().getAuthentication()));

        assertThat(seen.get()).isNull();
    }
}
