package com.stockastic.tradingservice.exception;

import com.stockastic.tradingservice.config.CorrelationIdFilter;
import com.stockastic.tradingservice.audit.AuditActorResolver;
import com.stockastic.tradingservice.audit.AuditContext;
import com.stockastic.tradingservice.audit.AuditEventRequest;
import com.stockastic.tradingservice.audit.AuditEventService;
import com.stockastic.tradingservice.audit.AuditOutcome;
import com.stockastic.tradingservice.audit.TradingAuditAction;
import com.stockastic.tradingservice.dto.response.ApiErrorResponse;
import com.stockastic.tradingservice.integration.DependencyUnavailableException;
import com.stockastic.tradingservice.security.UnauthenticatedSubjectException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.servlet.NoHandlerFoundException;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final ObjectProvider<AuditEventService> auditEventServiceProvider;
    private final AuditActorResolver auditActorResolver;

    public GlobalExceptionHandler() {
        this.auditEventServiceProvider = null;
        this.auditActorResolver = new AuditActorResolver();
    }

    @org.springframework.beans.factory.annotation.Autowired
    public GlobalExceptionHandler(ObjectProvider<AuditEventService> auditEventServiceProvider, AuditActorResolver auditActorResolver) {
        this.auditEventServiceProvider = auditEventServiceProvider;
        this.auditActorResolver = auditActorResolver;
    }

    @ExceptionHandler(InvalidTradeOrderException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    ApiErrorResponse handleBusiness(InvalidTradeOrderException exception, HttpServletRequest request) {
        return error("INVALID_TRADE_ORDER", exception.getMessage(), request, List.of(), false);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiErrorResponse handleValidation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        recordValidationFailure(request);
        List<ApiErrorResponse.FieldError> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new ApiErrorResponse.FieldError(
                        fieldError.getField(),
                        validationCode(fieldError.getCode()),
                        Objects.requireNonNullElse(fieldError.getDefaultMessage(), "Invalid value")))
                .sorted(Comparator.comparing(ApiErrorResponse.FieldError::field))
                .toList();
        return error("VALIDATION_ERROR", "One or more fields are invalid.", request, fieldErrors, false);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ApiErrorResponse handleUnreadableMessage(HttpMessageNotReadableException exception, HttpServletRequest request) {
        recordValidationFailure(request);
        return error("VALIDATION_ERROR", "Request body is invalid or contains an unknown field.", request, List.of(), false);
    }

    @ExceptionHandler(UnauthenticatedSubjectException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    ApiErrorResponse handleUnauthenticated(UnauthenticatedSubjectException exception, HttpServletRequest request) {
        return error("UNAUTHORIZED", "Authentication is required.", request, List.of(), false);
    }

    @ExceptionHandler(EligibilityBusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleEligibilityBusiness(EligibilityBusinessException exception,
                                                                       HttpServletRequest request) {
        return ResponseEntity.status(exception.status()).body(error(exception.code(),
                safeMessage(exception.code(), exception.getMessage()), request, exception.fieldErrors(), exception.retryable()));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiErrorResponse handleNotFound(NoResourceFoundException exception, HttpServletRequest request) {
        return error("NOT_FOUND", "The requested resource was not found.", request, List.of(), false);
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiErrorResponse handleMissingHandler(NoHandlerFoundException exception, HttpServletRequest request) {
        return error("NOT_FOUND", "The requested resource was not found.", request, List.of(), false);
    }

    @ExceptionHandler(DependencyUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    ApiErrorResponse handleDependencyUnavailable(DependencyUnavailableException exception,
                                                 HttpServletRequest request) {
        return error("ELIGIBILITY_DEPENDENCY_UNAVAILABLE",
                "Eligibility information is temporarily unavailable. Please try again.",
                request, List.of(), true);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    ApiErrorResponse handleUnexpected(Exception exception, HttpServletRequest request) {
        return error("INTERNAL_ERROR", "The request could not be completed safely.", request, List.of(), false);
    }

    private void recordValidationFailure(HttpServletRequest request) {
        if (auditEventServiceProvider == null || request.getRequestURI() == null
                || !request.getRequestURI().contains("/trading/orders")) {
            return;
        }
        var actor = auditActorResolver.resolve();
        auditEventServiceProvider.ifAvailable(service -> service.recordFailure(new AuditEventRequest(
                TradingAuditAction.ORDER_VALIDATION_FAILED,
                actor.type(),
                actor.id(),
                null,
                AuditOutcome.FAILURE,
                "VALIDATION_FAILED",
                AuditContext.from(request),
                null,
                java.util.Map.of("status", "REJECTED"),
                java.util.Map.of("operation", "order.submit", "transport", "rest"),
                Instant.now())));
    }

    private ApiErrorResponse error(String code, String message, HttpServletRequest request,
                                   List<ApiErrorResponse.FieldError> fieldErrors, boolean retryable) {
        Object correlationId = request.getAttribute(CorrelationIdFilter.ATTRIBUTE);
        String correlation = correlationId == null ? request.getHeader(CorrelationIdFilter.HEADER) : correlationId.toString();
        if (correlation == null || correlation.isBlank()) {
            correlation = UUID.randomUUID().toString();
        }
        return new ApiErrorResponse(code, message, Instant.now(), request.getRequestURI(), correlation, fieldErrors, retryable);
    }

    private String validationCode(String code) {
        if (code == null || code.isBlank()) {
            return "INVALID_VALUE";
        }
        return switch (code.toUpperCase(Locale.ROOT)) {
            case "NOTNULL", "NOTBLANK", "NOTEMPTY" -> "REQUIRED";
            case "POSITIVE", "DECIMALMIN", "MIN" -> "MUST_BE_POSITIVE";
            case "SIZE" -> "INVALID_LENGTH";
            default -> code.toUpperCase(Locale.ROOT);
        };
    }

    private String safeMessage(String code, String message) {
        return switch (code == null ? "" : code) {
            case "TRADING_ACCOUNT_INELIGIBLE" -> "The investor account is not eligible for trading.";
            case "STOCK_NOT_TRADABLE" -> "The requested stock is not tradable.";
            case "STOCK_NOT_FOUND" -> "The requested stock could not be found.";
            case "ELIGIBILITY_STATE_CONFLICT" -> "Eligibility cannot be evaluated right now.";
            default -> message == null || message.isBlank() ? "The request cannot be accepted." :
                    "The request cannot be accepted.";
        };
    }
}
