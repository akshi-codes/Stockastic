package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.cache.LatestQuoteCache;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.exception.MarketDataUnavailableException;
import com.stockastic.marketdata.provider.MarketQuoteProvider;
import com.stockastic.marketdata.repository.StockRepository;
import com.stockastic.marketdata.service.QuoteRefreshCoordinator;
import com.stockastic.marketdata.service.impl.QuoteServiceImpl;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Ensures the explicit Redis-free profile cannot silently call Yahoo as a cache bypass. */
class RedisRequiredProfileIntegrationTest {
    @Test
    void redisFailureStopsQuoteRetrievalBeforeAnyProviderInvocation() {
        StockRepository stocks = mock(StockRepository.class);
        LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class);
        QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = new StockMaster(UUID.randomUUID(), "YAHOO:NSE:RELIANCE.NS", "RELIANCE", "Reliance", "NSE", "NSE", "Energy", "INR", "EQUITY", "ACTIVE", OffsetDateTime.now(), OffsetDateTime.now());
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenThrow(new MarketDataUnavailableException());

        assertThatThrownBy(() -> new QuoteServiceImpl(stocks, cache, provider, coordinator,
                new MarketDataProperties.Quote.Cache(), Clock.system(ZoneOffset.UTC)).getQuote("RELIANCE.NS"))
                .isInstanceOf(MarketDataUnavailableException.class);
        verifyNoInteractions(provider, coordinator);
    }
}
