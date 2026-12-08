package com.stockastic.portfolio.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void preservesGatewayCorrelationIdOnRequestAndResponse() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        String correlationId = "11111111-1111-1111-1111-111111111111";
        request.addHeader("X-Correlation-Id", correlationId);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("X-Correlation-Id")).isEqualTo(correlationId);
        assertThat(request.getAttribute(CorrelationIdFilter.CORRELATION_REQUEST_ATTRIBUTE))
                .isEqualTo(correlationId);
    }

    @Test
    void createsCorrelationIdWhenGatewayDidNotProvideOne() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("X-Correlation-Id")).isNotBlank();
        assertThat(request.getAttribute(CorrelationIdFilter.CORRELATION_REQUEST_ATTRIBUTE))
                .isEqualTo(response.getHeader("X-Correlation-Id"));
    }
}
