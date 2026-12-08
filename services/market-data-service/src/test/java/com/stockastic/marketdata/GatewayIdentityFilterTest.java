package com.stockastic.marketdata;

import com.stockastic.marketdata.config.ApiSecurityErrorHandler;
import com.stockastic.marketdata.config.GatewayIdentityFilter;
import com.stockastic.marketdata.config.MarketDataProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayIdentityFilterTest {
    private GatewayIdentityFilter filter;

    @BeforeEach
    void setUp() {
        MarketDataProperties properties = TestMarketDataProperties.configured();
        MarketDataProperties.Security.GatewayIdentity identity = properties.getSecurity().getGatewayIdentity();
        identity.setEnabled(true);
        identity.setToken("test-token");
        identity.setHeaderName("X-Gateway-Request");
        identity.setServiceName("api-gateway");
        filter = new GatewayIdentityFilter(properties, new ApiSecurityErrorHandler(new com.fasterxml.jackson.databind.ObjectMapper()));
    }

    @Test
    void rejectsMissingGatewayProofWithoutLeakingCredentials() throws Exception {
        MockHttpServletRequest request = request();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("UNAUTHORIZED")
                .doesNotContain("test-token");
    }

    @Test
    void acceptsOnlyConfiguredGatewayProof() throws Exception {
        MockHttpServletRequest request = request();
        request.addHeader("X-Gateway-Request", "test-token");
        request.addHeader("X-Authenticated-Service", "api-gateway");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(request.getAttribute("stockastic.gatewayAuthenticated")).isEqualTo(Boolean.TRUE);
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/market/stocks");
        request.setAttribute("stockastic.correlationId", "corr-test");
        return request;
    }
}
