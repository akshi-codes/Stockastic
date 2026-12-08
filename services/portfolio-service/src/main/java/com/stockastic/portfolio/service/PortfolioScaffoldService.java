package com.stockastic.portfolio.service;

import com.stockastic.portfolio.dto.request.PortfolioScaffoldRequest;
import com.stockastic.portfolio.dto.response.PortfolioScaffoldResponse;

import java.util.UUID;

/**
 * Service interface for managing portfolio scaffolds.
 * Provides methods to create and retrieve portfolio scaffolds.
 *
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 *
 */
public interface PortfolioScaffoldService {

    PortfolioScaffoldResponse create(PortfolioScaffoldRequest request);

    PortfolioScaffoldResponse getById(UUID id);
}
