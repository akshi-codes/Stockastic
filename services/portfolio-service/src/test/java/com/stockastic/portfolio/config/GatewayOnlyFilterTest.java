package com.stockastic.portfolio.config;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class GatewayOnlyFilterTest {

    private final SecurityErrorWriter errorWriter = new SecurityErrorWriter(
            new com.fasterxml.jackson.databind.ObjectMapper());

    @Test
    void rejectsSpoofedGatewayProofWithSafeEnvelope() throws Exception {
        var filter = new GatewayOnlyFilter(
                new GatewayAccessProperties(true, "X-Gateway-Request", "expected-proof", "api-gateway"),
                errorWriter);
        var request = new MockHttpServletRequest("GET", "/api/v1/portfolio/wallet");
        request.addHeader("X-Gateway-Request", "spoofed-proof");
        request.addHeader("X-Authenticated-Service", "api-gateway");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("FORBIDDEN").doesNotContain("spoofed-proof");
    }

    @Test
    void acceptsConfiguredGatewayProofAndMarker() throws Exception {
        var filter = new GatewayOnlyFilter(
                new GatewayAccessProperties(true, "X-Gateway-Request", "expected-proof", "api-gateway"),
                errorWriter);
        var request = new MockHttpServletRequest("GET", "/api/v1/portfolio/wallet");
        request.addHeader("X-Gateway-Request", "expected-proof");
        request.addHeader("X-Authenticated-Service", "api-gateway");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void internalRequestsPassToTheInternalJwtBoundaryWithoutGatewayProof() throws Exception {
        var filter = new GatewayOnlyFilter(
                new GatewayAccessProperties(false, "X-Gateway-Request", "expected-proof", "api-gateway"),
                errorWriter);
        var request = new MockHttpServletRequest("GET", "/internal/v1/portfolio/reservations/1");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(200);
    }
}
