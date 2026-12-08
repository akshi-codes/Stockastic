package com.stockastic.marketdata.service;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;
import com.stockastic.marketdata.exception.MarketDataUnavailableException;
import com.stockastic.marketdata.service.impl.RedisQuoteRefreshCoordinator;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class QuoteRefreshCoordinatorTest {
    @Test
    void sameSymbolCallersJoinOneLocalFlight() throws Exception {
        StringRedisTemplate redis = redisOwningFlights();
        MarketDataProperties.Quote quote = quotePolicy();
        RedisQuoteRefreshCoordinator coordinator = new RedisQuoteRefreshCoordinator(redis, quote, new SimpleMeterRegistry(), java.time.Clock.systemUTC(), mock(com.stockastic.marketdata.cache.LatestQuoteCache.class));
        AtomicInteger calls = new AtomicInteger();
        CountDownLatch started = new CountDownLatch(1);
        UUID stockId = UUID.randomUUID();

        Thread owner = new Thread(() -> coordinator.refresh(stockId, () -> {
            calls.incrementAndGet(); started.countDown();
            try { Thread.sleep(75); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
            return null;
        }));
        owner.start();
        started.await();
        coordinator.refresh(stockId, () -> { calls.incrementAndGet(); return null; });
        owner.join();

        assertThat(calls).hasValue(1);
    }

    @Test
    void redisDisabledFailsClosedBeforeRefreshAction() {
        MarketDataProperties.Quote quote = quotePolicy();
        quote.setRedisAvailable(false);
        RedisQuoteRefreshCoordinator coordinator = new RedisQuoteRefreshCoordinator(mock(StringRedisTemplate.class), quote,
                new SimpleMeterRegistry(), java.time.Clock.systemUTC(), mock(com.stockastic.marketdata.cache.LatestQuoteCache.class));

        assertThatThrownBy(() -> coordinator.refresh(UUID.randomUUID(), () -> null))
                .isInstanceOf(MarketDataUnavailableException.class);
    }

    private StringRedisTemplate redisOwningFlights() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked") ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(startsWith("quote:flight:"), eq("owned"), any(Duration.class))).thenReturn(true);
        when(values.setIfAbsent(startsWith("quote:refresh:cooldown:"), eq("attempted"), any(Duration.class))).thenReturn(true);
        when(values.increment(anyString())).thenReturn(1L);
        when(redis.expire(anyString(), any(Duration.class))).thenReturn(true);
        when(redis.hasKey(anyString())).thenReturn(false);
        return redis;
    }

    private MarketDataProperties.Quote quotePolicy() {
        MarketDataProperties.Quote quote = new MarketDataProperties.Quote();
        quote.getRefresh().setFlightWait(Duration.ofSeconds(1));
        quote.getRefresh().setFlightLease(Duration.ofSeconds(2));
        return quote;
    }
}
