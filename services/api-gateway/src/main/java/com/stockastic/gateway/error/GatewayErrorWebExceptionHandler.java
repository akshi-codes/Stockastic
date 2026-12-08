package com.stockastic.gateway.error;

import java.net.ConnectException;
import java.util.concurrent.TimeoutException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ResponseStatusException;

import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GatewayErrorWebExceptionHandler implements ErrorWebExceptionHandler {

    private final GatewayResponseWriter responseWriter;

    public GatewayErrorWebExceptionHandler(GatewayResponseWriter responseWriter) {
        this.responseWriter = responseWriter;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable throwable) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(throwable);
        }
        HttpStatus status = statusFor(throwable);
        String code = status == HttpStatus.SERVICE_UNAVAILABLE ? "DEPENDENCY_UNAVAILABLE"
                : status == HttpStatus.NOT_FOUND ? "NOT_FOUND" : "INTERNAL_ERROR";
        String message = status == HttpStatus.SERVICE_UNAVAILABLE
                ? "A downstream service is temporarily unavailable."
                : status == HttpStatus.NOT_FOUND
                ? "The requested resource was not found."
                : "An unexpected error occurred.";
        return responseWriter.write(exchange, status, code, message, status.is5xxServerError());
    }

    private HttpStatus statusFor(Throwable throwable) {
        if (hasCause(throwable, ConnectException.class)
                || hasCause(throwable, TimeoutException.class)
                || hasCause(throwable, WebClientRequestException.class)
                || throwable.getClass().getName().equals("org.springframework.cloud.gateway.support.NotFoundException")) {
            return HttpStatus.SERVICE_UNAVAILABLE;
        }
        if (throwable instanceof ResponseStatusException responseStatusException) {
            HttpStatusCode code = responseStatusException.getStatusCode();
            return HttpStatus.resolve(code.value()) == null ? HttpStatus.INTERNAL_SERVER_ERROR
                    : HttpStatus.resolve(code.value());
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private boolean hasCause(Throwable throwable, Class<? extends Throwable> type) {
        Throwable current = throwable;
        while (current != null) {
            if (type.isInstance(current)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
