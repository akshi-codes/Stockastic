package com.stockastic.marketdata.provider;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.constants.YahooChartConstants;
import com.stockastic.marketdata.constants.QuoteMetricConstants;
import com.stockastic.marketdata.exception.MalformedProviderResponseException;
import com.stockastic.marketdata.exception.ProviderUnavailableException;
import com.stockastic.marketdata.service.QuoteRefreshCoordinator;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Optional;

/**
 * Yahoo Chart transport adapter for fetching market quotes.
 * It implements the MarketQuoteProvider interface and handles the network communication, retries, and timeout policies for fetching quotes from Yahoo Finance.
 * @author Aparna Baliga Mangalpady
 * @version 1.0
 */
@Component
@Profile("!local")
public class YahooChartQuoteProvider implements MarketQuoteProvider {
    private final MarketDataProperties.Quote.ProviderPolicy policy;
    private final MeterRegistry metrics;
    private final HttpClient client;
    private final QuoteRefreshCoordinator coordinator;
    private final ObjectMapper objectMapper;
    private final Duration refreshHardTimeout;

    @Autowired
    public YahooChartQuoteProvider(MarketDataProperties properties, MeterRegistry metrics,
            QuoteRefreshCoordinator coordinator,
            ObjectMapper objectMapper) {
        this(properties.getQuote().getProvider(), metrics, HttpClient.newBuilder()
                .connectTimeout(properties.getQuote().getProvider().getTimeout()).build(), coordinator, objectMapper,
                properties.getQuote().getRefresh().getHardTimeout());
    }

    YahooChartQuoteProvider(MarketDataProperties.Quote.ProviderPolicy policy, MeterRegistry metrics, HttpClient client,
            QuoteRefreshCoordinator coordinator, ObjectMapper objectMapper) {
        this(policy, metrics, client, coordinator, objectMapper, Duration.ofSeconds(8));
    }

    YahooChartQuoteProvider(MarketDataProperties.Quote.ProviderPolicy policy, MeterRegistry metrics, HttpClient client,
            QuoteRefreshCoordinator coordinator, ObjectMapper objectMapper, Duration refreshHardTimeout) {
        this.policy = policy;
        this.metrics = metrics;
        this.client = client;
        this.coordinator = coordinator;
        this.objectMapper = objectMapper;
        this.refreshHardTimeout = refreshHardTimeout;
    }

