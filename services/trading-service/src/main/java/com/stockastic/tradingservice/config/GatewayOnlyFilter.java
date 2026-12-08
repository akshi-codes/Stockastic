package com.stockastic.tradingservice.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/** Rejects direct service access unless the request carries the Gateway's trusted proof. */
final class GatewayOnlyFilter extends OncePerRequestFilter {

    private final SecurityProperties properties;
    private final TradingSecurityErrorHandler errorHandler;

    GatewayOnlyFilter(SecurityProperties properties, TradingSecurityErrorHandler errorHandler) {
        this.properties = properties;
        this.errorHandler = errorHandler;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String requestUri = request.getRequestURI();
        boolean internalRequest = requestUri.startsWith("/internal/v1/");
        boolean publicHealth = request.getRequestURI().startsWith("/actuator/health/")
                || request.getRequestURI().equals("/internal/v1/trading/health")
                || request.getRequestURI().startsWith("/internal/openapi/")
                || request.getRequestURI().startsWith("/internal/swagger-ui/");
        boolean boundaryRequest = requestUri.startsWith("/api/") || internalRequest;
        boolean proofRequired = !internalRequest && properties.gatewayOnly() && boundaryRequest;

        if (proofRequired && !publicHealth && !validGatewayProof(request)) {
            errorHandler.write(response, request, HttpServletResponse.SC_FORBIDDEN,
                    "FORBIDDEN", "The request is not authorized for this service.");
            return;
        }
        filterChain.doFilter(request, response);
    }

    boolean validGatewayProof(HttpServletRequest request) {
        SecurityProperties.Gateway gateway = properties.gateway();
        if (gateway == null) {
            return false;
        }
        String supplied = request.getHeader(gateway.headerName());
        String marker = request.getHeader(gateway.markerHeader());
        return StringUtils.hasText(supplied)
                && StringUtils.hasText(gateway.token())
                && MessageDigest.isEqual(
                        supplied.getBytes(StandardCharsets.UTF_8),
                        gateway.token().getBytes(StandardCharsets.UTF_8))
                && StringUtils.hasText(marker)
                && MessageDigest.isEqual(
                        marker.getBytes(StandardCharsets.UTF_8),
                        gateway.serviceName().getBytes(StandardCharsets.UTF_8));
    }
}
