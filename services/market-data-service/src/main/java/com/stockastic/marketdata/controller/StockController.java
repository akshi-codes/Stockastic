package com.stockastic.marketdata.controller;

import java.util.UUID;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import jakarta.servlet.http.HttpServletRequest;

import com.stockastic.marketdata.dto.response.StockResponse;
import com.stockastic.marketdata.dto.request.StockDiscoveryRequest;
import com.stockastic.marketdata.dto.response.StockDiscoveryResponse;
import com.stockastic.marketdata.exception.InternalContractException;
import java.util.Set;
import com.stockastic.marketdata.service.StockService;

import lombok.RequiredArgsConstructor;

@RestController
@Validated
@RequestMapping("/api/v1/market/stocks")
@RequiredArgsConstructor
public class StockController {
    private final StockService stockService;

    @GetMapping("/{id}")
    public StockResponse getById(@PathVariable("id") UUID id) {
        return stockService.getById(id);
    }

    @GetMapping
    public StockDiscoveryResponse discover(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) String exchange,
                                           @RequestParam(required = false) String market,
                                           @RequestParam(required = false) String sector,
                                           @RequestParam(required = false) String sort,
                                           @RequestParam(required = false) Integer page,
                                           @RequestParam(required = false) Integer pageSize,
                                           HttpServletRequest request) {
        Set<String> approved = Set.of("q", "exchange", "market", "sector", "sort", "page", "pageSize");
        for (String name : request.getParameterMap().keySet()) {
            if (!approved.contains(name)) {
                throw new InternalContractException("UNSUPPORTED_QUERY", name, "The query parameter is not supported.");
            }
        }
        return stockService.discover(new StockDiscoveryRequest(q, exchange, market, sector, sort, page, pageSize));
    }
}
