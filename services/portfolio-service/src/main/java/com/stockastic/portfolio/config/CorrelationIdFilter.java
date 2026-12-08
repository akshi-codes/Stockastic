package com.stockastic.portfolio.config;

import com.stockastic.portfolio.constants.PortfolioServiceConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationIdFilter extends OncePerRequestFilter {

    public static final String CORRELATION_REQUEST_ATTRIBUTE = CorrelationIdFilter.class.getName() + ".correlationId";
    public static final String TRACE_REQUEST_ATTRIBUTE = CorrelationIdFilter.class.getName() + ".traceId";
    public static final String REQUEST_REQUEST_ATTRIBUTE = CorrelationIdFilter.class.getName() + ".requestId";
    private static final String MDC_KEY = "correlationId";
    private static final String TRACE_MDC_KEY = "traceId";
    private static final String REQUEST_MDC_KEY = "requestId";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String correlationId = validUuidOrNew(
                request.getHeader(PortfolioServiceConstants.X_CORRELATION_ID_HEADER));
        String traceId = safeOpaqueIdOrNew(
                request.getHeader(PortfolioServiceConstants.X_TRACE_ID_HEADER));
        String requestId = safeOpaqueIdOrNew(
                request.getHeader(PortfolioServiceConstants.X_REQUEST_ID_HEADER));

        request.setAttribute(CORRELATION_REQUEST_ATTRIBUTE, correlationId);
        request.setAttribute(TRACE_REQUEST_ATTRIBUTE, traceId);
        request.setAttribute(REQUEST_REQUEST_ATTRIBUTE, requestId);
        response.setHeader(
                PortfolioServiceConstants.X_CORRELATION_ID_HEADER,
                correlationId);
        try (MDC.MDCCloseable ignored = MDC.putCloseable(MDC_KEY, correlationId);
             MDC.MDCCloseable ignoredTrace = MDC.putCloseable(TRACE_MDC_KEY, traceId);
             MDC.MDCCloseable ignoredRequest = MDC.putCloseable(REQUEST_MDC_KEY, requestId)) {
            filterChain.doFilter(request, response);
        }
    }

    private String validUuidOrNew(String value) {
        try {
            return value == null ? UUID.randomUUID().toString() : UUID.fromString(value).toString();
        } catch (IllegalArgumentException exception) {
            return UUID.randomUUID().toString();
        }
    }

    private String safeOpaqueIdOrNew(String value) {
        return value != null && value.matches("[A-Za-z0-9._:-]{1,255}")
                ? value
                : UUID.randomUUID().toString();
    }
}
