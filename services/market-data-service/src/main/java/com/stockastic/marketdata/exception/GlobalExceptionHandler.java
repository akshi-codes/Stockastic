package com.stockastic.marketdata.exception;

import com.stockastic.marketdata.config.CorrelationId;
import com.stockastic.marketdata.constants.QuoteErrorConstants;
import com.stockastic.marketdata.dto.response.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception,
                                                       HttpServletRequest request) {
        List<ApiErrorResponse.FieldErrorResponse> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError).toList();
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "One or more fields are invalid.", request,
                errors, false);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException exception,
                                                                HttpServletRequest request) {
        List<ApiErrorResponse.FieldErrorResponse> errors = exception.getConstraintViolations().stream()
                .map(v -> new ApiErrorResponse.FieldErrorResponse(v.getPropertyPath().toString(), "INVALID",
                        v.getMessage())).toList();
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "One or more fields are invalid.", request,
                errors, false);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiErrorResponse> handleMalformedRequest(Exception exception, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", "The request could not be read.", request,
                List.of(), false);
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    ResponseEntity<ApiErrorResponse> handleMissingHeader(MissingRequestHeaderException exception,
                                                           HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "A required header is missing.", request,
                List.of(new ApiErrorResponse.FieldErrorResponse(exception.getHeaderName(), "REQUIRED", "Header is required.")), false);
    }

//    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
//    ResponseEntity<ApiErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException exception,
//                                                              HttpServletRequest request) {
//        return response(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
//                "The HTTP method is not supported for this endpoint.", request, List.of(), false);
//    }

    @ExceptionHandler(InternalContractException.class)
    ResponseEntity<ApiErrorResponse> handleInternalContract(InternalContractException exception,
                                                              HttpServletRequest request) {
        List<ApiErrorResponse.FieldErrorResponse> errors = exception.field() == null ? List.of() :
                List.of(new ApiErrorResponse.FieldErrorResponse(exception.field(), exception.code(), exception.getMessage()));
        return response(HttpStatus.BAD_REQUEST, exception.code(), exception.getMessage(), request, errors, false);
    }

    @ExceptionHandler(PersistenceNotConfiguredException.class)
    ResponseEntity<ApiErrorResponse> handlePersistenceNotConfigured(PersistenceNotConfiguredException exception,
                                                                     HttpServletRequest request) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, "MARKET_DATA_PERSISTENCE_NOT_CONFIGURED",
                exception.getMessage(), request, List.of(), true);
    }

    @ExceptionHandler(StockNotFoundException.class)
    ResponseEntity<ApiErrorResponse> handleNotFound(StockNotFoundException exception, HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, "MARKET_DATA_STOCK_NOT_FOUND", exception.getMessage(), request,
                List.of(), false);
    }

    @ExceptionHandler(InvalidSymbolException.class)
    ResponseEntity<ApiErrorResponse> handleInvalidSymbol(InvalidSymbolException exception, HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, QuoteErrorConstants.INVALID_SYMBOL, exception.getMessage(), request,
                List.of(new ApiErrorResponse.FieldErrorResponse("symbol", QuoteErrorConstants.INVALID_SYMBOL,
                        exception.getMessage())), false);
    }

    @ExceptionHandler(QuoteStockNotFoundException.class)
    ResponseEntity<ApiErrorResponse> handleQuoteStockNotFound(QuoteStockNotFoundException exception,
                                                               HttpServletRequest request) {
        return response(HttpStatus.NOT_FOUND, QuoteErrorConstants.STOCK_NOT_FOUND, exception.getMessage(), request,
                List.of(), false);
    }

    @ExceptionHandler(MalformedProviderResponseException.class)
    ResponseEntity<ApiErrorResponse> handleMalformedProvider(MalformedProviderResponseException exception,
                                                              HttpServletRequest request) {
        return response(HttpStatus.BAD_GATEWAY, QuoteErrorConstants.MALFORMED_PROVIDER_RESPONSE,
                exception.getMessage(), request, List.of(), false);
    }

    @ExceptionHandler(MarketDataUnavailableException.class)
    ResponseEntity<ApiErrorResponse> handleMarketDataUnavailable(MarketDataUnavailableException exception,
                                                                  HttpServletRequest request) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, QuoteErrorConstants.MARKET_DATA_UNAVAILABLE,
                exception.getMessage(), request, List.of(), true);
    }

    @ExceptionHandler(ProviderUnavailableException.class)
    ResponseEntity<ApiErrorResponse> handleProviderUnavailable(ProviderUnavailableException exception,
                                                                HttpServletRequest request) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, QuoteErrorConstants.PROVIDER_UNAVAILABLE,
                exception.getMessage(), request, List.of(), true);
    }

    @ExceptionHandler(QuoteRefreshTimeoutException.class)
    ResponseEntity<ApiErrorResponse> handleQuoteRefreshTimeout(QuoteRefreshTimeoutException exception,
                                                                HttpServletRequest request) {
        return response(HttpStatus.SERVICE_UNAVAILABLE, QuoteErrorConstants.QUOTE_REFRESH_TIMEOUT,
                exception.getMessage(), request, List.of(), true);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred.",
                request, List.of(), true);
    }

    private ApiErrorResponse.FieldErrorResponse toFieldError(FieldError error) {
        return new ApiErrorResponse.FieldErrorResponse(error.getField(), "INVALID", error.getDefaultMessage());
    }

    private ResponseEntity<ApiErrorResponse> response(HttpStatus status, String code, String message,
                                                      HttpServletRequest request,
                                                      List<ApiErrorResponse.FieldErrorResponse> fieldErrors,
                                                      boolean retryable) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(java.time.Instant.now().toString(), status.value(), code,
                message, correlationId(request), fieldErrors, retryable));
    }

    private String correlationId(HttpServletRequest request) {
        Object value = request.getAttribute(CorrelationId.REQUEST_ATTRIBUTE);
        return value == null ? request.getHeader(CorrelationId.HEADER_NAME) : value.toString();
    }
}
