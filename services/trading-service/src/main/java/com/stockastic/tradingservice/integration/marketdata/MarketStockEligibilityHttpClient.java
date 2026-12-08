package com.stockastic.tradingservice.integration.marketdata;

import com.stockastic.tradingservice.config.EligibilityClientProperties;
import com.stockastic.tradingservice.eligibility.StockEligibilityDecision;
import com.stockastic.tradingservice.integration.DependencyRequestMetadata;
import com.stockastic.tradingservice.integration.BoundedReadRetryPolicy;
import com.stockastic.tradingservice.integration.DependencyFailureClassifier;
import com.stockastic.tradingservice.integration.DependencyUnavailableException;
import com.stockastic.tradingservice.integration.InternalServiceTokenProvider;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.http.client.JdkClientHttpRequestFactory;

import java.net.http.HttpClient;
import java.time.Instant;
import java.util.UUID;

/** Read-only adapter for the approved Market Data stock eligibility contract. */
public class MarketStockEligibilityHttpClient implements MarketStockEligibilityClient {
    private static final String TARGET = "market-data-service";
    private final RestClient client;
    private final EligibilityClientProperties properties;
    private final InternalServiceTokenProvider tokenProvider;
    private final BoundedReadRetryPolicy retryPolicy;

    public MarketStockEligibilityHttpClient(RestClient.Builder builder, EligibilityClientProperties properties,
                                             InternalServiceTokenProvider tokenProvider) {
        var requestFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout()).build());
        requestFactory.setReadTimeout(properties.readTimeout());
        this.client = builder.requestFactory(requestFactory).build();
        this.properties = properties;
        this.tokenProvider = tokenProvider;
        this.retryPolicy = new BoundedReadRetryPolicy(properties.maxRetries(), new DependencyFailureClassifier());
    }

    /** Constructor used by contract tests and repository-supported in-memory transports. */
    public MarketStockEligibilityHttpClient(RestClient client, EligibilityClientProperties properties,
                                             InternalServiceTokenProvider tokenProvider) {
        this.client = client;
        this.properties = properties;
        this.tokenProvider = tokenProvider;
        this.retryPolicy = new BoundedReadRetryPolicy(properties.maxRetries(), new DependencyFailureClassifier());
    }

    @Override
    public StockEligibilityDecision getEligibility(UUID stockId, DependencyRequestMetadata metadata) {
        String token = tokenProvider.tokenFor(TARGET);
        if (token == null || token.isBlank()) {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.UNAUTHORIZED_CALLER);
        }
        return retryPolicy.execute(() -> {
          try {
            StockResponse response = client.get()
                    .uri(baseUrl(properties.marketDataBaseUrl()) + "/internal/v1/market/stocks/"
                            + stockId + "/eligibility")
                    .header("X-Internal-Service-Token", token)
                    .header("X-Correlation-Id", metadata.correlationId())
                    .retrieve()
                    .body(StockResponse.class);
            if (response == null || response.stockId() == null || response.freshness() == null
                    || response.exists() == null || response.active() == null
                    || response.supported() == null || response.tradable() == null) {
                throw new DependencyUnavailableException(DependencyUnavailableException.Kind.MALFORMED_RESPONSE);
            }
            if (!stockId.equals(response.stockId())) {
                throw new DependencyUnavailableException(DependencyUnavailableException.Kind.CONTRADICTORY_RESPONSE);
            }
            if (!"LIVE".equals(response.freshness()) && !"DELAYED".equals(response.freshness())) {
                throw new DependencyUnavailableException(DependencyUnavailableException.Kind.STALE_RESPONSE);
            }
            if (response.evaluatedAtUtc() != null && (response.evaluatedAtUtc().isAfter(Instant.now())
                    || response.evaluatedAtUtc().isBefore(Instant.now().minus(properties.maxResponseAge())))) {
                throw new DependencyUnavailableException(DependencyUnavailableException.Kind.STALE_RESPONSE);
            }
            return new StockEligibilityDecision(response.stockId(), response.exists(), response.active(),
                    response.supported(), response.tradable(), response.reasonCode(), response.evaluatedAtUtc(),
                    response.freshness());
          } catch (DependencyUnavailableException exception) {
            throw exception;
          } catch (RestClientResponseException exception) {
            throw new DependencyUnavailableException(
                    exception.getStatusCode().is4xxClientError()
                            ? DependencyUnavailableException.Kind.UNAUTHORIZED_CALLER
                            : DependencyUnavailableException.Kind.UNAVAILABLE, exception);
          } catch (ResourceAccessException exception) {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.TIMEOUT, exception);
          } catch (RestClientException | IllegalArgumentException exception) {
            throw new DependencyUnavailableException(DependencyUnavailableException.Kind.UNAVAILABLE, exception);
          }
        });
    }

    private String baseUrl(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private record StockResponse(UUID stockId, Boolean exists, Boolean active, Boolean supported, Boolean tradable,
                                 String reasonCode, Instant evaluatedAtUtc, String freshness) { }
}
