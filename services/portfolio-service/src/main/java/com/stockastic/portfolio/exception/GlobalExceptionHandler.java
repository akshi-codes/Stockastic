package com.stockastic.portfolio.exception;

import com.stockastic.portfolio.config.CorrelationIdFilter;
import com.stockastic.portfolio.constants.PortfolioServiceConstants;
import com.stockastic.portfolio.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        List<ErrorResponse.FieldErrorResponse> fieldErrors = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::toFieldError)
                .toList();

        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request validation failed", request,
                fieldErrors, false);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ErrorResponse> handleMethodValidation(
            HandlerMethodValidationException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Request validation failed", request,
                List.of(), false);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponse> handleUnreadableRequest(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "Request body is invalid", request,
                List.of(), false);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    ResponseEntity<ErrorResponse> handleMissingHeader(
            MissingRequestHeaderException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "A required request header is missing", request,
                List.of(new ErrorResponse.FieldErrorResponse(exception.getHeaderName(), "Header is required.")), false);
    }

    @ExceptionHandler(PortfolioAccountWalletException.class)
    ResponseEntity<ErrorResponse> handlePortfolioAccountWallet(
            PortfolioAccountWalletException exception,
            HttpServletRequest request) {
        HttpStatus status = switch (exception.code()) {
            case VALIDATION_ERROR -> HttpStatus.BAD_REQUEST;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case IDEMPOTENCY_CONFLICT, PORTFOLIO_INTEGRITY_CONFLICT -> HttpStatus.CONFLICT;
            case DEPENDENCY_UNAVAILABLE, TIMEOUT -> HttpStatus.SERVICE_UNAVAILABLE;
            case INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        List<ErrorResponse.FieldErrorResponse> fields = exception.fieldErrors().stream()
                .map(field -> new ErrorResponse.FieldErrorResponse(field.field(), field.message()))
                .toList();
        return response(status, exception.code().name(), exception.getMessage(), request,
                fields, exception.retryable());
    }

    @ExceptionHandler(PortfolioScaffoldNotFoundException.class)
    ResponseEntity<ErrorResponse> handleNotFound(
            PortfolioScaffoldNotFoundException exception,
            HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "PORTFOLIO_SCAFFOLD_NOT_FOUND", exception.getMessage(), request,
                List.of(), false);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> handleUnexpected(
            Exception exception,
            HttpServletRequest request) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred",
                request, List.of(), false);
    }

    private ErrorResponse.FieldErrorResponse toFieldError(FieldError error) {
        return new ErrorResponse.FieldErrorResponse(error.getField(), error.getDefaultMessage());
    }

    private ResponseEntity<ErrorResponse> response(
            HttpStatus status,
            String code,
            String message,
            HttpServletRequest request,
            List<ErrorResponse.FieldErrorResponse> fieldErrors,
            boolean retryable) {
        String correlationId = (String) request.getAttribute(CorrelationIdFilter.CORRELATION_REQUEST_ATTRIBUTE);
        if (correlationId == null || correlationId.isBlank()) {
            correlationId = request.getHeader(
                    PortfolioServiceConstants.X_CORRELATION_ID_HEADER);
        }
        return ResponseEntity.status(status).body(new ErrorResponse(
                Instant.now(),
                request.getRequestURI(),
                code,
                message,
                correlationId,
                fieldErrors,
                retryable));
    }
}
