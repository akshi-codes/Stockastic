package com.stockastic.marketdata.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.dto.response.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
public class ApiSecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {
    private final ObjectMapper objectMapper;

    public ApiSecurityErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        write(response, HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", "Authentication is required.", request);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException exception) throws IOException {
        write(response, HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", "Access to this resource is forbidden.", request);
    }

    private void write(HttpServletResponse response, int status, String code, String message,
                       HttpServletRequest request) throws IOException {
        Object value = request.getAttribute(CorrelationId.REQUEST_ATTRIBUTE);
        String correlationId = value == null ? request.getHeader(CorrelationId.HEADER_NAME) : value.toString();
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(CorrelationId.HEADER_NAME, correlationId);
        objectMapper.writeValue(response.getOutputStream(),
                new ApiErrorResponse(java.time.Instant.now().toString(), status, code, message, correlationId, List.of(), false));
    }
}
