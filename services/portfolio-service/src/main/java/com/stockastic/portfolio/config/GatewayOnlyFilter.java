package com.stockastic.portfolio.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.util.StringUtils;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class GatewayOnlyFilter extends OncePerRequestFilter {

    private final GatewayAccessProperties gatewayAccessProperties;
    private final SecurityErrorWriter errorWriter;

    public GatewayOnlyFilter(GatewayAccessProperties gatewayAccessProperties, SecurityErrorWriter errorWriter) {
        this.gatewayAccessProperties = gatewayAccessProperties;
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        boolean internalRequest = request.getRequestURI().startsWith("/internal/v1/");
        boolean boundaryRequest = request.getRequestURI().startsWith("/api/") || internalRequest;
        boolean validProof = validGatewayProof(request);
        if (!internalRequest && gatewayAccessProperties.enforced() && boundaryRequest && !validProof) {
            errorWriter.write(response, request, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN",
                    "The request is not authorized for this service.");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean validGatewayProof(HttpServletRequest request) {
        String supplied = request.getHeader(gatewayAccessProperties.headerName());
        String expected = gatewayAccessProperties.token();
        String marker = request.getHeader("X-Authenticated-Service");
        return StringUtils.hasText(supplied) && StringUtils.hasText(expected)
                && MessageDigest.isEqual(supplied.getBytes(StandardCharsets.UTF_8),
                        expected.getBytes(StandardCharsets.UTF_8))
                && StringUtils.hasText(marker)
                && marker.equals(gatewayAccessProperties.serviceName());
    }
}
