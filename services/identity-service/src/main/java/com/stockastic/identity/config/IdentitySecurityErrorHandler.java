package com.stockastic.identity.config;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.identity.exception.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class IdentitySecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        response.setHeader("WWW-Authenticate", "Bearer");
        write(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED",
                "Authentication is required.", request);
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception) throws IOException {
        write(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN",
                "You are not authorized to access this resource.", request);
    }

    public void writeGatewayDenied(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        write(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN",
                "Requests must enter through the API Gateway.", request);
    }

    public void writeInternalAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        response.setHeader("WWW-Authenticate", "Bearer");
        write(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED",
                "The internal service identity is invalid.", request);
    }

    private void write(
            HttpServletResponse response,
            int status,
            String code,
            String message,
            HttpServletRequest request) throws IOException {
        String correlationId = correlationId(request);
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader(CorrelationIdFilter.HEADER_NAME, correlationId);
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                code,
                message,
                Instant.now().toString(),
                request.getRequestURI(),
                correlationId,
                List.of(),
                false));
    }

    private String correlationId(HttpServletRequest request) {
        Object attribute = request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTRIBUTE);
        if (attribute != null && StringUtils.hasText(attribute.toString())) {
            return attribute.toString();
        }
        String header = request.getHeader(CorrelationIdFilter.HEADER_NAME);
        return StringUtils.hasText(header) ? header : UUID.randomUUID().toString();
    }
}
