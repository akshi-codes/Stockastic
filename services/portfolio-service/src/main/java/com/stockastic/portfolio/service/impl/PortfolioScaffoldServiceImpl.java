package com.stockastic.portfolio.service.impl;

import com.stockastic.portfolio.dto.request.PortfolioScaffoldRequest;
import com.stockastic.portfolio.dto.response.PortfolioScaffoldResponse;
import com.stockastic.portfolio.entity.PortfolioScaffoldEntity;
import com.stockastic.portfolio.exception.PortfolioScaffoldNotFoundException;
import com.stockastic.portfolio.mapper.PortfolioScaffoldMapper;
import com.stockastic.portfolio.repository.PortfolioScaffoldRepository;
import com.stockastic.portfolio.service.PortfolioScaffoldService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;


/**
 * Implementation of the PortfolioScaffoldService interface.
 * Provides methods to create and retrieve portfolio scaffolds.
 *
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 */
@Service
@RequiredArgsConstructor
public class PortfolioScaffoldServiceImpl implements PortfolioScaffoldService {

    private final PortfolioScaffoldRepository repository;
    private final PortfolioScaffoldMapper mapper;

    @Override
    @Transactional
    public PortfolioScaffoldResponse create(PortfolioScaffoldRequest request) {
        PortfolioScaffoldEntity entity = repository.save(mapper.toEntity(request));
        return mapper.toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PortfolioScaffoldResponse getById(UUID id) {
        return repository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new PortfolioScaffoldNotFoundException(id));
    }
}
