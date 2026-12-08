package com.stockastic.marketdata.audit;

import com.stockastic.marketdata.config.CorrelationId;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuditCorrelationTest {
    @Test
    void preservesInboundCorrelationAndRequestTraceIdentifiers() {
        UUID correlation = UUID.randomUUID();
        var request = new MockHttpServletRequest();
        request.setAttribute(CorrelationId.REQUEST_ATTRIBUTE, correlation.toString());
        request.addHeader("X-Trace-Id", "trace-42");
        request.addHeader("X-Request-Id", "request-42");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, new MockHttpServletResponse()));
        try {
            var context = new AuditRequestContext();
            assertThat(context.correlationId()).isEqualTo(correlation);
            assertThat(context.traceId()).isEqualTo("trace-42");
            assertThat(context.requestId()).isEqualTo("request-42");
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }
}
