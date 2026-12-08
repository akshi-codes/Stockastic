package com.stockastic.marketdata.service.impl;

import java.util.UUID;
import java.util.Locale;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import com.stockastic.marketdata.audit.AuditEventService;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.constants.StockDiscoveryConstants;
import com.stockastic.marketdata.dto.response.StockResponse;
import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.dto.request.StockDiscoveryRequest;
import com.stockastic.marketdata.dto.response.StockDiscoveryResponse;
import com.stockastic.marketdata.exception.InternalContractException;
import com.stockastic.marketdata.exception.PersistenceNotConfiguredException;
import com.stockastic.marketdata.exception.StockNotFoundException;
import com.stockastic.marketdata.mapper.StockMapper;
import com.stockastic.marketdata.repository.StockRepository;
import com.stockastic.marketdata.service.StockService;
import com.stockastic.marketdata.service.StockDiscoveryPolicy;


@Service
public class StockServiceImpl implements StockService {
    private final ObjectProvider<StockRepository> stockRepositoryProvider;
    private final StockMapper stockMapper;
    private final AuditEventService auditEventService;
    private final MarketDataProperties marketDataProperties;

    @Autowired
    public StockServiceImpl(ObjectProvider<StockRepository> stockRepositoryProvider, StockMapper stockMapper,
                            AuditEventService auditEventService, MarketDataProperties marketDataProperties) {
        this.stockRepositoryProvider = stockRepositoryProvider;
        this.stockMapper = stockMapper;
        this.auditEventService = auditEventService;
        this.marketDataProperties = marketDataProperties;
    }

    public StockServiceImpl(ObjectProvider<StockRepository> stockRepositoryProvider, StockMapper stockMapper,
                            AuditEventService auditEventService) {
        this(stockRepositoryProvider, stockMapper, auditEventService, new MarketDataProperties());
    }

    @Override
    @Transactional(readOnly = true)
    public StockResponse getById(UUID id) {
        StockRepository stockRepository = repository();
        return stockRepository.findById(id).map(stockMapper::toResponse)
                .orElseThrow(() -> new StockNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public StockDiscoveryResponse discover(StockDiscoveryRequest rawRequest) {
        int defaultPageSize = marketDataProperties.getDiscovery().getPagination().getDefaultPageSize();
        int maxPageSize = marketDataProperties.getDiscovery().getPagination().getMaxPageSize();
        StockDiscoveryRequest request = rawRequest.normalized(defaultPageSize);
        if (request.q() != null && request.q().length() > 100) {
            throw invalid("q", "Search text must be 100 characters or fewer.");
        }
        if (request.page() < 1) throw invalid("page", "Page must be at least 1.");
        if (request.pageSize() < 1 || request.pageSize() > maxPageSize) {
            throw invalid("pageSize", "Page size must be between 1 and " + maxPageSize + ".");
        }
        validateFilter("exchange", request.exchange(), StockDiscoveryConstants.EXCHANGES);
        validateFilter("market", request.market(), StockDiscoveryConstants.MARKETS);
        validateFilter("sector", request.sector(), StockDiscoveryConstants.SECTORS);
        Sort primary = sortFor(request.sort());
        Specification<StockMaster> specification = Specification.where((root, query, cb) ->
                cb.equal(cb.upper(root.get("status")), "ACTIVE"));
        specification = specification.and(textFilter("symbol", request.q()).or(textFilter("name", request.q())));
        specification = specification.and(exactFilter("exchange", request.exchange()));
        specification = specification.and(exactFilter("market", request.market()));
        specification = specification.and(exactFilter("sector", request.sector()));

        Page<StockMaster> result = repository().findAll(specification,
                PageRequest.of(request.page() - 1, request.pageSize(), primary.and(Sort.by(Sort.Direction.ASC, "id"))));
        List<StockDiscoveryResponse.Item> items = result.getContent().stream().map(stockMapper::toDiscoveryItem).toList();
        return new StockDiscoveryResponse(items, new StockDiscoveryResponse.PageMetadata(request.page(), request.pageSize(),
                result.getTotalElements(), result.getTotalPages(), result.hasNext(), result.hasPrevious()));
    }

    private Sort sortFor(String value) {
        String expression = value == null ? "symbol" : value;
        String[] parts = expression.split(":", -1);
        String field = StockDiscoveryPolicy.SORT_FIELDS.get(parts[0].toLowerCase(Locale.ROOT));
        if (field == null || parts.length > 2) throw invalid("sort", "Sort field is not supported.");
        Sort.Direction direction = parts.length == 1 || parts[1].isBlank() ? Sort.Direction.ASC :
                Sort.Direction.fromOptionalString(parts[1].toUpperCase(Locale.ROOT)).orElse(null);
        if (direction == null) throw invalid("sort", "Sort direction is not supported.");
        return Sort.by(direction, field);
    }

    private Specification<StockMaster> textFilter(String field, String value) {
        if (value == null) return (root, query, cb) -> cb.conjunction();
        String pattern = "%" + value.toLowerCase(Locale.ROOT) + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get(field)), pattern);
    }

    private Specification<StockMaster> exactFilter(String field, String value) {
        if (value == null) return (root, query, cb) -> cb.conjunction();
        return (root, query, cb) -> cb.equal(cb.lower(root.get(field)), value.toLowerCase(Locale.ROOT));
    }

    private InternalContractException invalid(String field, String message) {
        return new InternalContractException("INVALID_" + field.toUpperCase(Locale.ROOT), field, message);
    }

    private void validateFilter(String field, String value, java.util.Set<String> approved) {
        if (value != null && approved.stream().noneMatch(candidate -> candidate.equalsIgnoreCase(value))) {
            throw invalid(field, "The supplied " + field + " is not supported.");
        }
    }

    private StockRepository repository() {
        StockRepository repository = stockRepositoryProvider.getIfAvailable();
        if (repository == null) {
            throw new PersistenceNotConfiguredException();
        }
        return repository;
    }
}
