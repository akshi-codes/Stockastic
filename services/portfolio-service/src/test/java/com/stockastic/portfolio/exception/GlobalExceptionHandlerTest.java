package com.stockastic.portfolio.exception;

import com.stockastic.portfolio.config.CorrelationIdFilter;
import com.stockastic.portfolio.dto.response.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.MethodArgumentNotValidException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    @Test
    void includesGeneratedCorrelationIdInErrorEnvelope() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/portfolio/scaffold");
        request.setAttribute(CorrelationIdFilter.CORRELATION_REQUEST_ATTRIBUTE, "generated-correlation-id");
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        ErrorResponse response = handler.handleUnreadableRequest(null, request).getBody();

        assertThat(response).isNotNull();
        assertThat(response.code()).isEqualTo("MALFORMED_REQUEST");
        assertThat(response.path()).isEqualTo("/api/v1/portfolio/scaffold");
        assertThat(response.correlationId()).isEqualTo("generated-correlation-id");
        assertThat(response.fieldErrors()).isEmpty();
    }
}
