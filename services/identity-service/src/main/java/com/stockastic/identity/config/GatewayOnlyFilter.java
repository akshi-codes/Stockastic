package com.stockastic.identity.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
public class GatewayOnlyFilter extends OncePerRequestFilter {

    private final GatewayAccessProperties gatewayAccessProperties;
    private final IdentitySecurityErrorHandler errorHandler;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, java.io.IOException {
        if (!gatewayAccessProperties.onlyEnabled()
                || !request.getRequestURI().startsWith(request.getContextPath() + "/api/v1/")) {
            filterChain.doFilter(request, response);
            return;
        }

        String configuredValue = gatewayAccessProperties.requiredValue();
        String suppliedValue = request.getHeader(gatewayAccessProperties.headerName());
        boolean valid = StringUtils.hasText(configuredValue)
                && StringUtils.hasText(suppliedValue)
                && MessageDigest.isEqual(
                configuredValue.getBytes(StandardCharsets.UTF_8),
                suppliedValue.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            errorHandler.writeGatewayDenied(request, response);
            return;
        }
        filterChain.doFilter(request, response);
    }
}
