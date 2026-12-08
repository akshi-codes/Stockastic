package com.stockastic.marketdata.controller;

import com.stockastic.marketdata.dto.response.QuoteResponse;
import com.stockastic.marketdata.service.QuoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gateway-routed public read boundary for the initial selected-stock snapshot.
 * Redis and provider details remain in the quote service.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/api/v1/market/quotes")
public class QuoteController {
    private final QuoteService quoteService;

    @GetMapping("/{symbol}")
    public QuoteResponse getQuote(@PathVariable String symbol) {
        return quoteService.getQuote(symbol);
    }
}
