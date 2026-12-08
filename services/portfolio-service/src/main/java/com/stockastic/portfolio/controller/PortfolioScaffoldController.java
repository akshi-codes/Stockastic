package com.stockastic.portfolio.controller;

import com.stockastic.portfolio.dto.request.PortfolioScaffoldRequest;
import com.stockastic.portfolio.dto.response.PortfolioScaffoldResponse;
import com.stockastic.portfolio.service.PortfolioScaffoldService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;


/**
 * Controller that provides endpoints to create and retrieve portfolio scaffolds.
 * Provides endpoints for managing portfolio scaffolds.
 * This controller handles HTTP requests related to portfolio scaffolds, including creation and retrieval by ID.
 * PortfolioScaffoldController
 */
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/api/v1/portfolio/scaffold")
public class PortfolioScaffoldController {

    private final PortfolioScaffoldService service;

    /**
     * Creates a new portfolio scaffold based on the provided request.
     * @param request the portfolio scaffold request payload
     * @return the response entity containing the created portfolio scaffold
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PortfolioScaffoldResponse create(@Valid @RequestBody PortfolioScaffoldRequest request) {
        return service.create(request);
    }

  /**
   * Retrieves a portfolio scaffold by its unique identifier.
   * @param id the unique identifier of the portfolio scaffold
   * @return the portfolio scaffold response corresponding to the given ID
   */
    @GetMapping("/{id}")
    public PortfolioScaffoldResponse getById(@PathVariable UUID id) {
        return service.getById(id);
    }
}
