package com.stockastic.marketdata.service.impl;

import com.stockastic.marketdata.cache.LatestQuoteCache;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;
import com.stockastic.marketdata.dto.response.QuoteFreshness;
import com.stockastic.marketdata.dto.response.QuoteResponse;
import com.stockastic.marketdata.constants.QuoteMetricConstants;
import com.stockastic.marketdata.entity.StockMaster;
import com.stockastic.marketdata.exception.QuoteStockNotFoundException;
import com.stockastic.marketdata.exception.MarketDataUnavailableException;
import com.stockastic.marketdata.exception.ProviderUnavailableException;
import com.stockastic.marketdata.exception.QuoteRefreshTimeoutException;
import com.stockastic.marketdata.exception.MalformedProviderResponseException;
import com.stockastic.marketdata.provider.MarketQuoteProvider;
import com.stockastic.marketdata.provider.ProviderListingCode;
import com.stockastic.marketdata.provider.ProviderQuote;
import com.stockastic.marketdata.repository.StockRepository;
import com.stockastic.marketdata.service.QuoteRefreshCoordinator;
import com.stockastic.marketdata.service.QuoteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Orchestrates canonical resolution, required Redis lookup, and one bounded
 * provider refresh.
 * Cache freshness is calculated from the source timestamp so a response never
 * fabricates recency.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
@Service
@Profile("!local")
public class QuoteServiceImpl implements QuoteService {
    private final StockRepository stocks;
    private final LatestQuoteCache cache;
    private final MarketQuoteProvider provider;
    private final QuoteRefreshCoordinator coordinator;
    private final MarketDataProperties.Quote.Cache cachePolicy;
    private final java.time.Duration refreshCooldown;
    private final Clock clock;
    private final MeterRegistry metrics;

    @Autowired
    public QuoteServiceImpl(StockRepository stocks, LatestQuoteCache cache, MarketQuoteProvider provider,
            QuoteRefreshCoordinator coordinator, MarketDataProperties properties, MeterRegistry metrics) {
        this(stocks, cache, provider, coordinator, properties.getQuote().getCache(),
                properties.getQuote().getRefresh().getProviderCooldown(), Clock.systemUTC(), metrics);
    }

    public QuoteServiceImpl(StockRepository stocks, LatestQuoteCache cache, MarketQuoteProvider provider,
            QuoteRefreshCoordinator coordinator, MarketDataProperties.Quote.Cache cachePolicy, Clock clock) {
        this(stocks, cache, provider, coordinator, cachePolicy, cachePolicy.getFreshTtl(), clock,
                new SimpleMeterRegistry());
    }

    public QuoteServiceImpl(StockRepository stocks, LatestQuoteCache cache, MarketQuoteProvider provider,
            QuoteRefreshCoordinator coordinator, MarketDataProperties.Quote.Cache cachePolicy, Clock clock,
            MeterRegistry metrics) {
        this(stocks, cache, provider, coordinator, cachePolicy, cachePolicy.getFreshTtl(), clock, metrics);
    }

    public QuoteServiceImpl(StockRepository stocks, LatestQuoteCache cache, MarketQuoteProvider provider,
            QuoteRefreshCoordinator coordinator, MarketDataProperties.Quote.Cache cachePolicy,
            java.time.Duration refreshCooldown, Clock clock, MeterRegistry metrics) {
        this.stocks = stocks;
        this.cache = cache;
        this.provider = provider;
        this.coordinator = coordinator;
        this.cachePolicy = cachePolicy;
        this.refreshCooldown = refreshCooldown;
        this.clock = clock;
        this.metrics = metrics;
    }

