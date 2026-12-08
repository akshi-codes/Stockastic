package com.stockastic.marketdata.provider;

/**
 * Replaceable market-data source boundary for one canonical stock quote.
 * Implementations must validate source responses before returning this model.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public interface MarketQuoteProvider {
    ProviderQuote fetchQuote(ProviderListingCode listingCode);
}
