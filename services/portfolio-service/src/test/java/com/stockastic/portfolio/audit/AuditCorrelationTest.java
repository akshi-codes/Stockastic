package com.stockastic.portfolio.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuditCorrelationTest {

    private final AuditCorrelationContextResolver resolver = new AuditCorrelationContextResolver();

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void preservesCorrelationTraceAndRequestIdentifiers() {
        UUID correlationId = UUID.randomUUID();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Correlation-Id", correlationId.toString());
        request.addHeader("X-Trace-Id", "trace-abc");
        request.addHeader("X-Request-Id", "request-123");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        AuditCorrelationContext context = resolver.current();

        assertThat(context.correlationId()).isEqualTo(correlationId);
        assertThat(context.traceId()).isEqualTo("trace-abc");
        assertThat(context.requestId()).isEqualTo("request-123");
    }

    @Test
    void generatesSafeIdentifiersWhenUpstreamValuesAreInvalidOrMissing() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Correlation-Id", "not-a-uuid");
        request.addHeader("X-Trace-Id", "Bearer secret-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        AuditCorrelationContext context = resolver.current();

        assertThat(context.correlationId()).isNotNull();
        assertThat(context.traceId()).matches("[0-9a-f-]{36}");
        assertThat(context.requestId()).matches("[0-9a-f-]{36}");
    }
}