    @Override
    /**
     * Retrieves the quote for the specified symbol.
     *
     * @param symbol the symbol for which to retrieve the quote
     * @return the quote response containing the latest market data
     * @throws QuoteStockNotFoundException    if the stock corresponding to the
     *                                        symbol is not found
     * @throws MarketDataUnavailableException if the market data is unavailable
     */
    public QuoteResponse getQuote(String symbol) {
        ProviderListingCode listing = ProviderListingCode.fromPublicCode(symbol);
        StockMaster stock = stocks
                .findByProviderInstrumentCodeAndStatusAndExchangeIn(listing.providerInstrumentCode(), "ACTIVE",
                        List.of(listing.exchange()))
                .orElseThrow(QuoteStockNotFoundException::new);
        NormalizedQuoteSnapshot cached;
        try {
            cached = cache.findByStockId(stock.getId()).orElse(null);
        } catch (MarketDataUnavailableException exception) {
            unavailableMetric(QuoteMetricConstants.REASON_REDIS_FAILURE, QuoteFreshness.UNAVAILABLE);
            throw exception;
        }
        if (cached != null && !matches(cached, stock, listing)) {
            try {
                cache.evict(stock.getId());
            } catch (RuntimeException ignored) {
            }
            cached = null;
        }
        if (cached != null && !isRefreshDue(cached)) {
            return response(cached, freshness(cached.providerTimestampUtc()), stock.getMarket());
        }
        try {
            NormalizedQuoteSnapshot refreshed = coordinator.refresh(stock.getId(), () -> refresh(stock, listing));
            if (refreshed.freshness() == QuoteFreshness.UNAVAILABLE) {
                if (cached != null && cached.lastPrice() != null
                        && isWithinStaleRetention(cached.providerTimestampUtc())) {
                    unavailableMetric(QuoteMetricConstants.REASON_STALE_FALLBACK, QuoteFreshness.STALE);
                    return response(cached, QuoteFreshness.STALE, stock.getMarket());
                }
                unavailableMetric(QuoteMetricConstants.REASON_PROVIDER_NO_PRICE, QuoteFreshness.UNAVAILABLE);
            }
            return response(refreshed, refreshed.freshness() == QuoteFreshness.UNAVAILABLE
                    ? QuoteFreshness.UNAVAILABLE
                    : freshness(refreshed.providerTimestampUtc()), stock.getMarket());
        } catch (MalformedProviderResponseException exception) {
            // A malformed response must remain a 502 so clients do not receive an
            // older snapshot as if the provider response had been accepted.
            throw exception;
        } catch (MarketDataUnavailableException | ProviderUnavailableException
                | QuoteRefreshTimeoutException exception) {
            if (cached != null && isWithinStaleRetention(cached.providerTimestampUtc())) {
                QuoteFreshness fallbackFreshness = freshness(cached.providerTimestampUtc());
                unavailableMetric(QuoteMetricConstants.REASON_STALE_FALLBACK, fallbackFreshness);
                return response(cached, fallbackFreshness, stock.getMarket());
            }
            unavailableMetric(unavailableReason(exception), QuoteFreshness.UNAVAILABLE);
            throw exception;
        }
    }

    /**
     * Refreshes the quote for the specified stock and provider listing.
     *
     * @param stock   the stock for which to refresh the quote
     * @param listing the provider listing code for the stock
     * @return the normalized quote snapshot containing the latest market data
     * @throws MalformedProviderResponseException if the provider response is
     *                                            malformed
     * @throws MarketDataUnavailableException     if the market data is unavailable
     * @throws ProviderUnavailableException       if the provider is unavailable
     * @throws QuoteRefreshTimeoutException       if the quote refresh operation
     *                                            times out
     */
    private NormalizedQuoteSnapshot refresh(StockMaster stock, ProviderListingCode listing) {
        ProviderQuote quote = provider.fetchQuote(listing);
        Instant now = clock.instant();
        BigDecimal price = money(quote.lastPrice());
        if (price == null) {
            // UNAVAILABLE is a complete success shape, not a partially populated
            // priced quote: provider numerics and provider time are intentionally absent.
            return new NormalizedQuoteSnapshot(stock.getId(), listing.publicCode(), listing.providerInstrumentCode(),
                    stock.getName(), stock.getCurrency(), null, null, null, null, null, null, null, null,
                    "UNKNOWN", null, QuoteFreshness.UNAVAILABLE, now, now.plus(cachePolicy.getStaleRetention()));
        }
        BigDecimal previousClose = quote.previousClose() == null ? null : money(quote.previousClose());
        BigDecimal change = price == null || previousClose == null || previousClose.signum() == 0
                ? null
                : money(price.subtract(previousClose));
        BigDecimal changePercent = change == null ? null
                : change.multiply(BigDecimal.valueOf(100))
                        .divide(previousClose, 2, RoundingMode.HALF_UP);
        QuoteFreshness snapshotFreshness = freshness(quote.providerTimestampUtc());
        NormalizedQuoteSnapshot snapshot = new NormalizedQuoteSnapshot(stock.getId(), listing.publicCode(),
                listing.providerInstrumentCode(),
                stock.getName(), stock.getCurrency(), price, change, changePercent,
                nullableMoney(quote.open()), nullableMoney(quote.high()), nullableMoney(quote.low()), previousClose,
                quote.volume(),
                quote.marketStatus() == null ? "UNKNOWN" : quote.marketStatus(), quote.providerTimestampUtc(),
                snapshotFreshness, now,
                now.plus(cachePolicy.getStaleRetention()));
        cache.store(snapshot);
        return snapshot;
    }

