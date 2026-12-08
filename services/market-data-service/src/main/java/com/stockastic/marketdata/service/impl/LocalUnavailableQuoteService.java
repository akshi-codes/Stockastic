package com.stockastic.marketdata.service.impl;

import com.stockastic.marketdata.dto.response.QuoteResponse;
import com.stockastic.marketdata.exception.MarketDataUnavailableException;
import com.stockastic.marketdata.service.QuoteService;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/**
 * Preserves the public quote boundary in the Redis-free local profile without
 * allowing a missing cache or stock-master dependency to trigger a provider call.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
@Service
@Profile("local")
public class LocalUnavailableQuoteService implements QuoteService {

    @Override
    public QuoteResponse getQuote(String symbol) {
        throw new MarketDataUnavailableException();
    }
}
