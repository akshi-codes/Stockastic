package com.stockastic.marketdata.provider;

import com.stockastic.marketdata.config.MarketDataProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockastic.marketdata.constants.QuoteMetricConstants;
import com.stockastic.marketdata.exception.MalformedProviderResponseException;
import com.stockastic.marketdata.service.QuoteRefreshCoordinator;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Duration;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class YahooChartQuoteProviderTest {
    @Test
    void classifiesOnlyRateLimitAndServerErrorsAsTransient() {
        assertThat(YahooChartQuoteProvider.isTransient(429)).isTrue();
        assertThat(YahooChartQuoteProvider.isTransient(500)).isTrue();
        assertThat(YahooChartQuoteProvider.isTransient(404)).isFalse();
    }

    @Test
    void retryAfterAndJitterNeverExceedConfiguredOneSecondCap() {
        Duration cap = Duration.ofSeconds(1);
        assertThat(YahooChartQuoteProvider.retryDelay("120", 0, cap)).isEmpty();
        for (int attempt = 0; attempt < 4; attempt++) {
            assertThat(YahooChartQuoteProvider.retryDelay(null, attempt, cap)).hasValueSatisfying(delay -> assertThat(delay).isBetween(Duration.ZERO, cap));
        }
    }

    @Test
    void defaultsPreserveSharedProviderProtectionPolicy() {
        MarketDataProperties.Quote.ProviderPolicy policy = new MarketDataProperties.Quote.ProviderPolicy();
        assertThat(policy.getRequestsPerSecond()).isEqualTo(2);
        assertThat(policy.getMaxConcurrency()).isEqualTo(4);
        assertThat(policy.getCircuitFailureThreshold()).isEqualTo(5);
        assertThat(policy.getCircuitOpenDuration()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void decodesAValidatedChartPayloadAndPreservesItsEpochTimestamp() {
        YahooChartQuoteProvider provider = provider();
        var quote = provider.decode("""
                {"chart":{"result":[{"meta":{"symbol":"RELIANCE.NS","currency":"INR","regularMarketPrice":2921.45,"previousClose":2890.10,"regularMarketTime":1727092800},"timestamp":[1727092800],"indicators":{"quote":[{"close":[2921.45]}]}}]}}""",
                ProviderListingCode.fromPublicCode("RELIANCE.NS"));
        assertThat(quote.lastPrice()).isEqualByComparingTo("2921.45");
        assertThat(quote.providerTimestampUtc()).hasToString("2024-09-23T12:00:00Z");
    }

    @Test
    void rejectsNonNumericProviderValuesBeforeTheyReachTheCache() {
        assertThatThrownBy(() -> provider().decode("""
                {"chart":{"result":[{"meta":{"symbol":"RELIANCE.NS","currency":"INR","regularMarketPrice":"not-a-number","regularMarketTime":1727092800}}]}}""",
                ProviderListingCode.fromPublicCode("RELIANCE.NS"))).isInstanceOf(MalformedProviderResponseException.class);
    }

    @Test
    void mapsAnIdentityMatchedNoPricePayloadToAnUnavailableProviderQuote() {
        var quote = provider().decode("""
                {"chart":{"result":[{"meta":{"symbol":"RELIANCE.NS","currency":"INR"},"timestamp":[],"indicators":{"quote":[{"close":[null]}]}}]}}""",
                ProviderListingCode.fromPublicCode("RELIANCE.NS"));
        assertThat(quote.lastPrice()).isNull();
        assertThat(quote.providerTimestampUtc()).isNull();
        assertThat(quote.marketStatus()).isEqualTo("UNKNOWN");
    }

    @Test
    void acceptsOptionalMarketFieldsWhenAnIdentityMatchedPayloadHasNoPrice() {
        var quote = provider().decode("""
                {"chart":{"result":[{"meta":{"symbol":"RELIANCE.NS","currency":"INR","regularMarketDayHigh":3000.0,"regularMarketDayLow":2900.0,"regularMarketVolume":10},"timestamp":[],"indicators":{"quote":[{"close":[null]}]}}]}}""",
                ProviderListingCode.fromPublicCode("RELIANCE.NS"));

        assertThat(quote.lastPrice()).isNull();
        assertThat(quote.high()).isEqualByComparingTo("3000.0");
    }

    @Test
    void recordsProviderRequestAndLatencyForACompletedAttemptWithFixedLabels() throws Exception {
        var registry = new SimpleMeterRegistry();
        var client = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {"chart":{"result":[{"meta":{"symbol":"RELIANCE.NS","currency":"INR","regularMarketPrice":2921.45,"regularMarketTime":1727092800}}]}}""");
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        provider(registry, client, 0).fetchQuote(ProviderListingCode.fromPublicCode("RELIANCE.NS"));

        assertThat(registry.get(QuoteMetricConstants.PROVIDER_REQUESTS_COUNTER)
                .tags("outcome", "success", "reason", "http", "attempt", "1").counter().count()).isEqualTo(1);
        assertThat(registry.get(QuoteMetricConstants.PROVIDER_LATENCY_TIMER)
                .tag("outcome", "success").timer().count()).isEqualTo(1);
    }

    @Test
    void recordsFailureLatencyAndTransportReasonWhenTheProviderCannotBeReached() throws Exception {
        var registry = new SimpleMeterRegistry();
        var client = mock(HttpClient.class);
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new IOException("offline"));

        assertThatThrownBy(() -> provider(registry, client, 0)
                .fetchQuote(ProviderListingCode.fromPublicCode("RELIANCE.NS")))
                .isInstanceOf(com.stockastic.marketdata.exception.ProviderUnavailableException.class);

        assertThat(registry.get(QuoteMetricConstants.PROVIDER_REQUESTS_COUNTER)
                .tags("outcome", "failure", "reason", "transport", "attempt", "1").counter().count()).isEqualTo(1);
        assertThat(registry.get(QuoteMetricConstants.PROVIDER_LATENCY_TIMER)
                .tag("outcome", "failure").timer().count()).isEqualTo(1);
    }

    @Test
    void recordsEachRetryAttemptAndTheTransientRetryDecision() throws Exception {
        var registry = new SimpleMeterRegistry();
        var client = mock(HttpClient.class);
        HttpResponse<String> failedResponse = mock(HttpResponse.class);
        when(failedResponse.statusCode()).thenReturn(503);
        when(failedResponse.headers()).thenReturn(HttpHeaders.of(Map.of(), (name, value) -> true));
        HttpResponse<String> successfulResponse = mock(HttpResponse.class);
        when(successfulResponse.statusCode()).thenReturn(200);
        when(successfulResponse.body()).thenReturn("""
                {"chart":{"result":[{"meta":{"symbol":"RELIANCE.NS","currency":"INR","regularMarketPrice":2921.45,"regularMarketTime":1727092800}}]}}""");
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenReturn(failedResponse, successfulResponse);

        var policy = new MarketDataProperties.Quote.ProviderPolicy();
        policy.setRetries(1);
        policy.setRetryBackoffCap(Duration.ZERO);
        new YahooChartQuoteProvider(policy, registry, client, mock(QuoteRefreshCoordinator.class), new ObjectMapper())
                .fetchQuote(ProviderListingCode.fromPublicCode("RELIANCE.NS"));

        assertThat(registry.get(QuoteMetricConstants.PROVIDER_REQUESTS_COUNTER)
                .tags("outcome", "failure", "reason", "http", "attempt", "1").counter().count()).isEqualTo(1);
        assertThat(registry.get(QuoteMetricConstants.PROVIDER_REQUESTS_COUNTER)
                .tags("outcome", "success", "reason", "http", "attempt", "2").counter().count()).isEqualTo(1);
        assertThat(registry.get(QuoteMetricConstants.RETRY_COUNTER)
                .tags("reason", "transient", "attempt", "1").counter().count()).isEqualTo(1);
        assertThat(registry.get(QuoteMetricConstants.PROVIDER_LATENCY_TIMER)
                .tag("outcome", "failure").timer().count()).isEqualTo(1);
        assertThat(registry.get(QuoteMetricConstants.PROVIDER_LATENCY_TIMER)
                .tag("outcome", "success").timer().count()).isEqualTo(1);
    }

    private YahooChartQuoteProvider provider() {
        return provider(new SimpleMeterRegistry(), HttpClient.newHttpClient(), 1);
    }

    private YahooChartQuoteProvider provider(SimpleMeterRegistry registry, HttpClient client, int retries) {
        var policy = new MarketDataProperties.Quote.ProviderPolicy();
        policy.setRetries(retries);
        return new YahooChartQuoteProvider(policy, registry, client, mock(QuoteRefreshCoordinator.class), new ObjectMapper());
    }
}