    /**
     * Checks if the given normalized quote snapshot matches the specified stock and
     * provider listing.
     *
     * @param snapshot the normalized quote snapshot to check
     * @param stock    the stock to match against
     * @param listing  the provider listing code to match against
     * @return true if the snapshot matches the stock and listing, false otherwise
     */
    private boolean matches(NormalizedQuoteSnapshot snapshot, StockMaster stock, ProviderListingCode listing) {
        return stock.getId().equals(snapshot.stockId()) && listing.publicCode().equals(snapshot.listingCode())
                && listing.providerInstrumentCode().equals(snapshot.providerInstrumentCode())
                && stock.getCurrency().equals(snapshot.currency());
    }

    /**
     * Determines the freshness of a quote based on the source time and cache
     * policy.
     *
     * @param sourceTime the timestamp of the source data
     * @return the freshness status of the quote
     */
    QuoteFreshness freshness(Instant sourceTime) {
        Instant now = clock.instant();
        if (sourceTime == null || sourceTime.plus(cachePolicy.getStaleRetention()).isBefore(now))
            return QuoteFreshness.STALE;
        if (!sourceTime.plus(cachePolicy.getFreshTtl()).isBefore(now))
            return QuoteFreshness.LIVE;
        if (!sourceTime.plus(cachePolicy.getDelayedThreshold()).isBefore(now))
            return QuoteFreshness.DELAYED;
        return QuoteFreshness.STALE;
    }

    /**
     * Checks if the source time is within the stale retention period.
     *
     * @param sourceTime the timestamp of the source data
     * @return true if the source time is within the stale retention period, false
     *         otherwise
     */
    private boolean isWithinStaleRetention(Instant sourceTime) {
        return sourceTime != null && !sourceTime.plus(cachePolicy.getStaleRetention()).isBefore(clock.instant());
    }

    /**
     * Checks if a refresh is due for the given normalized quote snapshot.
     *
     * @param snapshot the normalized quote snapshot to check
     * @return true if a refresh is due, false otherwise
     */
    private boolean isRefreshDue(NormalizedQuoteSnapshot snapshot) {
        return snapshot.cachedAtUtc() == null || snapshot.cachedAtUtc().plus(refreshCooldown).isBefore(clock.instant());
    }

    /**
     * Constructs a quote response based on the normalized quote snapshot and
     * freshness status.
     *
     * @param snapshot  the normalized quote snapshot
     * @param freshness the freshness status of the quote
     * @return the constructed quote response
     */
    private QuoteResponse response(NormalizedQuoteSnapshot snapshot, QuoteFreshness freshness, String market) {
        return new QuoteResponse(snapshot.stockId(), snapshot.listingCode(), snapshot.name(), snapshot.currency(),
                market,
                snapshot.lastPrice(),
                snapshot.changeAmount(), snapshot.changePercent(), snapshot.open(), snapshot.high(), snapshot.low(),
                snapshot.previousClose(),
                snapshot.volume(), snapshot.marketStatus(), snapshot.providerTimestampUtc(), freshness);
    }

    /**
     * Formats the given monetary value to a standardized scale.
     *
     * @param value the monetary value to format
     * @return the formatted monetary value, or null if the input is null
     */
    private BigDecimal money(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Formats the given monetary value to a standardized scale, allowing null
     * values.
     *
     * @param value the monetary value to format
     * @return the formatted monetary value, or null if the input is null
     */
    private BigDecimal nullableMoney(BigDecimal value) {
        return value == null ? null : money(value);
    }

    /**
     * Records an unavailable metric with the specified reason and freshness status.
     *
     * @param reason    the reason for the unavailability
     * @param freshness the freshness status of the quote
     */
    private void unavailableMetric(String reason, QuoteFreshness freshness) {
        Counter.builder(QuoteMetricConstants.UNAVAILABLE_COUNTER)
                .tags(QuoteMetricConstants.LABEL_REASON, reason, QuoteMetricConstants.LABEL_FRESHNESS, freshness.name())
                .register(metrics).increment();
    }

    /**
     * Determines the reason for an unavailable quote based on the provided
     * exception.
     *
     * @param exception the exception that caused the unavailability
     * @return the reason for the unavailability
     */
    private String unavailableReason(RuntimeException exception) {
        if (exception instanceof ProviderUnavailableException)
            return QuoteMetricConstants.REASON_PROVIDER_UNAVAILABLE;
        if (exception instanceof QuoteRefreshTimeoutException)
            return QuoteMetricConstants.REASON_REFRESH_TIMEOUT;
        return QuoteMetricConstants.REASON_MARKET_DATA_UNAVAILABLE;
    }
}
