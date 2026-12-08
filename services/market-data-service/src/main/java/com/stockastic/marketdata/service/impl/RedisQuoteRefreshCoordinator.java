package com.stockastic.marketdata.service.impl;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.cache.LatestQuoteCache;
import com.stockastic.marketdata.constants.QuoteCacheConstants;
import com.stockastic.marketdata.constants.QuoteMetricConstants;
import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;
import com.stockastic.marketdata.exception.MarketDataUnavailableException;
import com.stockastic.marketdata.exception.ProviderUnavailableException;
import com.stockastic.marketdata.exception.QuoteRefreshTimeoutException;
import com.stockastic.marketdata.exception.MalformedProviderResponseException;
import com.stockastic.marketdata.service.QuoteRefreshCoordinator;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;

import jakarta.annotation.PreDestroy;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Redis-backed single-flight coordinator. Redis owns cross-instance ownership;
 * the local future only lets same-instance waiters receive the exact completed result.
 *
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
@Component
@Profile("!local")
public class RedisQuoteRefreshCoordinator implements QuoteRefreshCoordinator {
    private static final Logger LOG = LoggerFactory.getLogger(RedisQuoteRefreshCoordinator.class);
    private final StringRedisTemplate redis;
    private final MarketDataProperties.Quote properties;
    private final MeterRegistry metrics;
    private final Clock clock;
    private final LatestQuoteCache cache;
    private final ObjectMapper objectMapper;
    private final Map<String, AtomicInteger> circuitStateGauges = new HashMap<>();
    private final Map<UUID, CompletableFuture<NormalizedQuoteSnapshot>> localFlights = new ConcurrentHashMap<>();
    private final Map<UUID, Thread> activeLeaderThreads = new ConcurrentHashMap<>();
    private final ThreadLocal<String> activeFlightKey = new ThreadLocal<>();
    private volatile boolean shuttingDown;

    @Autowired
    public RedisQuoteRefreshCoordinator(StringRedisTemplate redis, MarketDataProperties properties, MeterRegistry metrics,
                                        LatestQuoteCache cache, ObjectMapper objectMapper) {
        this(redis, properties.getQuote(), metrics, Clock.systemUTC(), cache, objectMapper);
    }

    @Override
    /**
     * Records a provider failure in the circuit breaker.
     */
    public void recordProviderFailure() {
        try {
            Long failures = redis.opsForValue().increment(QuoteCacheConstants.CIRCUIT_FAILURES_KEY);
            redis.expire(QuoteCacheConstants.CIRCUIT_FAILURES_KEY,
                    properties.getProvider().getCircuitOpenDuration().plus(properties.getRefresh().getFlightLease()));
            if (failures != null && failures >= properties.getProvider().getCircuitFailureThreshold()) {
                redis.opsForValue().set(QuoteCacheConstants.CIRCUIT_OPEN_KEY, QuoteCacheConstants.CIRCUIT_STATE_OPEN,
                        properties.getProvider().getCircuitOpenDuration());
                circuitState(QuoteMetricConstants.CIRCUIT_OPEN);
            }
        } catch (RuntimeException exception) {
            coordinationFailure(QuoteMetricConstants.REASON_CIRCUIT_FAILURE_RECORDING);
        }
    }

    @Override
    /**
     * Records a provider success in the circuit breaker.
     */
    public void recordProviderSuccess() {
        try {
            redis.delete(QuoteCacheConstants.CIRCUIT_FAILURES_KEY);
            redis.delete(QuoteCacheConstants.CIRCUIT_OPEN_KEY);
            redis.delete(QuoteCacheConstants.CIRCUIT_HALF_OPEN_PROBE_KEY);
            circuitState(QuoteMetricConstants.CIRCUIT_CLOSED);
        } catch (RuntimeException exception) {
            coordinationFailure(QuoteMetricConstants.REASON_CIRCUIT_SUCCESS_RECORDING);
        }
    }

    
    public RedisQuoteRefreshCoordinator(StringRedisTemplate redis, MarketDataProperties.Quote properties,
                                        MeterRegistry metrics, Clock clock, LatestQuoteCache cache) {
        this(redis, properties, metrics, clock, cache, new ObjectMapper().findAndRegisterModules());
    }

    RedisQuoteRefreshCoordinator(StringRedisTemplate redis, MarketDataProperties.Quote properties,
                                 MeterRegistry metrics, Clock clock, LatestQuoteCache cache, ObjectMapper objectMapper) {
        this.redis = redis;
        this.properties = properties;
        this.metrics = metrics;
        this.clock = clock;
        this.cache = cache;
        this.objectMapper = objectMapper;
        registerCircuitStateGauges();
    }

