package com.stockastic.tradingservice.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class CorrelationIdFilter extends OncePerRequestFilter {
    public static final String HEADER = "X-Correlation-Id";
    public static final String TRACE_HEADER = "X-Trace-Id";
    public static final String REQUEST_HEADER = "X-Request-Id";
    public static final String ATTRIBUTE = CorrelationIdFilter.class.getName() + ".correlationId";
    public static final String TRACE_ATTRIBUTE = CorrelationIdFilter.class.getName() + ".traceId";
    public static final String REQUEST_ATTRIBUTE = CorrelationIdFilter.class.getName() + ".requestId";
    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_REQUEST_ID = "requestId";
    private static final int MAX_LENGTH = 255;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String correlationId = request.getHeader(HEADER);
        if (!isUuid(correlationId)) {
            correlationId = UUID.randomUUID().toString();
        }
        String traceId = safeIdentifier(request.getHeader(TRACE_HEADER));
        String requestId = safeIdentifier(request.getHeader(REQUEST_HEADER));
        try (MDC.MDCCloseable ignored = MDC.putCloseable(MDC_CORRELATION_ID, correlationId)) {
            MDC.put(MDC_TRACE_ID, traceId);
            MDC.put(MDC_REQUEST_ID, requestId);
            request.setAttribute(ATTRIBUTE, correlationId);
            request.setAttribute(TRACE_ATTRIBUTE, traceId);
            request.setAttribute(REQUEST_ATTRIBUTE, requestId);
            response.setHeader(HEADER, correlationId);
            response.setHeader(TRACE_HEADER, traceId);
            response.setHeader(REQUEST_HEADER, requestId);
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_TRACE_ID);
            MDC.remove(MDC_REQUEST_ID);
        }
    }

    private boolean isUuid(String value) {
        try {
            UUID.fromString(value);
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private String safeIdentifier(String value) {
        if (value == null || value.isBlank() || value.length() > MAX_LENGTH
                || !value.matches("[A-Za-z0-9._:-]+")) {
            return UUID.randomUUID().toString();
        }
        return value;
    }
}
