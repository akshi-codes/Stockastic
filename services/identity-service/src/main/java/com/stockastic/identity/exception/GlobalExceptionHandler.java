package com.stockastic.identity.exception;

import java.time.Instant;
import java.util.List;

import com.stockastic.identity.config.CorrelationIdFilter;
import com.stockastic.identity.config.RefreshCookieFactory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.beans.factory.annotation.Autowired;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private final RefreshCookieFactory refreshCookieFactory;

    public GlobalExceptionHandler() {
        this.refreshCookieFactory = null;
    }

    @Autowired
    public GlobalExceptionHandler(RefreshCookieFactory refreshCookieFactory) {
        this.refreshCookieFactory = refreshCookieFactory;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ResponseEntity<ApiErrorResponse> handleInvalidCredentials(InvalidCredentialsException exception, HttpServletRequest request) {
        return response(HttpStatus.UNAUTHORIZED, error("INVALID_CREDENTIALS", exception.getMessage(), request, false));
    }

    @ExceptionHandler(LoginRateLimitedException.class)
    ResponseEntity<ApiErrorResponse> handleRateLimited(LoginRateLimitedException exception, HttpServletRequest request) {
        return response(HttpStatus.TOO_MANY_REQUESTS, error("RATE_LIMITED", exception.getMessage(), request, true));
    }

    @ExceptionHandler(AuthenticationUnavailableException.class)
    ResponseEntity<ApiErrorResponse> handleUnavailable(AuthenticationUnavailableException exception, HttpServletRequest request) {
        return noStore(HttpStatus.SERVICE_UNAVAILABLE, error("AUTHENTICATION_UNAVAILABLE", exception.getMessage(), request, true));
    }

    @ExceptionHandler(InvalidRefreshRequestException.class)
    ResponseEntity<ApiErrorResponse> handleInvalidRefreshRequest(
            InvalidRefreshRequestException exception,
            HttpServletRequest request) {
        return noStore(HttpStatus.BAD_REQUEST, error("INVALID_REQUEST", exception.getMessage(), request, false));
    }

    @ExceptionHandler(RefreshOriginDeniedException.class)
    ResponseEntity<ApiErrorResponse> handleRefreshOriginDenied(
            RefreshOriginDeniedException exception,
            HttpServletRequest request) {
        return noStore(HttpStatus.FORBIDDEN, error("FORBIDDEN", exception.getMessage(), request, false));
    }

    @ExceptionHandler(SessionInvalidException.class)
    ResponseEntity<ApiErrorResponse> handleSessionInvalid(SessionInvalidException exception, HttpServletRequest request) {
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(org.springframework.http.HttpHeaders.CACHE_CONTROL, "no-store")
                .header(org.springframework.http.HttpHeaders.PRAGMA, "no-cache");
        if (refreshCookieFactory != null) {
            response.header(org.springframework.http.HttpHeaders.SET_COOKIE, refreshCookieFactory.expired().toString());
        }
        return response.body(error("SESSION_INVALID", exception.getMessage(), request, false));
    }

    @ExceptionHandler(CurrentUserUnauthorizedException.class)
    ResponseEntity<ApiErrorResponse> handleCurrentUserUnauthorized(
            CurrentUserUnauthorizedException exception,
            HttpServletRequest request) {
        return noStore(HttpStatus.UNAUTHORIZED, error("UNAUTHORIZED", exception.getMessage(), request, false));
    }

    @ExceptionHandler(CurrentUserForbiddenException.class)
    ResponseEntity<ApiErrorResponse> handleCurrentUserForbidden(
            CurrentUserForbiddenException exception,
            HttpServletRequest request) {
        return noStore(HttpStatus.FORBIDDEN, error("FORBIDDEN", exception.getMessage(), request, false));
    }

    @ExceptionHandler(DuplicateRegistrationException.class)
    ResponseEntity<ApiErrorResponse> handleDuplicate(
            DuplicateRegistrationException exception,
            HttpServletRequest request) {
        return response(HttpStatus.CONFLICT, new ApiErrorResponse(
                "DUPLICATE_REGISTRATION",
                exception.getMessage(),
                Instant.now().toString(),
                request.getRequestURI(),
                correlationId(request),
                List.of(),
                false));
    }

    @ExceptionHandler(ConsentPolicyViolationException.class)
    ResponseEntity<ApiErrorResponse> handleConsentPolicy(
            ConsentPolicyViolationException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, new ApiErrorResponse(
                "VALIDATION_ERROR",
                exception.getMessage(),
                Instant.now().toString(),
                request.getRequestURI(),
                correlationId(request),
                List.of(new FieldErrorResponse("consents", "INVALID", exception.getMessage())),
                false));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiErrorResponse> handleIntegrityConflict(
            DataIntegrityViolationException exception,
            HttpServletRequest request) {
        return handleDuplicate(new DuplicateRegistrationException(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> handleInvalidRequest(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {
        List<FieldErrorResponse> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();
        return response(HttpStatus.BAD_REQUEST, new ApiErrorResponse(
                "VALIDATION_ERROR",
                "One or more fields are invalid.",
                Instant.now().toString(),
                request.getRequestURI(),
                correlationId(request),
                fieldErrors,
                false));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, new ApiErrorResponse(
                "VALIDATION_ERROR",
                "One or more fields are invalid.",
                Instant.now().toString(),
                request.getRequestURI(),
                correlationId(request),
                List.of(),
                false));
    }

    @ExceptionHandler(ScaffoldOnlyException.class)
    ResponseEntity<ApiErrorResponse> handleScaffoldOnly(
            ScaffoldOnlyException exception,
            HttpServletRequest request) {
        return response(HttpStatus.NOT_IMPLEMENTED, new ApiErrorResponse(
                "SCAFFOLD_ONLY",
                exception.getMessage(),
                Instant.now().toString(),
                request.getRequestURI(),
                correlationId(request),
                List.of(),
                false));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception exception,
            HttpServletRequest request) {
        return response(HttpStatus.INTERNAL_SERVER_ERROR, new ApiErrorResponse(
                "INTERNAL_ERROR",
                "An unexpected error occurred.",
                Instant.now().toString(),
                request.getRequestURI(),
                correlationId(request),
                List.of(),
                true));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiErrorResponse> handleUnreadableMessage(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {
        return response(HttpStatus.BAD_REQUEST, new ApiErrorResponse(
                "INVALID_REQUEST",
                "The request body is missing or contains invalid JSON.",
                Instant.now().toString(),
                request.getRequestURI(),
                correlationId(request),
                List.of(),
                false));
    }

    private FieldErrorResponse toFieldError(FieldError fieldError) {
        return new FieldErrorResponse(fieldError.getField(), "INVALID", fieldError.getDefaultMessage());
    }

    private String correlationId(HttpServletRequest request) {
        Object value = request.getAttribute(CorrelationIdFilter.CORRELATION_ID_ATTRIBUTE);
        return value == null ? request.getHeader(CorrelationIdFilter.HEADER_NAME) : value.toString();
    }

    private ResponseEntity<ApiErrorResponse> response(HttpStatus status, ApiErrorResponse body) {
        return ResponseEntity.status(status).body(body);
    }

    private ResponseEntity<ApiErrorResponse> noStore(HttpStatus status, ApiErrorResponse body) {
        return ResponseEntity.status(status)
                .header(org.springframework.http.HttpHeaders.CACHE_CONTROL, "no-store")
                .header(org.springframework.http.HttpHeaders.PRAGMA, "no-cache")
                .body(body);
    }

    private ApiErrorResponse error(String code, String message, HttpServletRequest request, boolean retryable) {
        return new ApiErrorResponse(code, message, Instant.now().toString(), request.getRequestURI(), correlationId(request), List.of(), retryable);
    }
}
