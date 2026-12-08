package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.cache.LatestQuoteCache;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;
import com.stockastic.marketdata.dto.response.QuoteFreshness;
import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.exception.MalformedProviderResponseException;
import com.stockastic.marketdata.exception.ProviderUnavailableException;
import com.stockastic.marketdata.exception.MarketDataUnavailableException;
import com.stockastic.marketdata.provider.MarketQuoteProvider;
import com.stockastic.marketdata.provider.ProviderQuote;
import com.stockastic.marketdata.repository.StockRepository;
import com.stockastic.marketdata.service.QuoteRefreshCoordinator;
import com.stockastic.marketdata.service.impl.QuoteServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Exercises the quote service degradation branches with deterministic cache and provider doubles.
 *
 * @author Stockastic Team
 * @version 1.0
 */
class QuoteDegradationIntegrationTest {
    private static final Instant NOW = Instant.parse("2026-09-29T06:00:00Z");

    @Test
    void keepsStaleCacheOnProviderFailureButDoesNotWriteItAgain() {
        StockRepository stocks = mock(StockRepository.class); LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class); QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock(); NormalizedQuoteSnapshot stale = snapshot(stock.getId(), NOW.minus(Duration.ofMinutes(10)));
        stale = new NormalizedQuoteSnapshot(stale.stockId(), stale.listingCode(), stale.providerInstrumentCode(), stale.name(),
                stale.currency(), stale.lastPrice(), stale.changeAmount(), stale.changePercent(), stale.open(), stale.high(), stale.low(),
                stale.previousClose(), stale.volume(), stale.marketStatus(), stale.providerTimestampUtc(), stale.freshness(),
                NOW.minusSeconds(61), stale.cacheExpiresAtUtc());
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.of(stale));
        when(coordinator.refresh(eq(stock.getId()), any())).thenThrow(new ProviderUnavailableException());

        var response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.freshness()).isEqualTo(QuoteFreshness.STALE);
        assertThat(response.providerTimestampUtc()).isEqualTo(stale.providerTimestampUtc());
        verify(cache, never()).evict(any());
    }

    @Test
    void doesNotTurnMalformedProviderDataIntoAStaleSuccessWithoutAUsableCache() {
        StockRepository stocks = mock(StockRepository.class); LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class); QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.empty());
        when(coordinator.refresh(eq(stock.getId()), any())).thenAnswer(invocation -> { throw new MalformedProviderResponseException(); });

        assertThatThrownBy(() -> service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS"))
                .isInstanceOf(MalformedProviderResponseException.class);
    }

    @Test
    void failsClosedWhenRedisIsUnavailableAndDoesNotInvokeTheProvider() {
        StockRepository stocks = mock(StockRepository.class); LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class); QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenThrow(new MarketDataUnavailableException());

        assertThatThrownBy(() -> service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS"))
                .isInstanceOf(MarketDataUnavailableException.class);
        verifyNoInteractions(provider, coordinator);
    }

    @Test
    void returnsAnUnavailableSnapshotForReachableIdentityMatchedDataWithoutPrice() {
        StockRepository stocks = mock(StockRepository.class); LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class); QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.empty());
        when(provider.fetchQuote(any())).thenReturn(new ProviderQuote("RELIANCE.NS", "INR", null, null, null, null, null, null, "UNKNOWN", NOW));
        when(coordinator.refresh(eq(stock.getId()), any())).thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        var response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.freshness()).isEqualTo(QuoteFreshness.UNAVAILABLE);
        assertThat(response.lastPrice()).isNull();
        assertThat(response.marketStatus()).isEqualTo("UNKNOWN");
        verify(cache, never()).store(any());
    }

    private QuoteServiceImpl service(StockRepository stocks, LatestQuoteCache cache, MarketQuoteProvider provider, QuoteRefreshCoordinator coordinator) {
        MarketDataProperties.Quote.Cache policy = new MarketDataProperties.Quote.Cache();
        policy.setFreshTtl(Duration.ofSeconds(60)); policy.setDelayedThreshold(Duration.ofMinutes(5)); policy.setStaleRetention(Duration.ofMinutes(15));
        return new QuoteServiceImpl(stocks, cache, provider, coordinator, policy, Clock.fixed(NOW, ZoneOffset.UTC));
    }
    private StockMaster stock() { return new StockMaster(UUID.randomUUID(), "YAHOO:NSE:RELIANCE.NS", "RELIANCE", "Reliance Industries", "NSE", "NSE", "Energy", "INR", "EQUITY", "ACTIVE", OffsetDateTime.now(), OffsetDateTime.now()); }
    private NormalizedQuoteSnapshot snapshot(UUID id, Instant source) { return new NormalizedQuoteSnapshot(id, "RELIANCE.NS", "YAHOO:NSE:RELIANCE.NS", "Reliance Industries", "INR", new BigDecimal("2921.45"), BigDecimal.ONE, BigDecimal.ONE, null, null, null, new BigDecimal("2920.45"), 1L, "OPEN", source, QuoteFreshness.LIVE, NOW, NOW.plusSeconds(900)); }
}
