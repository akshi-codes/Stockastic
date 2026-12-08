package com.stockastic.identity.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class IdentityBoundaryFilterTest {

    private final IdentitySecurityErrorHandler errorHandler =
            new IdentitySecurityErrorHandler(new ObjectMapper());

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void gatewayOnlyFilterRejectsMissingProofWithSafeResponse() throws Exception {
        GatewayOnlyFilter filter = new GatewayOnlyFilter(
                new GatewayAccessProperties(true, "X-Gateway-Request", "gateway-secret"),
                errorHandler);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/identity/me");
        request.addHeader(CorrelationIdFilter.HEADER_NAME, "gateway-test");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (servletRequest, servletResponse) -> {
            throw new AssertionError("The request must be rejected before the chain");
        });

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(new ObjectMapper().readTree(response.getContentAsString()).path("code").asText())
                .isEqualTo("FORBIDDEN");
    }

    @Test
    void gatewayOnlyFilterAllowsRequestsWithConfiguredProof() throws Exception {
        GatewayOnlyFilter filter = new GatewayOnlyFilter(
                new GatewayAccessProperties(true, "X-Gateway-Request", "gateway-secret"),
                errorHandler);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/identity/me");
        request.addHeader("X-Gateway-Request", "gateway-secret");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Boolean> continued = new AtomicReference<>(false);

        filter.doFilter(request, response, (servletRequest, servletResponse) -> continued.set(true));

        assertThat(continued).hasValue(true);
    }

    @Test
    void signedServiceTokenCreatesDistinctServiceIdentity() throws Exception {
        Jwt jwt = Jwt.withTokenValue("signed-token")
                .header("alg", "RS256")
                .issuer("https://identity.example")
                .audience(List.of("stockastic"))
                .subject("trading-service")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(Duration.ofMinutes(1)))
                .claim("token_type", "service")
                .claim("scope", "internal")
                .claim("service_name", "trading-service")
                .claim("permissions", List.of("portfolio.reservations.funds.reserve"))
                .build();
        JwtDecoder decoder = token -> jwt;
        InternalServiceAuthenticationFilter filter = new InternalServiceAuthenticationFilter(
                new InternalServiceAuthenticationProperties(true, "X-Internal-Service-Token",
                        "https://identity.example", "https://identity.example/jwks", "stockastic",
                        "identity-service", Duration.ofSeconds(60), List.of("trading-service"), Map.of()),
                decoder);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/v1/identity/me");
        request.addHeader("X-Internal-Service-Token", "signed-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Authentication> authentication = new AtomicReference<>();

        FilterChain chain = (servletRequest, servletResponse) ->
                authentication.set(SecurityContextHolder.getContext().getAuthentication());
        filter.doFilter(request, response, chain);

        assertThat(authentication.get()).isNotNull();
        assertThat(authentication.get().getName()).isEqualTo("trading-service");
        assertThat(authentication.get().getAuthorities())
                .extracting("authority")
                .contains("SERVICE_IDENTITY", "SERVICE_CALLER_TRADING_SERVICE",
                        "portfolio.reservations.funds.reserve", "SCOPE_portfolio.reservations.funds.reserve");
    }

    @Test
    void invalidServiceTokenDoesNotCreateServiceIdentity() throws Exception {
        JwtDecoder decoder = token -> null;
        InternalServiceAuthenticationFilter filter = new InternalServiceAuthenticationFilter(
                new InternalServiceAuthenticationProperties(true, "X-Internal-Service-Token",
                        "https://identity.example", "https://identity.example/jwks", "stockastic",
                        "identity-service", Duration.ofSeconds(60), List.of("trading-service"), Map.of()),
                decoder);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/internal/v1/identity/me");
        request.addHeader("X-Internal-Service-Token", "forged-token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new org.springframework.mock.web.MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
