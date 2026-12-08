package com.stockastic.portfolio.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.portfolio.constants.PortfolioServiceConstants;
import com.stockastic.portfolio.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Component
public class SecurityErrorWriter {

    private final ObjectMapper objectMapper;

    public SecurityErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper.findAndRegisterModules();
    }

    public void write(HttpServletResponse response, HttpServletRequest request, int status,
                      String code, String message) throws IOException {
        String correlationId = (String) request.getAttribute(CorrelationIdFilter.CORRELATION_REQUEST_ATTRIBUTE);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = request.getHeader(
                    PortfolioServiceConstants.X_CORRELATION_ID_HEADER);
        }
        response.setStatus(status);
        response.setContentType("application/json");
        if (correlationId != null && !correlationId.isBlank()) {
            response.setHeader(
                    PortfolioServiceConstants.X_CORRELATION_ID_HEADER,
                    correlationId);
        }
        objectMapper.writeValue(response.getOutputStream(), new ErrorResponse(
                Instant.now(), request.getRequestURI(), code, message, correlationId, List.of(), false));
    }
}