    @Override
    /**  
     * Refreshes the quote for the specified stock ID using the provided refresh action.
     * This method handles local and remote flight coordination, caching, and circuit breaker logic.
     * If the Redis service is unavailable or the system is shutting down, a MarketDataUnavailableException is thrown.
     */
    public NormalizedQuoteSnapshot refresh(UUID stockId, Supplier<NormalizedQuoteSnapshot> refreshAction) {
        if (shuttingDown || !properties.isRedisAvailable()) {
            coordinationFailure(QuoteMetricConstants.REASON_REDIS_DISABLED);
            throw new MarketDataUnavailableException();
        }
        CompletableFuture<NormalizedQuoteSnapshot> existing = localFlights.get(stockId);
        if (existing != null) {
            return await(existing);
        }
        CompletableFuture<NormalizedQuoteSnapshot> mine = new CompletableFuture<>();
        if (localFlights.putIfAbsent(stockId, mine) != null) {
            return await(localFlights.get(stockId));
        }
        String flightKey = QuoteCacheConstants.FLIGHT_KEY_PREFIX + stockId;
        boolean ownsFlight = false;
        boolean hasPermit = false;
        try {
            ownsFlight = Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(flightKey,
                    QuoteCacheConstants.FLIGHT_OWNER_VALUE, properties.getRefresh().getFlightLease()));
            if (!ownsFlight) {
                // Never take over an unexpired remote flight: that would defeat the global bound.
                localFlights.remove(stockId, mine);
                return awaitRemoteFlight(stockId, flightKey);
            }
            // A new owner must not expose a prior flight's short-lived outcome to
            // callers joining this flight.
            redis.delete(QuoteCacheConstants.FLIGHT_RESULT_KEY_PREFIX + stockId);
            String refreshCooldownKey = QuoteCacheConstants.REFRESH_COOLDOWN_KEY_PREFIX + stockId;
            if (Boolean.TRUE.equals(redis.hasKey(refreshCooldownKey))) {
                NormalizedQuoteSnapshot recent = reusableSnapshotAfterCooldown(stockId);
                publishRemoteResult(stockId, recent);
                mine.complete(recent);
                return recent;
            }
            acquireProviderPermit();
            hasPermit = true;
            boolean claimedRefreshCooldown = Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(refreshCooldownKey,
                    QuoteCacheConstants.REFRESH_COOLDOWN_VALUE, properties.getRefresh().getProviderCooldown()));
            if (!claimedRefreshCooldown) {
                NormalizedQuoteSnapshot recent = reusableSnapshotAfterCooldown(stockId);
                publishRemoteResult(stockId, recent);
                mine.complete(recent);
                return recent;
            }
            activeFlightKey.set(flightKey);
            activeLeaderThreads.put(stockId, Thread.currentThread());
            NormalizedQuoteSnapshot result = refreshAction.get();
            publishRemoteResult(stockId, result);
            mine.complete(result);
            refreshMetric(QuoteMetricConstants.OUTCOME_SUCCESS, QuoteMetricConstants.REASON_COMPLETED,
                    refreshFreshness(result));
            return result;
        } catch (RuntimeException exception) {
            mine.completeExceptionally(exception);
            publishRemoteFailure(stockId, exception);
            refreshMetric(QuoteMetricConstants.OUTCOME_FAILURE, safeReason(exception),
                    QuoteMetricConstants.FRESHNESS_UNAVAILABLE);
            throw exception;
        } catch (Exception exception) {
            mine.completeExceptionally(new MarketDataUnavailableException());
            coordinationFailure(QuoteMetricConstants.REASON_REDIS_FAILURE);
            throw new MarketDataUnavailableException();
        } finally {
            localFlights.remove(stockId, mine);
            activeLeaderThreads.remove(stockId);
            activeFlightKey.remove();
            if (hasPermit) releaseProviderPermit();
            if (ownsFlight) releaseFlight(flightKey);
        }
    }

    /**
     * Retrieves a reusable normalized quote snapshot from the cache after the refresh cooldown period.
     * @param stockId the ID of the stock for which to retrieve the snapshot
     * @return the reusable normalized quote snapshot
     */
    private NormalizedQuoteSnapshot reusableSnapshotAfterCooldown(UUID stockId) {
        NormalizedQuoteSnapshot snapshot = cache.findByStockId(stockId).orElse(null);
        if (snapshot == null || snapshot.providerTimestampUtc() == null
                || snapshot.providerTimestampUtc().plus(properties.getCache().getStaleRetention()).isBefore(clock.instant())) {
            throw new ProviderUnavailableException();
        }
        return snapshot;
    }

    /**
     * Awaits the result of a remote flight for the specified stock ID and flight key.
     *
     * @param stockId the ID of the stock for which to await the remote flight
     * @param flightKey the key of the flight to await
     * @return the normalized quote snapshot resulting from the remote flight
     */
    private NormalizedQuoteSnapshot awaitRemoteFlight(UUID stockId, String flightKey) {
        long deadline = clock.millis() + properties.getRefresh().getHardTimeout().toMillis();
        String resultKey = QuoteCacheConstants.FLIGHT_RESULT_KEY_PREFIX + stockId;
        while (clock.millis() < deadline) {
            try {
                String payload = redis.opsForValue().get(resultKey);
                if (payload != null) {
                    return readRemoteResult(payload);
                }
                if (Boolean.FALSE.equals(redis.hasKey(flightKey))) {
                    NormalizedQuoteSnapshot cached = cache.findByStockId(stockId).orElse(null);
                    if (cached != null) {
                        return cached;
                    }
                }
                Thread.sleep(Math.min(25, Math.max(1, deadline - clock.millis())));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new QuoteRefreshTimeoutException();
            } catch (ProviderUnavailableException | QuoteRefreshTimeoutException | MalformedProviderResponseException completedFailure) {
                // A leader's already-classified completion is the shared outcome,
                // not a coordination fault introduced by this waiting caller.
                throw completedFailure;
            } catch (RuntimeException exception) {
                coordinationFailure(QuoteMetricConstants.REASON_WAIT_FAILURE);
                throw new MarketDataUnavailableException();
            }
        }
        throw new QuoteRefreshTimeoutException();
    }

    @Override
    /**
     * Verifies that the current instance holds ownership of the active flight.
     * Throws an exception if the ownership is not held.
     */
    public void verifyActiveFlightOwnership() {
        String flightKey = activeFlightKey.get();
        if (flightKey != null && !QuoteCacheConstants.FLIGHT_OWNER_VALUE.equals(redis.opsForValue().get(flightKey))) {
            throw new MarketDataUnavailableException();
        }
    }

    /**
     * Awaits the completion of the given future within the configured hard timeout.
     *
     * @param future the future representing the asynchronous refresh operation
     * @return the normalized quote snapshot resulting from the future
     */
    private NormalizedQuoteSnapshot await(CompletableFuture<NormalizedQuoteSnapshot> future) {
        try {
            return future.get(properties.getRefresh().getHardTimeout().toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException timeout) {
            throw new QuoteRefreshTimeoutException();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new QuoteRefreshTimeoutException();
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new MarketDataUnavailableException();
        }
    }

    /**
     * Acquires a provider permit, ensuring that the provider is available and within rate and concurrency limits.
     * Throws an exception if the permit cannot be acquired.
     */
    private void acquireProviderPermit() {
        if (Boolean.TRUE.equals(redis.hasKey(QuoteCacheConstants.CIRCUIT_OPEN_KEY))) {
            circuitState(QuoteMetricConstants.CIRCUIT_OPEN);
            throw new ProviderUnavailableException();
        }
        String failures = redis.opsForValue().get(QuoteCacheConstants.CIRCUIT_FAILURES_KEY);
        boolean halfOpen = failures != null
                && Long.parseLong(failures) >= properties.getProvider().getCircuitFailureThreshold();
        if (halfOpen) {
            boolean ownsProbe = Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(
                    QuoteCacheConstants.CIRCUIT_HALF_OPEN_PROBE_KEY, QuoteCacheConstants.CIRCUIT_PROBE_VALUE,
                    properties.getRefresh().getFlightLease()));
            if (!ownsProbe) {
                circuitState(QuoteMetricConstants.CIRCUIT_OPEN);
                throw new ProviderUnavailableException();
            }
            circuitState(QuoteMetricConstants.CIRCUIT_HALF_OPEN);
        }
        String second = Long.toString(clock.millis() / 1000);
        Long rate = redis.opsForValue().increment(QuoteCacheConstants.PROVIDER_RATE_KEY_PREFIX + second);
        redis.expire(QuoteCacheConstants.PROVIDER_RATE_KEY_PREFIX + second, Duration.ofSeconds(2));
        if (rate == null || rate > properties.getProvider().getRequestsPerSecond()) {
            throw new ProviderUnavailableException();
        }
        String permitKey = QuoteCacheConstants.PROVIDER_PERMIT_KEY_PREFIX + QuoteCacheConstants.GLOBAL_PROVIDER_PERMIT_SUFFIX;
        Long concurrent = redis.opsForValue().increment(permitKey);
        redis.expire(permitKey, properties.getRefresh().getFlightLease());
        if (concurrent == null || concurrent > properties.getProvider().getMaxConcurrency()) {
            if (concurrent != null) redis.opsForValue().decrement(permitKey);
            throw new ProviderUnavailableException();
        }
        if (!halfOpen) {
            circuitState(QuoteMetricConstants.CIRCUIT_CLOSED);
        }
    }

    /**
     * Releases the provider permit, decrementing the corresponding counter in Redis.
     * Logs a coordination failure if the release operation fails.
     */
    private void releaseProviderPermit() {
        try {
            redis.opsForValue().decrement(QuoteCacheConstants.PROVIDER_PERMIT_KEY_PREFIX
                    + QuoteCacheConstants.GLOBAL_PROVIDER_PERMIT_SUFFIX);
        } catch (RuntimeException ignored) {
            coordinationFailure(QuoteMetricConstants.REASON_PERMIT_RELEASE_FAILURE);
        }
    }

    /**
     * Releases the flight lock identified by the given key in Redis.
     * Logs a coordination failure if the release operation fails.
     *
     * @param flightKey the Redis key representing the flight lock
     */
    private void releaseFlight(String flightKey) {
        try {
            redis.delete(flightKey);
        } catch (RuntimeException ignored) {
            coordinationFailure(QuoteMetricConstants.REASON_RELEASE_FAILURE);
        }
    }

    /**
     * Logs a coordination failure with the specified reason.
     *
     * @param reason the reason for the coordination failure
     */
    private void coordinationFailure(String reason) {
        Counter.builder(QuoteMetricConstants.REDIS_COORDINATION_FAILURES_COUNTER)
                .tag(QuoteMetricConstants.LABEL_REASON, reason).register(metrics).increment();
        LOG.warn("Quote refresh coordination failed: reason={}", reason);
    }

    /**
     * Records a refresh metric with the specified outcome, reason, and freshness.
     *
     * @param outcome   the outcome of the refresh operation
     * @param reason    the reason for the outcome
     * @param freshness the freshness of the quote snapshot
     */
    private void refreshMetric(String outcome, String reason, String freshness) {
        Counter.builder(QuoteMetricConstants.REFRESH_COUNTER).tags(QuoteMetricConstants.LABEL_OUTCOME, outcome,
                QuoteMetricConstants.LABEL_REASON, reason, QuoteMetricConstants.LABEL_FRESHNESS, freshness)
                .register(metrics).increment();
    }

    /**
     * Updates the circuit state gauge to reflect the current state.
     *
     * @param state the current circuit state
     * @throws IllegalArgumentException if the state is unknown
     */
    private synchronized void circuitState(String state) {
        if (!QuoteMetricConstants.CIRCUIT_STATES.contains(state)) {
            throw new IllegalArgumentException("Unknown quote circuit state: " + state);
        }
        circuitStateGauges.forEach((knownState, gauge) -> gauge.set(knownState.equals(state) ? 1 : 0));
    }

    /**
     * Determines a safe reason for the given exception, mapping it to a known failure reason.
     *
     * @param exception the exception to evaluate
     * @return the safe reason for the exception
     */
    private String safeReason(RuntimeException exception) {
        return exception instanceof ProviderUnavailableException
                ? QuoteMetricConstants.REASON_PROVIDER_UNAVAILABLE : QuoteMetricConstants.REASON_DEPENDENCY_FAILURE;
    }
    /**
     * Determines the freshness of the given quote snapshot.
     *
     * @param snapshot the quote snapshot to evaluate
     * @return the freshness of the snapshot, or "unavailable" if not present
     */
    private String refreshFreshness(NormalizedQuoteSnapshot snapshot) {
        return snapshot == null || snapshot.freshness() == null
                ? QuoteMetricConstants.FRESHNESS_UNAVAILABLE : snapshot.freshness().name();
    }

    /**
     * Registers gauges for all known circuit states, initializing them to reflect the current state.
     */
    private void registerCircuitStateGauges() {
        QuoteMetricConstants.CIRCUIT_STATES.forEach(state -> {
            AtomicInteger value = new AtomicInteger(state.equals(QuoteMetricConstants.CIRCUIT_CLOSED) ? 1 : 0);
            circuitStateGauges.put(state, value);
            Gauge.builder(QuoteMetricConstants.CIRCUIT_STATE_GAUGE, value, AtomicInteger::get)
                    .tag(QuoteMetricConstants.LABEL_STATE, state).register(metrics);
        });
    }

    /** Stops shared provider work before the service loses Redis ownership during shutdown. */
    @PreDestroy
    public void shutdown() {
        shuttingDown = true;
        MarketDataUnavailableException shutdownFailure = new MarketDataUnavailableException();
        localFlights.values().forEach(flight -> flight.completeExceptionally(shutdownFailure));
        activeLeaderThreads.values().forEach(Thread::interrupt);
    }

    /**
     * Publishes the result of a remote flight to Redis.
     *
     * @param stockId  the ID of the stock
     * @param snapshot the quote snapshot to publish
     */
    private void publishRemoteResult(UUID stockId, NormalizedQuoteSnapshot snapshot) {
        publishRemoteOutcome(stockId, new RemoteFlightResult(snapshot, null));
    }

    /**
     * Publishes a remote flight failure to Redis.
     *
     * @param stockId the ID of the stock
     * @param failure the failure to publish
     */
    private void publishRemoteFailure(UUID stockId, RuntimeException failure) {
        try {
            publishRemoteOutcome(stockId, new RemoteFlightResult(null, failureCode(failure)));
        } catch (MarketDataUnavailableException ignored) {
            // The leader already has the original safe failure; a remote waiter will
            // fail closed when Redis cannot deliver the shared completion.
        }
    }

    /**
     * Publishes the outcome of a remote flight to Redis.
     *
     * @param stockId the ID of the stock
     * @param outcome the outcome of the remote flight
     */
    private void publishRemoteOutcome(UUID stockId, RemoteFlightResult outcome) {
        try {
            redis.opsForValue().set(QuoteCacheConstants.FLIGHT_RESULT_KEY_PREFIX + stockId,
                    objectMapper.writeValueAsString(outcome), properties.getRefresh().getFlightLease());
        } catch (JsonProcessingException | RuntimeException exception) {
            coordinationFailure(QuoteMetricConstants.REASON_RESULT_PUBLISH_FAILURE);
            throw new MarketDataUnavailableException();
        }
    }

    /**
     * Reads the result of a remote flight from its payload.
     *
     * @param payload the payload containing the remote flight result
     * @return the normalized quote snapshot if available
     * @throws MarketDataUnavailableException if the result cannot be read or indicates a failure
     */
    private NormalizedQuoteSnapshot readRemoteResult(String payload) {
        try {
            RemoteFlightResult result = objectMapper.readValue(payload, RemoteFlightResult.class);
            if (result.snapshot() != null) {
                return result.snapshot();
            }
            throw failure(result.failure());
        } catch (JsonProcessingException exception) {
            coordinationFailure(QuoteMetricConstants.REASON_RESULT_READ_FAILURE);
            throw new MarketDataUnavailableException();
        }
    }

    /**
     * Converts a runtime exception representing a failure into its corresponding failure code.
     *
     * @param failure the runtime exception representing the failure
     * @return the failure code as a string
     */
    private String failureCode(RuntimeException failure) {
        if (failure instanceof ProviderUnavailableException) return "provider";
        if (failure instanceof QuoteRefreshTimeoutException) return "timeout";
        if (failure instanceof MalformedProviderResponseException) return "malformed";
        return "market_data";
    }

    /**
     * Converts a failure code into its corresponding runtime exception.
     *
     * @param failureCode the failure code as a string
     * @return the runtime exception representing the failure
     */
    private RuntimeException failure(String failureCode) {
        if ("provider".equals(failureCode)) return new ProviderUnavailableException();
        if ("timeout".equals(failureCode)) return new QuoteRefreshTimeoutException();
        if ("malformed".equals(failureCode)) return new MalformedProviderResponseException();
        return new MarketDataUnavailableException();
    }

    /**
     * Represents the result of a remote flight, including the normalized quote snapshot and any failure.
     *
     * @param snapshot the normalized quote snapshot if available
     * @param failure the failure code if the flight failed
     */
    private record RemoteFlightResult(NormalizedQuoteSnapshot snapshot, String failure) { }
}