    @Override
    /**
     * Fetches a quote for the given listing code from the Yahoo Chart provider.
     * @param listingCode the listing code for which to fetch the quote
     * @return the fetched ProviderQuote
     */
    public ProviderQuote fetchQuote(ProviderListingCode listingCode) {
        // Calculate the refresh deadline based on the current time and the hard timeout.
        long refreshDeadline = System.nanoTime() + refreshHardTimeout.toNanos();
        // Attempt to fetch the quote, retrying according to the provider policy if necessary.
        for (int attempt = 0; attempt <= policy.getRetries(); attempt++) {
            coordinator.verifyActiveFlightOwnership();
            // Build the HTTP request for fetching the quote from the Yahoo Chart API.
                HttpRequest request = HttpRequest
                        .newBuilder(URI
                                .create(policy.getBaseUrl() + YahooChartConstants.CHART_PATH + listingCode.publicCode()
                                        + "?range=1d&interval=1m&events=history")).header("User-Agent", "Stockastic/1.0 market-data-service")
    .header("Accept", "application/json")
                        .timeout(policy.getTimeout()).GET().build();
                Timer.Sample timer = Timer.start(metrics);
                HttpResponse<String> response;
                try {
                    // Send the HTTP request and capture the response.
                    response = client.send(request, HttpResponse.BodyHandlers.ofString());
                } catch (IOException exception) {
                    // Handle transport-level exceptions (e.g., network errors).
                    recordProviderLatency(timer, QuoteMetricConstants.OUTCOME_FAILURE);
                    requestMetric(QuoteMetricConstants.OUTCOME_FAILURE, QuoteMetricConstants.REASON_TRANSPORT, attempt);
                    // Log the transport-level failure and prepare for a retry if applicable.
                    if (attempt == policy.getRetries()) {
                        coordinator.recordProviderFailure();
                        throw new ProviderUnavailableException();
                    }
                    if (!backoff(null, attempt, refreshDeadline)) {
                        coordinator.recordProviderFailure();
                        throw new ProviderUnavailableException();
                    }
                    continue;
                } catch (InterruptedException exception) {
                    // Handle the case where the thread is interrupted during the HTTP request.
                    recordProviderLatency(timer, QuoteMetricConstants.OUTCOME_FAILURE);
                    requestMetric(QuoteMetricConstants.OUTCOME_FAILURE, QuoteMetricConstants.REASON_TRANSPORT, attempt);
                    Thread.currentThread().interrupt();
                    throw new ProviderUnavailableException();
                }
                String outcome = statusOutcome(response.statusCode());
                recordProviderLatency(timer, outcome);
                requestMetric(outcome,
                        response.statusCode() == 429 ? QuoteMetricConstants.REASON_RATE_LIMITED
                                : QuoteMetricConstants.REASON_HTTP,
                        attempt);
                // Check if the response indicates a successful HTTP status code.
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    ProviderQuote quote = decode(response.body(), listingCode);
                    coordinator.recordProviderSuccess();
                    return quote;
                }
                // If the response was not successful and is considered transient, prepare for a retry.
                if (!isTransient(response.statusCode()) || attempt == policy.getRetries()) {
                    coordinator.recordProviderFailure();
                    throw new ProviderUnavailableException();
                }
                // Apply the backoff strategy before retrying the request.
                if (!backoff(response.headers().firstValue("Retry-After").orElse(null), attempt, refreshDeadline)) {
                    coordinator.recordProviderFailure();
                    throw new ProviderUnavailableException();
                }
        }
        throw new ProviderUnavailableException();
    }

    // Determines if the given HTTP status code represents a transient error that may be retried.
    static boolean isTransient(int status) {
        return status == 429 || status >= 500;
    }

    // Calculates the appropriate delay before retrying a request, considering the "Retry-After" header, the attempt number, and the maximum backoff cap.
    static Optional<Duration> retryDelay(String retryAfter, int attempt, Duration cap) {
        long capMillis = cap.toMillis();
        if (retryAfter != null) {
            try {
                long delay = Math.max(0, Long.parseLong(retryAfter) * 1000);
                return delay <= capMillis ? Optional.of(Duration.ofMillis(delay)) : Optional.empty();
            } catch (NumberFormatException ignored) {
            }
        }
        long upper = Math.min(capMillis, 100L << Math.min(attempt, 3));
        return Optional.of(Duration.ofMillis(ThreadLocalRandom.current().nextLong(upper + 1)));
    }

    // Implements the backoff strategy for retrying requests, considering the "Retry-After" header, the attempt number, and the refresh deadline.
    private boolean backoff(String retryAfter, int attempt, long refreshDeadline) {
        Optional<Duration> optionalDelay = retryDelay(retryAfter, attempt, policy.getRetryBackoffCap());
        if (optionalDelay.isEmpty() || System.nanoTime() + optionalDelay.get().toNanos() >= refreshDeadline)
            return false;
        Duration delay = optionalDelay.get();
        Counter.builder(QuoteMetricConstants.RETRY_COUNTER)
                .tags(QuoteMetricConstants.LABEL_REASON, QuoteMetricConstants.REASON_TRANSIENT,
                        QuoteMetricConstants.LABEL_ATTEMPT, Integer.toString(attempt + 1))
                .register(metrics).increment();
        try {
            Thread.sleep(delay.toMillis());
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProviderUnavailableException();
        }
    }

    // Records a metric for a provider request, including the outcome, reason, and attempt number.
    private void requestMetric(String outcome, String reason, int attempt) {
        Counter.builder(QuoteMetricConstants.PROVIDER_REQUESTS_COUNTER)
                .tags(QuoteMetricConstants.LABEL_OUTCOME, outcome, QuoteMetricConstants.LABEL_REASON, reason,
                        QuoteMetricConstants.LABEL_ATTEMPT, Integer.toString(attempt + 1))
                .register(metrics).increment();
    }

    // Records the latency of a provider request, tagging it with the outcome.
    private void recordProviderLatency(Timer.Sample timer, String outcome) {
        timer.stop(Timer.builder(QuoteMetricConstants.PROVIDER_LATENCY_TIMER)
                .tag(QuoteMetricConstants.LABEL_OUTCOME, outcome).register(metrics));
    }

    // Determines the outcome (success or failure) based on the HTTP status code.
    private String statusOutcome(int status) {
        return status >= 200 && status < 300
                ? QuoteMetricConstants.OUTCOME_SUCCESS : QuoteMetricConstants.OUTCOME_FAILURE;
    }

    /**
     * Decodes only the documented Chart fields and rejects unsafe, contradictory
     * provider values.
     */
    ProviderQuote decode(String payload, ProviderListingCode requested) {
        try {
            JsonNode result = objectMapper.readTree(payload).path(YahooChartConstants.CHART)
                    .path(YahooChartConstants.RESULT);
            if (!result.isArray() || result.isEmpty())
                throw new MalformedProviderResponseException();
            JsonNode root = result.get(0);
            JsonNode meta = root.path(YahooChartConstants.META);
            String returned = text(meta, "symbol");
            if (returned == null
                    || !requested.publicCode().equals(returned.trim().toUpperCase(java.util.Locale.ROOT))) {
                throw new MalformedProviderResponseException();
            }
            ChartPoint fallback = rightmostClose(root.path(YahooChartConstants.TIMESTAMP),
                    root.path(YahooChartConstants.INDICATORS).path(YahooChartConstants.QUOTE));
            BigDecimal price = decimal(meta, YahooChartConstants.REGULAR_MARKET_PRICE);
            if (price == null && fallback != null)
                price = fallback.close();
            BigDecimal previousClose = first(decimal(meta, YahooChartConstants.PREVIOUS_CLOSE),
                    decimal(meta, YahooChartConstants.CHART_PREVIOUS_CLOSE));
            BigDecimal open = first(decimal(meta, YahooChartConstants.REGULAR_MARKET_OPEN),
                    firstChartOpen(root.path(YahooChartConstants.TIMESTAMP),
                            root.path(YahooChartConstants.INDICATORS).path(YahooChartConstants.QUOTE)));
            BigDecimal high = decimal(meta, "regularMarketDayHigh");
            BigDecimal low = decimal(meta, "regularMarketDayLow");
            Long volume = longValue(meta, "regularMarketVolume");
            Instant sourceTime = epoch(meta, "regularMarketTime");
            if (sourceTime == null && fallback != null)
                sourceTime = fallback.timestamp();
            validate(price, previousClose, open, high, low, volume, sourceTime);
            return new ProviderQuote(requested.publicCode(), text(meta, "currency"), price, previousClose, open, high,
                    low,
                    volume, price == null ? "UNKNOWN" : marketStatus(meta), sourceTime);
        } catch (MalformedProviderResponseException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new MalformedProviderResponseException();
        }
    }

    // Extracts the rightmost closing price from the given timestamps and quotes.
    private ChartPoint rightmostClose(JsonNode timestamps, JsonNode quotes) {
        if (!timestamps.isArray() || !quotes.isArray() || quotes.isEmpty())
            return null;
        JsonNode closes = quotes.get(0).path(YahooChartConstants.CLOSE);
        ChartPoint selected = null;
        for (int index = 0; index < Math.min(timestamps.size(), closes.size()); index++) {
            BigDecimal close = decimal(closes.get(index));
            Instant timestamp = epoch(timestamps.get(index));
            if (close != null && timestamp != null && close.signum() > 0
                    && (selected == null || !timestamp.isBefore(selected.timestamp()))) {
                selected = new ChartPoint(timestamp, close);
            }
        }
        return selected;
    }

    // Extracts the first opening price from the given timestamps and quotes.
    private BigDecimal firstChartOpen(JsonNode timestamps, JsonNode quotes) {
        if (!timestamps.isArray() || !quotes.isArray() || quotes.isEmpty())
            return null;
        JsonNode opens = quotes.get(0).path(YahooChartConstants.OPEN);
        for (int index = 0; index < Math.min(timestamps.size(), opens.size()); index++) {
            BigDecimal open = decimal(opens.get(index));
            if (open != null)
                return open;
        }
        return null;
    }

    // Validates the given market data fields, ensuring they meet expected constraints.
    private void validate(BigDecimal price, BigDecimal previousClose, BigDecimal open, BigDecimal high, BigDecimal low,
            Long volume, Instant timestamp) {
        if ((price != null && price.signum() <= 0) || (price != null && timestamp == null)
                || (previousClose != null && previousClose.signum() <= 0)
                || (open != null && open.signum() <= 0) || (high != null && high.signum() <= 0)
                || (low != null && low.signum() <= 0) || (volume != null && volume < 0)
                || (high != null && low != null && high.compareTo(low) < 0)
                // A no-price response remains valid UNAVAILABLE data even when it
                // carries optional market fields; range checks require a price.
                || (price != null && high != null && price.compareTo(high) > 0)
                || (price != null && low != null && price.compareTo(low) < 0)) {
            throw new MalformedProviderResponseException();
        }
    }
    // Converts the specified JSON node to a BigDecimal, handling missing or invalid values.
    private BigDecimal decimal(JsonNode node, String field) {
        return decimal(node.path(field));
    }

    // Converts the specified JSON node to a BigDecimal, handling missing or invalid values.
    private BigDecimal decimal(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull())
            return null;
        if (!node.isNumber())
            throw new MalformedProviderResponseException();
        try {
            BigDecimal value = node.decimalValue();
            return value == null ? null : value;
        } catch (RuntimeException exception) {
            throw new MalformedProviderResponseException();
        }
    }
    // Converts the specified JSON node to a Long, handling missing or invalid values.
    private Long longValue(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isMissingNode() || value.isNull())
            return null;
        if (!value.isIntegralNumber() || !value.canConvertToLong())
            throw new MalformedProviderResponseException();
        return value.longValue();
    }

    // Converts the specified JSON node to an Instant, handling missing or invalid values.
    private Instant epoch(JsonNode node, String field) {
        return epoch(node.path(field));
    }

    // Converts the specified JSON node to an Instant, handling missing or invalid values.
    private Instant epoch(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull())
            return null;
        if (!node.isIntegralNumber() || !node.canConvertToLong())
            throw new MalformedProviderResponseException();
        try {
            return Instant.ofEpochSecond(node.longValue());
        } catch (RuntimeException exception) {
            throw new MalformedProviderResponseException();
        }
    }

    // Converts the specified JSON node to a String, handling missing or invalid values.
    private String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isTextual() ? value.textValue() : null;
    }

    // Returns the first non-null BigDecimal value from the two provided values.
    private BigDecimal first(BigDecimal first, BigDecimal second) {
        return first != null ? first : second;
    }

    // Determines the market status based on the provided metadata.
    private String marketStatus(JsonNode meta) {
        return "REGULAR".equalsIgnoreCase(text(meta, "marketState")) ? "OPEN" : "UNKNOWN";
    }

    // Represents a single data point in a chart, consisting of a timestamp and a closing price.
    private record ChartPoint(Instant timestamp, BigDecimal close) {
    }
}
