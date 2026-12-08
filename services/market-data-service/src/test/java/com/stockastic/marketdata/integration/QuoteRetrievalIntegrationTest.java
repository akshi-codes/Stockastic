package com.stockastic.marketdata.integration;

import com.stockastic.marketdata.constants.QuoteCacheConstants;
import com.stockastic.marketdata.cache.RedisLatestQuoteCache;
import com.stockastic.marketdata.config.MarketDataProperties;
import com.stockastic.marketdata.dto.response.NormalizedQuoteSnapshot;
import com.stockastic.marketdata.dto.response.QuoteFreshness;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Verifies the quote retrieval implementation keeps quote state out of the durable schema. */
class QuoteRetrievalIntegrationTest {
    @Test
    void usesTheApprovedRedisKeyAndAddsNoQuoteMigration() throws Exception {
        assertThat(QuoteCacheConstants.LATEST_QUOTE_KEY_PREFIX).isEqualTo("quote:latest:");
        try (var migrations = Files.walk(Path.of("src/main/resources/db/migration"))) {
            assertThat(migrations.filter(Files::isRegularFile).map(path -> path.getFileName().toString().toLowerCase()).noneMatch(name -> name.contains("quote"))).isTrue();
        }
    }

    @Test
    void refusesAContradictorySnapshotBeforeItCanBeWrittenToRedis() {
        UUID stockId = UUID.randomUUID();
        NormalizedQuoteSnapshot invalid = new NormalizedQuoteSnapshot(stockId, "RELIANCE.NS", "YAHOO:NSE:RELIANCE.NS",
                "Reliance Industries", "INR", new BigDecimal("100.00"), null, null, null, new BigDecimal("90.00"),
                new BigDecimal("91.00"), null, 0L, "OPEN", Instant.now(), QuoteFreshness.LIVE, Instant.now(), Instant.now().plusSeconds(60));
        RedisLatestQuoteCache cache = new RedisLatestQuoteCache(mock(StringRedisTemplate.class), new ObjectMapper(),
                new MarketDataProperties());

        assertThatThrownBy(() -> cache.store(invalid)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void recordsABoundedUnavailableCacheMissMetric() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(anyString())).thenReturn(null);
        RedisLatestQuoteCache cache = new RedisLatestQuoteCache(redis, new ObjectMapper(), new MarketDataProperties(), metrics);

        assertThat(cache.findByStockId(UUID.randomUUID())).isEmpty();
        assertThat(metrics.find("stockastic_market_quote_cache_operations_total")
                .tags("outcome", "miss", "freshness", "UNAVAILABLE").counter().count()).isEqualTo(1.0d);
    }

    @Test
    void recordsStaleCacheOutcomeFromProviderTimestamp() throws Exception {
        Instant now = Instant.parse("2026-09-29T06:00:00Z");
        UUID stockId = UUID.randomUUID();
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        when(redis.opsForValue()).thenReturn(values);
        when(values.get(anyString())).thenReturn(new ObjectMapper().findAndRegisterModules().writeValueAsString(
                new NormalizedQuoteSnapshot(stockId, "RELIANCE.NS", "YAHOO:NSE:RELIANCE.NS",
                        "Reliance Industries", "INR", new BigDecimal("100.00"), new BigDecimal("1.00"),
                        new BigDecimal("1.00"), null, null, null, new BigDecimal("99.00"), 10L, "OPEN",
                        now.minus(Duration.ofMinutes(6)), QuoteFreshness.LIVE, now.minus(Duration.ofMinutes(6)),
                        now.plus(Duration.ofMinutes(9)))));

        MarketDataProperties properties = new MarketDataProperties();
        RedisLatestQuoteCache cache = new RedisLatestQuoteCache(redis, new ObjectMapper().findAndRegisterModules(),
                properties, metrics, Clock.fixed(now, ZoneOffset.UTC));

        assertThat(cache.findByStockId(stockId)).isPresent();
        assertThat(metrics.find("stockastic_market_quote_cache_operations_total")
                .tags("outcome", "stale", "freshness", "STALE").counter().count()).isEqualTo(1.0d);
    }
}
