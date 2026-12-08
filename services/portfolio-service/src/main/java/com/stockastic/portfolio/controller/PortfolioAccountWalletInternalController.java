package com.stockastic.portfolio.controller;

import com.stockastic.portfolio.audit.AuditCorrelationContext;
import com.stockastic.portfolio.audit.AuditCorrelationContextResolver;
import com.stockastic.portfolio.constants.PortfolioServiceConstants;
import com.stockastic.portfolio.dto.request.PortfolioAccountWalletRequest;
import com.stockastic.portfolio.dto.response.PortfolioAccountWalletResponse;
import com.stockastic.portfolio.exception.PortfolioAccountWalletException;
import com.stockastic.portfolio.mapper.PortfolioAccountWalletMapper;
import com.stockastic.portfolio.dto.internal.PortfolioAccountWalletResult;
import com.stockastic.portfolio.service.PortfolioAccountWalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;


/**
 * Internal controller for managing portfolio account wallets.
 * Ensures that only the Identity service can invoke its operations.
 * Handles idempotency and correlation for requests.
 * Provides endpoints for creating and updating portfolio account wallets.
 *
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 */
@RestController
@Validated
@RequiredArgsConstructor
@Profile("database")
@RequestMapping("/internal/v1/portfolio/account-wallet")
public class PortfolioAccountWalletInternalController {

    private static final String IDENTITY_CALLER_AUTHORITY = "SERVICE_CALLER_IDENTITY_SERVICE";

    private final PortfolioAccountWalletService service;
    private final PortfolioAccountWalletMapper mapper;
    private final AuditCorrelationContextResolver correlationResolver;

    /**
     * Ensures that a portfolio account wallet exists, creating it if necessary.
     * This operation is idempotent and requires the caller to be the Identity service.
     *
     * @param request the portfolio account wallet request payload
     * @param idempotencyKeyValue the idempotency key for the request
     * @param correlationIdValue the correlation ID for the request
     * @return the response entity containing the portfolio account wallet response
     */
    @PostMapping
    public ResponseEntity<PortfolioAccountWalletResponse> ensure(
            @Valid @RequestBody PortfolioAccountWalletRequest request,
            @RequestHeader(name = "X-Idempotency-Key", required = true) String idempotencyKeyValue,
            @RequestHeader(name = PortfolioServiceConstants.X_CORRELATION_ID_HEADER, required = true)
            String correlationIdValue) {
        requireIdentityCaller();
        UUID idempotencyKey = parseIdempotencyKey(idempotencyKeyValue);
        UUID correlationId = parseCorrelationId(correlationIdValue);
        AuditCorrelationContext context = correlationResolver.current();
        PortfolioAccountWalletResult result = service.ensure(
                request,
                idempotencyKey,
                correlationId,
                context.traceId(),
                context.requestId());
        HttpStatus status = result.result() == PortfolioAccountWalletResult.ResultType.CREATED
                ? HttpStatus.CREATED
                : HttpStatus.OK;
        return ResponseEntity.status(status).body(mapper.toResponse(result));
    }


    /**
     * Ensures that the caller is the Identity service.
     * Throws a PortfolioAccountWalletException with a FORBIDDEN code if the caller is not the Identity service.
     */
    private void requireIdentityCaller() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                .noneMatch(authority -> IDENTITY_CALLER_AUTHORITY.equals(authority.getAuthority()))) {
            throw new PortfolioAccountWalletException(
                    PortfolioAccountWalletException.Code.FORBIDDEN,
                    "Only the Identity service may invoke this operation.",
                    false);
        }
    }


    /**
     * Parses the provided string value as a UUID for the idempotency key.
     * Throws a PortfolioAccountWalletException if the value is not a valid UUID.
     * @param value the string value to parse as a UUID
     * @return the parsed UUID
     */
    private UUID parseIdempotencyKey(String value) {
        if (!StringUtils.hasText(value)) {
            throw new PortfolioAccountWalletException(
                    PortfolioAccountWalletException.Code.VALIDATION_ERROR,
                    "X-Idempotency-Key must be a UUID.",
                    false,
                    java.util.List.of(new PortfolioAccountWalletException.ErrorField(
                            "X-Idempotency-Key", "Must be a UUID.")));
        }
        try {
            // Attempt to parse the string value as a UUID. If it fails, an IllegalArgumentException will be thrown.
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new PortfolioAccountWalletException(
                    PortfolioAccountWalletException.Code.VALIDATION_ERROR,
                    "X-Idempotency-Key must be a UUID.",
                    false,
                    java.util.List.of(new PortfolioAccountWalletException.ErrorField(
                            "X-Idempotency-Key", "Must be a UUID.")));
        }
    }


    /**
     * Parses the provided string value as a UUID for the correlation ID.
     * Throws a PortfolioAccountWalletException if the value is not a valid UUID.
     * @param value the string value to parse as a UUID
     * @return the parsed UUID
     */
    private UUID parseCorrelationId(String value) {
        if (!StringUtils.hasText(value)) {
            throw new PortfolioAccountWalletException(
                    PortfolioAccountWalletException.Code.VALIDATION_ERROR,
                    PortfolioServiceConstants.X_CORRELATION_ID_HEADER + " must be a UUID.",
                    false,
                    java.util.List.of(new PortfolioAccountWalletException.ErrorField(
                            PortfolioServiceConstants.X_CORRELATION_ID_HEADER, "Must be a UUID.")));
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new PortfolioAccountWalletException(
                    PortfolioAccountWalletException.Code.VALIDATION_ERROR,
                    PortfolioServiceConstants.X_CORRELATION_ID_HEADER + " must be a UUID.",
                    false,
                    java.util.List.of(new PortfolioAccountWalletException.ErrorField(
                            PortfolioServiceConstants.X_CORRELATION_ID_HEADER, "Must be a UUID.")));
        }
    }
}
