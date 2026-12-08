package com.stockastic.marketdata.service;

import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Coordinates one bounded refresh for a stock across Market Data instances.
 * Implementations must fail closed when Redis cannot establish ownership.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
public interface QuoteRefreshCoordinator {

    NormalizedQuoteSnapshot refresh(UUID stockId, Supplier<NormalizedQuoteSnapshot> refreshAction);

    void recordProviderFailure();

    void recordProviderSuccess();

    default void verifyActiveFlightOwnership() { }
}
