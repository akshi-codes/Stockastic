package com.stockastic.portfolio.service;

import com.stockastic.portfolio.dto.request.PortfolioAccountWalletRequest;
import com.stockastic.portfolio.dto.internal.PortfolioAccountWalletResult;

import java.util.UUID;


/**
 * Service interface for managing portfolio account wallets.
 * Provides methods to ensure the existence and consistency of portfolio account wallets.
 *
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 */
public interface PortfolioAccountWalletService {


    /**
     * Ensures the existence and consistency of a portfolio account wallet based on the provided request and audit information.
     * This method will create a new portfolio account wallet if it does not exist, or update the existing one to ensure consistency.
     *
     * @param request the portfolio account wallet request containing the necessary information
     * @param idempotencyKey the idempotency key to ensure idempotent operations
     * @param correlationId the correlation ID for tracking the request across services
     * @param traceId the trace ID for distributed tracing
     * @param requestId the request ID for identifying the specific request
     * @return the result of the ensure operation, containing the status and any relevant information
     */
    PortfolioAccountWalletResult ensure(
            PortfolioAccountWalletRequest request,
            UUID idempotencyKey,
            UUID correlationId,
            String traceId,
            String requestId);
}
