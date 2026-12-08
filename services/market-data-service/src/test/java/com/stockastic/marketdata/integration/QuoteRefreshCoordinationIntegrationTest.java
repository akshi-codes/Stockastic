package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.cache.LatestQuoteCache;
import com.stockastic.marketdata.constants.QuoteCacheConstants;
import com.stockastic.marketdata.constants.QuoteMetricConstants;
import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;
import com.stockastic.marketdata.dto.response.QuoteFreshness;
import com.stockastic.marketdata.exception.MarketDataUnavailableException;
import com.stockastic.marketdata.exception.ProviderUnavailableException;
import com.stockastic.marketdata.service.impl.RedisQuoteRefreshCoordinator;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class QuoteRefreshCoordinationIntegrationTest {
    @Test
    void refreshMetricUsesCompletedSnapshotFreshnessAndInitializesOneActiveCircuitState() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(startsWith(QuoteCacheConstants.FLIGHT_KEY_PREFIX),
                eq(QuoteCacheConstants.FLIGHT_OWNER_VALUE), any(Duration.class))).thenReturn(true);
        when(values.setIfAbsent(startsWith(QuoteCacheConstants.REFRESH_COOLDOWN_KEY_PREFIX),
                eq(QuoteCacheConstants.REFRESH_COOLDOWN_VALUE), any(Duration.class))).thenReturn(true);
        when(values.increment(anyString())).thenReturn(1L);
        when(redis.expire(anyString(), any(Duration.class))).thenReturn(true);

        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        RedisQuoteRefreshCoordinator coordinator = coordinator(redis, metrics);
        NormalizedQuoteSnapshot delayed = snapshot(QuoteFreshness.DELAYED);

        assertThat(coordinator.refresh(delayed.stockId(), () -> delayed)).isSameAs(delayed);
        assertThat(metrics.find(QuoteMetricConstants.REFRESH_COUNTER)
                .tags(QuoteMetricConstants.LABEL_OUTCOME, QuoteMetricConstants.OUTCOME_SUCCESS,
                        QuoteMetricConstants.LABEL_REASON, QuoteMetricConstants.REASON_COMPLETED,
                        QuoteMetricConstants.LABEL_FRESHNESS, QuoteMetricConstants.FRESHNESS_DELAYED)
                .counter().count()).isEqualTo(1.0d);
        assertThat(gauge(metrics, QuoteMetricConstants.CIRCUIT_CLOSED)).isEqualTo(1.0d);
        assertThat(gauge(metrics, QuoteMetricConstants.CIRCUIT_OPEN)).isEqualTo(0.0d);
        assertThat(gauge(metrics, QuoteMetricConstants.CIRCUIT_HALF_OPEN)).isEqualTo(0.0d);
    }

    @Test
    void circuitStateTransitionsClearThePreviouslyActiveState() {
        StringRedisTemplate failureRedis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> failureValues = mock(ValueOperations.class);
        when(failureRedis.opsForValue()).thenReturn(failureValues);
        when(failureValues.increment(QuoteCacheConstants.CIRCUIT_FAILURES_KEY)).thenReturn(5L);
        when(failureRedis.expire(anyString(), any(Duration.class))).thenReturn(true);
        SimpleMeterRegistry failureMetrics = new SimpleMeterRegistry();
        RedisQuoteRefreshCoordinator failureCoordinator = coordinator(failureRedis, failureMetrics);

        failureCoordinator.recordProviderFailure();
        assertThat(gauge(failureMetrics, QuoteMetricConstants.CIRCUIT_OPEN)).isEqualTo(1.0d);
        assertThat(gauge(failureMetrics, QuoteMetricConstants.CIRCUIT_CLOSED)).isEqualTo(0.0d);
        failureCoordinator.recordProviderSuccess();
        assertThat(gauge(failureMetrics, QuoteMetricConstants.CIRCUIT_OPEN)).isEqualTo(0.0d);
        assertThat(gauge(failureMetrics, QuoteMetricConstants.CIRCUIT_CLOSED)).isEqualTo(1.0d);

        StringRedisTemplate probeRedis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> probeValues = mock(ValueOperations.class);
        when(probeRedis.opsForValue()).thenReturn(probeValues);
        when(probeRedis.hasKey(QuoteCacheConstants.CIRCUIT_OPEN_KEY)).thenReturn(false);
        when(probeValues.get(QuoteCacheConstants.CIRCUIT_FAILURES_KEY)).thenReturn("5");
        when(probeValues.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(probeValues.increment(anyString())).thenReturn(1L);
        when(probeRedis.expire(anyString(), any(Duration.class))).thenReturn(true);
        SimpleMeterRegistry probeMetrics = new SimpleMeterRegistry();
        RedisQuoteRefreshCoordinator probeCoordinator = coordinator(probeRedis, probeMetrics);

        probeCoordinator.refresh(UUID.randomUUID(), () -> snapshot(QuoteFreshness.LIVE));
        assertThat(gauge(probeMetrics, QuoteMetricConstants.CIRCUIT_HALF_OPEN)).isEqualTo(1.0d);
        assertThat(gauge(probeMetrics, QuoteMetricConstants.CIRCUIT_OPEN)).isEqualTo(0.0d);
        probeCoordinator.recordProviderSuccess();
        assertThat(gauge(probeMetrics, QuoteMetricConstants.CIRCUIT_HALF_OPEN)).isEqualTo(0.0d);
        assertThat(gauge(probeMetrics, QuoteMetricConstants.CIRCUIT_CLOSED)).isEqualTo(1.0d);
    }

    @Test
    void recordsProviderCooldownBeforeAnAttemptSoFailuresAreAlsoThrottled() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.hasKey(QuoteCacheConstants.CIRCUIT_OPEN_KEY)).thenReturn(false);
        when(values.setIfAbsent(startsWith(QuoteCacheConstants.FLIGHT_KEY_PREFIX),
                eq(QuoteCacheConstants.FLIGHT_OWNER_VALUE), any(Duration.class))).thenReturn(true);
        when(values.setIfAbsent(startsWith(QuoteCacheConstants.REFRESH_COOLDOWN_KEY_PREFIX),
                eq(QuoteCacheConstants.REFRESH_COOLDOWN_VALUE), any(Duration.class))).thenReturn(true);
        when(values.increment(anyString())).thenReturn(1L);
        when(redis.expire(anyString(), any(Duration.class))).thenReturn(true);
        RedisQuoteRefreshCoordinator coordinator = coordinator(redis);
        UUID stockId = UUID.randomUUID();

        assertThatThrownBy(() -> coordinator.refresh(stockId, () -> { throw new ProviderUnavailableException(); }))
                .isInstanceOf(ProviderUnavailableException.class);
        verify(values).setIfAbsent(QuoteCacheConstants.REFRESH_COOLDOWN_KEY_PREFIX + stockId,
                QuoteCacheConstants.REFRESH_COOLDOWN_VALUE, Duration.ofSeconds(60));
    }

    @Test
    void suppressesAnotherProviderAttemptWhileThePerSymbolCooldownIsActive() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(startsWith(QuoteCacheConstants.FLIGHT_KEY_PREFIX),
                eq(QuoteCacheConstants.FLIGHT_OWNER_VALUE), any(Duration.class))).thenReturn(true);
        UUID stockId = UUID.randomUUID();
        when(redis.hasKey(QuoteCacheConstants.REFRESH_COOLDOWN_KEY_PREFIX + stockId)).thenReturn(true);
        LatestQuoteCache cache = mock(LatestQuoteCache.class);
        NormalizedQuoteSnapshot cached = snapshot(QuoteFreshness.DELAYED);
        when(cache.findByStockId(stockId)).thenReturn(Optional.of(cached));
        MarketDataProperties.Quote quotePolicy = new MarketDataProperties.Quote();
        quotePolicy.getRefresh().setFlightLease(Duration.ofSeconds(10));
        quotePolicy.getRefresh().setHardTimeout(Duration.ofSeconds(1));
        RedisQuoteRefreshCoordinator coordinator = new RedisQuoteRefreshCoordinator(redis, quotePolicy,
                new SimpleMeterRegistry(), java.time.Clock.systemUTC(), cache);

        assertThat(coordinator.refresh(stockId,
                () -> { throw new AssertionError("provider call must be suppressed during cooldown"); })).isSameAs(cached);
    }

    @Test
    void remoteWaiterReceivesTheLeaderUnavailableCompletionWithoutStartingAProviderCall() throws Exception {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(startsWith("quote:flight:"), eq("owned"), any(Duration.class))).thenReturn(false);
        UUID stockId = UUID.randomUUID();
        NormalizedQuoteSnapshot unavailable = new NormalizedQuoteSnapshot(stockId, "RELIANCE.NS", "YAHOO:NSE:RELIANCE.NS",
                "Reliance Industries", "INR", null, null, null, null, null, null, null, null, "UNKNOWN", null,
                QuoteFreshness.UNAVAILABLE, Instant.now(), Instant.now().plusSeconds(10));
        String outcome = new ObjectMapper().findAndRegisterModules()
                .writeValueAsString(java.util.Map.of("snapshot", unavailable, "failure", ""));
        when(values.get(startsWith("quote:flight:result:"))).thenReturn(outcome);

        RedisQuoteRefreshCoordinator coordinator = coordinator(redis);

        assertThat(coordinator.refresh(stockId, () -> { throw new AssertionError("remote waiter must not refresh"); }))
                .extracting(NormalizedQuoteSnapshot::freshness).isEqualTo(QuoteFreshness.UNAVAILABLE);
    }

    @Test
    void remoteWaiterReceivesTheLeaderSafeFailure() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(startsWith("quote:flight:"), eq("owned"), any(Duration.class))).thenReturn(false);
        when(values.get(startsWith("quote:flight:result:"))).thenReturn("{\"snapshot\":null,\"failure\":\"provider\"}");

        assertThatThrownBy(() -> coordinator(redis).refresh(UUID.randomUUID(), () -> null))
                .isInstanceOf(ProviderUnavailableException.class);
    }

    @Test
    void shutdownFailsClosedBeforeStartingAnotherRefresh() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        RedisQuoteRefreshCoordinator coordinator = coordinator(redis);
        coordinator.shutdown();

        assertThatThrownBy(() -> coordinator.refresh(UUID.randomUUID(), () -> null))
                .isInstanceOf(MarketDataUnavailableException.class);
    }

    @Test
    void sharedGlobalRateLimitRejectsSecondSymbolWithoutProviderInvocation() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(startsWith("quote:flight:"), eq("owned"), any(Duration.class))).thenReturn(true);
        when(values.setIfAbsent(startsWith(QuoteCacheConstants.REFRESH_COOLDOWN_KEY_PREFIX),
                eq(QuoteCacheConstants.REFRESH_COOLDOWN_VALUE), any(Duration.class))).thenReturn(true);
        when(values.increment(startsWith("quote:rate:"))).thenReturn(3L);
        when(redis.expire(anyString(), any(Duration.class))).thenReturn(true);

        MarketDataProperties.Quote quote = new MarketDataProperties.Quote();
        quote.getRefresh().setFlightLease(Duration.ofSeconds(10));
        RedisQuoteRefreshCoordinator coordinator = new RedisQuoteRefreshCoordinator(redis, quote, new SimpleMeterRegistry(), java.time.Clock.systemUTC(), mock(com.stockastic.marketdata.cache.LatestQuoteCache.class));

        assertThatThrownBy(() -> coordinator.refresh(UUID.randomUUID(), () -> { throw new AssertionError("provider must not run"); }))
                .isInstanceOf(ProviderUnavailableException.class);
    }

    private RedisQuoteRefreshCoordinator coordinator(StringRedisTemplate redis) {
        return coordinator(redis, new SimpleMeterRegistry());
    }

    private RedisQuoteRefreshCoordinator coordinator(StringRedisTemplate redis, SimpleMeterRegistry metrics) {
        MarketDataProperties.Quote quote = new MarketDataProperties.Quote();
        quote.getRefresh().setFlightLease(Duration.ofSeconds(10));
        quote.getRefresh().setHardTimeout(Duration.ofSeconds(1));
        return new RedisQuoteRefreshCoordinator(redis, quote, metrics, java.time.Clock.systemUTC(),
                mock(com.stockastic.marketdata.cache.LatestQuoteCache.class));
    }

    private double gauge(SimpleMeterRegistry metrics, String state) {
        return metrics.find(QuoteMetricConstants.CIRCUIT_STATE_GAUGE)
                .tags(QuoteMetricConstants.LABEL_STATE, state).gauge().value();
    }

    private NormalizedQuoteSnapshot snapshot(QuoteFreshness freshness) {
        UUID stockId = UUID.randomUUID();
        return new NormalizedQuoteSnapshot(stockId, "RELIANCE.NS", "YAHOO:NSE:RELIANCE.NS",
                "Reliance Industries", "INR", new BigDecimal("100.00"), new BigDecimal("1.00"),
                new BigDecimal("1.00"), null, null, null, new BigDecimal("99.00"), 10L, "OPEN",
                Instant.now(), freshness, Instant.now(), Instant.now().plusSeconds(900));
    }
}
