package com.stockastic.marketdata.controller;

import com.stockastic.marketdata.dto.request.MarketValuationRequestV1;
import com.stockastic.marketdata.dto.response.MarketValuationResponseV1;
import com.stockastic.marketdata.exception.InternalContractException;
import com.stockastic.marketdata.service.MarketValuationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/internal/v1/market/valuations")
@RequiredArgsConstructor
public class MarketValuationController {
    private static final String SUPPORTED_CONTRACT_VERSION = "1";

    private final MarketValuationService valuationService;

    @PostMapping
    @PreAuthorize("hasAuthority('SERVICE_CALLER_PORTFOLIO_SERVICE')")
    public MarketValuationResponseV1 value(
            @RequestHeader(name = "Contract-Version") String contractVersion,
            @RequestHeader(name = "X-Deadline-At") String deadlineAt,
            @Valid @RequestBody MarketValuationRequestV1 request) {
        if (!SUPPORTED_CONTRACT_VERSION.equals(contractVersion)) {
            throw new InternalContractException(
                    "UNSUPPORTED_CONTRACT_VERSION", "The requested contract version is not supported.");
        }
        Instant deadline;
        try {
            deadline = Instant.parse(deadlineAt);
        } catch (RuntimeException exception) {
            throw new InternalContractException("INVALID_DEADLINE", "X-Deadline-At must be an absolute UTC timestamp.");
        }
        if (!deadline.isAfter(Instant.now())) {
            throw new InternalContractException("DEADLINE_EXPIRED", "The request deadline has expired.");
        }
        return valuationService.value(request.stockIds());
    }
}
