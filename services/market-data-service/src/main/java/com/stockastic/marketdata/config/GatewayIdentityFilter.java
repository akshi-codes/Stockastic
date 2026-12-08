package com.stockastic.marketdata.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Enforces the shared Gateway proof at the service boundary when enabled. */
@Component
public class GatewayIdentityFilter extends OncePerRequestFilter {
    static final String AUTHENTICATED_ATTRIBUTE = "stockastic.gatewayAuthenticated";
    private final MarketDataProperties properties;
    private final ApiSecurityErrorHandler errorHandler;

    public GatewayIdentityFilter(MarketDataProperties properties, ApiSecurityErrorHandler errorHandler) {
        this.properties = properties;
        this.errorHandler = errorHandler;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!properties.getSecurity().getGatewayIdentity().isEnabled()) return true;
        String path = request.getRequestURI();
        return path.startsWith("/actuator/") || path.equals("/internal/health/readiness")
                || path.startsWith("/internal/v1/")
                || path.startsWith("/v3/api-docs") || path.startsWith("/swagger-ui");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        MarketDataProperties.Security.GatewayIdentity identity = properties.getSecurity().getGatewayIdentity();
        String supplied = request.getHeader(identity.getHeaderName());
        String service = request.getHeader("X-Authenticated-Service");
        boolean valid = StringUtils.hasText(supplied) && StringUtils.hasText(service)
                && service.equals(identity.getServiceName())
                && MessageDigest.isEqual(supplied.getBytes(StandardCharsets.UTF_8),
                identity.getToken().getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            errorHandler.commence(request, response, new BadCredentialsException("Gateway identity is required."));
            return;
        }
        request.setAttribute(AUTHENTICATED_ATTRIBUTE, Boolean.TRUE);
        filterChain.doFilter(request, response);
    }
}
