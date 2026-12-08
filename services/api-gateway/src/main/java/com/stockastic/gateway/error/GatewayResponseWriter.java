package com.stockastic.gateway.error;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.gateway.filter.CorrelationIdWebFilter;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
public class GatewayResponseWriter {

    private final ObjectMapper objectMapper;

    public GatewayResponseWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Mono<Void> write(
            ServerWebExchange exchange,
            HttpStatus status,
            String code,
            String message,
            boolean retryable) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.empty();
        }
        String correlationId = correlationId(exchange);
        ErrorEnvelope body = new ErrorEnvelope(java.time.Instant.now().toString(), status.value(), code, message,
                correlationId, List.of(), retryable);
        byte[] json;
        try {
            json = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException exception) {
            json = ("{\"timestamp\":\"" + java.time.Instant.now() + "\",\"status\":500,\"code\":\"INTERNAL_ERROR\",\"message\":\"An unexpected error occurred.\","
                    + "\"correlationId\":\"" + correlationId + "\",\"fieldErrors\":[],\"retryable\":true}")
                    .getBytes(StandardCharsets.UTF_8);
        }
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().getHeaders().setContentLength(json.length);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(json);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    public String correlationId(ServerWebExchange exchange) {
        Object value = exchange.getAttribute(CorrelationIdWebFilter.CORRELATION_ID_ATTRIBUTE);
        return value == null ? "unknown" : value.toString();
    }
}
