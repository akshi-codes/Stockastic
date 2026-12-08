package com.stockastic.marketdata.service;

import com.stockastic.marketdata.dto.response.QuoteResponse;

/**
 * Retrieves one canonical, initial selected-stock quote snapshot.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public interface QuoteService {
    QuoteResponse getQuote(String symbol);
}
