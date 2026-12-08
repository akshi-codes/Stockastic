package com.stockastic.marketdata.service;

import com.stockastic.marketdata.cache.LatestQuoteCache;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;
import com.stockastic.marketdata.dto.response.QuoteFreshness;
import com.stockastic.marketdata.dto.response.QuoteResponse;
import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.exception.ProviderUnavailableException;
import com.stockastic.marketdata.provider.MarketQuoteProvider;
import com.stockastic.marketdata.provider.ProviderListingCode;
import com.stockastic.marketdata.provider.ProviderQuote;
import com.stockastic.marketdata.repository.StockRepository;
import com.stockastic.marketdata.service.impl.QuoteServiceImpl;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class QuoteServiceTest {
    private static final Instant NOW = Instant.parse("2026-09-29T06:00:00Z");

    @Test
    void validatesAndTranslatesTrimmedPublicListingCodes() {
        assertThat(ProviderListingCode.fromPublicCode(" reliance.ns ").providerInstrumentCode()).isEqualTo("YAHOO:NSE:RELIANCE.NS");
        assertThat(ProviderListingCode.fromPublicCode("500228.bo").providerInstrumentCode()).isEqualTo("YAHOO:BSE:500228.BO");
        assertThatThrownBy(() -> ProviderListingCode.fromPublicCode("YAHOO:NSE:RELIANCE.NS")).isInstanceOf(RuntimeException.class);
    }

    @Test
    void returnsFreshCacheWithoutCallingTheProvider() {
        StockRepository stocks = mock(StockRepository.class);
        LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class);
        QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(eq("YAHOO:NSE:RELIANCE.NS"), eq("ACTIVE"), eq(List.of("NSE"))))
                .thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.of(snapshot(stock.getId(), NOW.minusSeconds(30))));

        QuoteResponse response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.lastPrice()).isEqualByComparingTo("2921.45");
        assertThat(response.freshness()).isEqualTo(QuoteFreshness.LIVE);
        verifyNoInteractions(provider, coordinator);
    }

    @Test
    void refreshesDelayedCacheAfterSixtySecondProviderCooldown() {
        StockRepository stocks = mock(StockRepository.class);
        LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class);
        QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.of(snapshot(stock.getId(),
                NOW.minusSeconds(90), NOW.minusSeconds(61))));
        when(provider.fetchQuote(any())).thenReturn(new ProviderQuote("RELIANCE.NS", "INR", new BigDecimal("100.00"),
                new BigDecimal("99.00"), new BigDecimal("98.00"), new BigDecimal("101.00"),
                new BigDecimal("97.00"), 10L, "OPEN", NOW));
        when(coordinator.refresh(eq(stock.getId()), any())).thenAnswer(invocation ->
                ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        QuoteResponse response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.lastPrice()).isEqualByComparingTo("100.00");
        assertThat(response.freshness()).isEqualTo(QuoteFreshness.LIVE);
        verify(provider).fetchQuote(any());
    }

    @Test
    void returnsDelayedCacheWithoutRefreshBeforeSixtySecondCooldownExpires() {
        StockRepository stocks = mock(StockRepository.class);
        LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class);
        QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.of(snapshot(stock.getId(),
                NOW.minusSeconds(90), NOW.minusSeconds(59))));

        QuoteResponse response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.freshness()).isEqualTo(QuoteFreshness.DELAYED);
        verifyNoInteractions(provider, coordinator);
    }

    @Test
    void refreshesCanonicalStockAndRoundsChangeWithHalfUp() {
        StockRepository stocks = mock(StockRepository.class);
        LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class);
        QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.empty());
        when(provider.fetchQuote(any())).thenReturn(new ProviderQuote("RELIANCE.NS", "USD", new BigDecimal("10.005"),
                new BigDecimal("9.994"), null, null, null, 0L, "OPEN", NOW));
        when(coordinator.refresh(eq(stock.getId()), any())).thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        QuoteResponse response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.lastPrice()).isEqualByComparingTo("10.01");
        assertThat(response.changeAmount()).isEqualByComparingTo("0.02");
        assertThat(response.currency()).isEqualTo("INR");
        assertThat(response.market()).isEqualTo("NSE");
        verify(cache).store(any(NormalizedQuoteSnapshot.class));
    }

    @Test
    void returnsAStaleSnapshotWithItsOriginalProviderTimestampWhenRefreshFails() {
        StockRepository stocks = mock(StockRepository.class); LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class); QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock(); Instant source = NOW.minus(Duration.ofMinutes(10));
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.of(snapshot(stock.getId(), source, NOW.minusSeconds(61))));
        when(coordinator.refresh(eq(stock.getId()), any())).thenThrow(new ProviderUnavailableException());

        QuoteResponse response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.freshness()).isEqualTo(QuoteFreshness.STALE);
        assertThat(response.providerTimestampUtc()).isEqualTo(source);
        verify(provider, never()).fetchQuote(any());
    }

    @Test
    void returnsUnavailableForAnIdentityMatchedProviderResultWithoutAUsablePrice() {
        StockRepository stocks = mock(StockRepository.class); LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class); QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.empty());
        when(provider.fetchQuote(any())).thenReturn(new ProviderQuote("RELIANCE.NS", "INR", null,
                new BigDecimal("10"), new BigDecimal("9"), new BigDecimal("11"), new BigDecimal("8"), 10L, "OPEN", NOW));
        when(coordinator.refresh(eq(stock.getId()), any())).thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        QuoteResponse response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.freshness()).isEqualTo(QuoteFreshness.UNAVAILABLE);
        assertThat(response.lastPrice()).isNull();
        assertThat(response).extracting(QuoteResponse::changeAmount, QuoteResponse::changePercent, QuoteResponse::open,
                QuoteResponse::high, QuoteResponse::low, QuoteResponse::previousClose, QuoteResponse::volume,
                QuoteResponse::providerTimestampUtc, QuoteResponse::marketStatus)
                .containsExactly(null, null, null, null, null, null, null, null, "UNKNOWN");
        verify(cache, never()).store(any());
    }

    @Test
    void preservesCachedQuoteAndProviderTimestampWhenRefreshHasNoPrice() {
        StockRepository stocks = mock(StockRepository.class); LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class); QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock();
        Instant source = NOW.minus(Duration.ofMinutes(2));
        NormalizedQuoteSnapshot cached = snapshot(stock.getId(), source, NOW.minusSeconds(61));
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.of(cached));
        when(provider.fetchQuote(any())).thenReturn(new ProviderQuote("RELIANCE.NS", "INR", null,
                null, null, null, null, null, "UNKNOWN", null));
        when(coordinator.refresh(eq(stock.getId()), any())).thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        QuoteResponse response = service(stocks, cache, provider, coordinator).getQuote("RELIANCE.NS");

        assertThat(response.lastPrice()).isEqualByComparingTo("2921.45");
        assertThat(response.providerTimestampUtc()).isEqualTo(source);
        assertThat(response.freshness()).isEqualTo(QuoteFreshness.STALE);
        assertThat(response.market()).isEqualTo("NSE");
        verify(cache, never()).store(any());
    }

    @Test
    void recordsABoundedUnavailableMetricWhenTheProviderReturnsNoPrice() {
        StockRepository stocks = mock(StockRepository.class); LatestQuoteCache cache = mock(LatestQuoteCache.class);
        MarketQuoteProvider provider = mock(MarketQuoteProvider.class); QuoteRefreshCoordinator coordinator = mock(QuoteRefreshCoordinator.class);
        StockMaster stock = stock(); SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        when(stocks.findByProviderInstrumentCodeAndStatusAndExchangeIn(any(), any(), any())).thenReturn(Optional.of(stock));
        when(cache.findByStockId(stock.getId())).thenReturn(Optional.empty());
        when(provider.fetchQuote(any())).thenReturn(new ProviderQuote("RELIANCE.NS", "INR", null,
                new BigDecimal("10"), new BigDecimal("9"), new BigDecimal("11"), new BigDecimal("8"), 10L, "OPEN", NOW));
        when(coordinator.refresh(eq(stock.getId()), any())).thenAnswer(invocation -> ((java.util.function.Supplier<?>) invocation.getArgument(1)).get());

        QuoteResponse response = service(stocks, cache, provider, coordinator, metrics).getQuote("RELIANCE.NS");

        assertThat(response.freshness()).isEqualTo(QuoteFreshness.UNAVAILABLE);
        assertThat(metrics.find("stockastic_market_quote_unavailable_total")
                .tags("reason", "provider_no_price", "freshness", "UNAVAILABLE").counter().count()).isEqualTo(1.0d);
    }

    private QuoteServiceImpl service(StockRepository stocks, LatestQuoteCache cache, MarketQuoteProvider provider,
                                     QuoteRefreshCoordinator coordinator) {
        return service(stocks, cache, provider, coordinator, new SimpleMeterRegistry());
    }

    private QuoteServiceImpl service(StockRepository stocks, LatestQuoteCache cache, MarketQuoteProvider provider,
                                     QuoteRefreshCoordinator coordinator, MeterRegistry metrics) {
        MarketDataProperties.Quote.Cache policy = new MarketDataProperties.Quote.Cache();
        policy.setFreshTtl(Duration.ofSeconds(60)); policy.setDelayedThreshold(Duration.ofMinutes(5)); policy.setStaleRetention(Duration.ofMinutes(15));
        return new QuoteServiceImpl(stocks, cache, provider, coordinator, policy, Clock.fixed(NOW, ZoneOffset.UTC), metrics);
    }

    private StockMaster stock() { return new StockMaster(UUID.randomUUID(), "YAHOO:NSE:RELIANCE.NS", "RELIANCE", "Reliance Industries", "NSE", "NSE", "Energy", "INR", "EQUITY", "ACTIVE", OffsetDateTime.now(), OffsetDateTime.now()); }
    private NormalizedQuoteSnapshot snapshot(UUID id, Instant sourceTime) {
        return snapshot(id, sourceTime, NOW);
    }

    private NormalizedQuoteSnapshot snapshot(UUID id, Instant sourceTime, Instant cachedAt) {
        return new NormalizedQuoteSnapshot(id, "RELIANCE.NS", "YAHOO:NSE:RELIANCE.NS", "Reliance Industries", "INR",
                new BigDecimal("2921.45"), new BigDecimal("1.00"), new BigDecimal("0.03"), null, null, null,
                new BigDecimal("2920.45"), 1L, "OPEN", sourceTime, QuoteFreshness.LIVE, cachedAt, cachedAt.plusSeconds(900));
    }
}
