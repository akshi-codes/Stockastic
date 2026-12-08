package com.stockastic.marketdata.cache;

import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;
import com.stockastic.marketdata.dto.response.QuoteFreshness;
import com.stockastic.marketdata.exception.MarketDataUnavailableException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.constants.QuoteCacheConstants;
import com.stockastic.marketdata.constants.QuoteMetricConstants;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;
import org.springframework.beans.factory.annotation.Autowired;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Redis-based implementation of the LatestQuoteCache interface.
 * This class provides caching of the latest normalized quote snapshots using
 * Redis as the underlying storage.
 * It handles serialization, TTL management, and read/write operations while
 * ensuring cache consistency and freshness.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
@Component
@Profile("!local")
public class RedisLatestQuoteCache implements LatestQuoteCache {
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final MarketDataProperties.Quote.Cache cachePolicy;
    private final MeterRegistry metrics;
    private final Clock clock;

    @Autowired
    public RedisLatestQuoteCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper,
            MarketDataProperties properties, MeterRegistry metrics) {
        this(redisTemplate, objectMapper, properties, metrics, Clock.systemUTC());
    }

    public RedisLatestQuoteCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper,
            MarketDataProperties properties, MeterRegistry metrics, Clock clock) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.cachePolicy = properties.getQuote().getCache();
        this.metrics = metrics;
        this.clock = clock;
    }

    /**
     * Preserves lightweight deterministic construction outside the Spring
     * container.
     */
    public RedisLatestQuoteCache(StringRedisTemplate redisTemplate, ObjectMapper objectMapper,
            MarketDataProperties properties) {
        this(redisTemplate, objectMapper, properties, new SimpleMeterRegistry(), Clock.systemUTC());
    }

    @Override
    /**
     * Retrieves the latest normalized quote snapshot for the given stock ID from
     * the cache.
     *
     * @param stockId the unique identifier of the stock
     * @return an Optional containing the latest normalized quote snapshot if
     *         available and valid; otherwise, an empty Optional
     */
    public Optional<NormalizedQuoteSnapshot> findByStockId(UUID stockId) {
        try {
            String value = redisTemplate.opsForValue().get(key(stockId));
            if (value == null) {
                // Cache miss: no value found for the given stock ID
                cacheMetric(QuoteMetricConstants.CACHE_MISS, QuoteMetricConstants.FRESHNESS_UNAVAILABLE);
                return Optional.empty();
            }
            // Attempt to deserialize the cached value into a NormalizedQuoteSnapshot object
            NormalizedQuoteSnapshot snapshot = objectMapper.readValue(value, NormalizedQuoteSnapshot.class);
            if (!isValid(snapshot, stockId)) {
                // Cache invalid: the deserialized snapshot is not valid for the given stock ID
                redisTemplate.delete(key(stockId));
                cacheMetric(QuoteMetricConstants.CACHE_INVALID, QuoteMetricConstants.FRESHNESS_UNAVAILABLE);
                return Optional.empty();
            }
            QuoteFreshness freshness = freshness(snapshot.providerTimestampUtc());

            cacheMetric(freshness == QuoteFreshness.STALE
                    ? QuoteMetricConstants.CACHE_STALE
                    : QuoteMetricConstants.CACHE_HIT,
                    freshness.name());
            return Optional.of(snapshot);
        } catch (JsonProcessingException exception) {
            try {
                redisTemplate.delete(key(stockId));
            } catch (RuntimeException ignored) {
            }
            cacheMetric(QuoteMetricConstants.CACHE_INVALID, QuoteMetricConstants.FRESHNESS_UNAVAILABLE);
            return Optional.empty();
        } catch (RuntimeException exception) {
            cacheMetric(QuoteMetricConstants.CACHE_FAILURE, QuoteMetricConstants.FRESHNESS_UNAVAILABLE);
            throw unavailable();
        }
    }

    @Override
    /**
     * Stores the given normalized quote snapshot in the cache if it is valid.
     *
     * @param snapshot the normalized quote snapshot to be stored in the cache
     */
    public void store(NormalizedQuoteSnapshot snapshot) {
        if (!isValid(snapshot, snapshot == null ? null : snapshot.stockId())) {
            throw new IllegalArgumentException("Only validated priced quote snapshots may be cached.");
        }
        try {
            redisTemplate.opsForValue().set(key(snapshot.stockId()), objectMapper.writeValueAsString(snapshot),
                    cachePolicy.getStaleRetention());
            cacheMetric(QuoteMetricConstants.CACHE_WRITE, snapshot.freshness().name());
        } catch (JsonProcessingException | RuntimeException exception) {
            cacheMetric(QuoteMetricConstants.CACHE_FAILURE, QuoteMetricConstants.FRESHNESS_UNAVAILABLE);
            throw unavailable();
        }
    }

    @Override
    /**
     * Evicts the cached normalized quote snapshot for the given stock ID, if it exists.
     *
     * @param stockId the ID of the stock whose cached quote snapshot should be evicted
     */
    public void evict(UUID stockId) {
        try {
            redisTemplate.delete(key(stockId));
            cacheMetric(QuoteMetricConstants.CACHE_EVICT, QuoteMetricConstants.FRESHNESS_UNAVAILABLE);
        } catch (RuntimeException exception) {
            cacheMetric(QuoteMetricConstants.CACHE_FAILURE, QuoteMetricConstants.FRESHNESS_UNAVAILABLE);
            throw unavailable();
        }
    }

    /**
     * Generates the cache key for the given stock ID.
     *
     * @param stockId the ID of the stock for which to generate the cache key
     * @return the cache key as a string
     */
    private String key(UUID stockId) {
        return QuoteCacheConstants.LATEST_QUOTE_KEY_PREFIX + stockId;
    }

    /**
     * Validates the given normalized quote snapshot against the expected stock ID and various business rules.
     *
     * @param snapshot the normalized quote snapshot to validate
     * @param expectedStockId the expected stock ID to match against the snapshot
     * @return true if the snapshot is valid, false otherwise
     */
    private boolean isValid(NormalizedQuoteSnapshot snapshot, UUID expectedStockId) {
        return snapshot != null && expectedStockId != null && expectedStockId.equals(snapshot.stockId())
                && nonBlank(snapshot.listingCode()) && nonBlank(snapshot.providerInstrumentCode())
                && nonBlank(snapshot.name()) && nonBlank(snapshot.currency())
                && snapshot.providerTimestampUtc() != null && positive(snapshot.lastPrice())
                && positiveOrNull(snapshot.previousClose()) && positiveOrNull(snapshot.open())
                && positiveOrNull(snapshot.high()) && positiveOrNull(snapshot.low())
                && (snapshot.volume() == null || snapshot.volume() >= 0)
                && scaleAtMostTwo(snapshot.lastPrice()) && scaleAtMostTwo(snapshot.changeAmount())
                && scaleAtMostTwo(snapshot.changePercent()) && scaleAtMostTwo(snapshot.previousClose())
                && scaleAtMostTwo(snapshot.open()) && scaleAtMostTwo(snapshot.high()) && scaleAtMostTwo(snapshot.low())
                && (snapshot.high() == null || snapshot.low() == null || snapshot.high().compareTo(snapshot.low()) >= 0)
                && (snapshot.high() == null || snapshot.lastPrice().compareTo(snapshot.high()) <= 0)
                && (snapshot.low() == null || snapshot.lastPrice().compareTo(snapshot.low()) >= 0)
                && nonBlank(snapshot.marketStatus()) && snapshot.freshness() != null
                && snapshot.cachedAtUtc() != null && snapshot.cacheExpiresAtUtc() != null;
    }

    /**
     * Checks if the given BigDecimal value is positive (greater than zero).
     *
     * @param value the value to check
     * @return true if the value is positive, false otherwise
     */
    private boolean positive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    /**
     * Checks if the given BigDecimal value is positive or null.
     *
     * @param value the value to check
     * @return true if the value is positive or null, false otherwise
     */
    private boolean positiveOrNull(BigDecimal value) {
        return value == null || positive(value);
    }

    /**
     * Checks if the given BigDecimal value has a scale of at most two.
     *
     * @param value the value to check
     * @return true if the value is null or has a scale of at most two, false otherwise
     */
    private boolean scaleAtMostTwo(BigDecimal value) {
        return value == null || value.scale() <= 2;
    }

    /**
     * Checks if the given string is non-blank (not null and not empty after trimming).
     *
     * @param value the string to check
     * @return true if the string is non-blank, false otherwise
     */
    private boolean nonBlank(String value) {
        return value != null && !value.isBlank();
    }

    /**
     * Determines the freshness of a quote based on its source time and the cache policy.
     *
     * @param sourceTime the source time of the quote
     * @return the freshness of the quote (LIVE, DELAYED, or STALE)
     */
    private QuoteFreshness freshness(Instant sourceTime) {
        Instant now = clock.instant();
        if (sourceTime == null || sourceTime.plus(cachePolicy.getStaleRetention()).isBefore(now)) {
            return QuoteFreshness.STALE;
        }
        if (!sourceTime.plus(cachePolicy.getFreshTtl()).isBefore(now)) {
            return QuoteFreshness.LIVE;
        }
        if (!sourceTime.plus(cachePolicy.getDelayedThreshold()).isBefore(now)) {
            return QuoteFreshness.DELAYED;
        }
        return QuoteFreshness.STALE;
    }

    /**
     * Caches a metric for a quote operation with the given outcome and freshness.
     *
     * @param outcome   the outcome of the cache operation (e.g., SUCCESS, FAILURE)
     * @param freshness the freshness of the quote (e.g., LIVE, DELAYED, STALE)
     */
    private void cacheMetric(String outcome, String freshness) {
        Counter.builder(QuoteMetricConstants.CACHE_OPERATIONS_COUNTER)
                .tags(QuoteMetricConstants.LABEL_OUTCOME, outcome, QuoteMetricConstants.LABEL_FRESHNESS, freshness)
                .register(metrics).increment();
    }

    /**
     * Creates a MarketDataUnavailableException, considering the state of the Redis template.
     *
     * @return a MarketDataUnavailableException instance
     */
    private MarketDataUnavailableException unavailable() {
        // Retain the injected boundary now; T029 supplies Redis key and serialization
        // semantics.
        if (redisTemplate == null) {
            return new MarketDataUnavailableException();
        }
        return new MarketDataUnavailableException();
    }
}
