package com.stockastic.portfolio.client;

import com.stockastic.portfolio.constants.PortfolioServiceConstants;
import com.stockastic.portfolio.dto.request.MarketValuationRequestV1;
import com.stockastic.portfolio.dto.response.MarketValuationResponseV1;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Client for interacting with the Market Data Valuation service.
 * Provides methods to request market valuations for a list of stock IDs.
 *
 * @author Nitya Aishwarya Chitra
 * @version 1.0
 *
 */
public final class MarketDataValuationClient {
    private static final String MARKET_DATA_SERVICE = "market-data-service";
    private static final String VALUATION_PATH = "/internal/v1/market/valuations";

    private final DiscoveryClient discoveryClient;
    private final RestClient restClient;
    private final ServiceTokenProvider tokenProvider;

    public MarketDataValuationClient(
            DiscoveryClient discoveryClient,
            RestClient restClient,
            ServiceTokenProvider tokenProvider) {
        this.discoveryClient = discoveryClient;
        this.restClient = restClient;
        this.tokenProvider = tokenProvider;
    }

    /**
     * Requests a market valuation for the specified list of stock IDs.
     * @param stockIds the list of stock IDs to be valued
     * @param correlationId the correlation ID for tracing the request
     * @param deadlineAt the deadline timestamp for the request
     * @return the market valuation response containing the valuations for the specified stock IDs
     */
    public MarketValuationResponseV1 value(
            List<UUID> stockIds,
            String correlationId,
            String deadlineAt) {
        if (stockIds == null || stockIds.isEmpty()) {
            throw new IllegalArgumentException("stockIds must contain at least one identifier");
        }
        ServiceInstance instance = discoveryClient.getInstances(MARKET_DATA_SERVICE).stream()
                .findFirst()
                .orElseThrow(() -> new MarketDataDependencyException(
                        "Market Data service discovery returned no healthy instance.", true));
        URI endpoint = instance.getUri().resolve(VALUATION_PATH);

        try {
            RequestHeaders requestHeaders = new RequestHeaders(
                    tokenProvider.currentToken(),
                    correlationId,
                    deadlineAt,
                    "1");
            return restClient.post()
                    .uri(endpoint)
                    .headers(headers -> headers.addAll(requestHeaders.asHttpHeaders()))
                    .body(new MarketValuationRequestV1(stockIds))
                    .retrieve()
                    .body(MarketValuationResponseV1.class);
        } catch (RestClientResponseException exception) {
            boolean retryable = exception.getStatusCode().is5xxServerError()
                    || exception.getStatusCode().value() == 429;
            throw new MarketDataDependencyException(
                    retryable ? "Market Data is temporarily unavailable."
                            : "Market Data rejected the valuation request.", retryable, exception);
        } catch (RestClientException exception) {
            throw new MarketDataDependencyException(
                    "Market Data could not be reached.", true, exception);
        }
    }


    /**
     * Represents the HTTP headers required for making requests to the Market Data Valuation service.
     * This record encapsulates the necessary headers for the request.
     * @param internalToken the internal service token for authentication
     * @param correlationId the correlation ID for tracing the request
     * @param deadlineAt the deadline timestamp for the request
     * @param contractVersion the version of the contract being used
     */
    public record RequestHeaders(String internalToken, String correlationId, String deadlineAt,
                                 String contractVersion) {
        public HttpHeaders asHttpHeaders() {
            HttpHeaders headers = new HttpHeaders();
            headers.set(
                    PortfolioServiceConstants.X_INTERNAL_SERVICE_TOKEN_HEADER,
                    internalToken);
            headers.set(
                    PortfolioServiceConstants.X_CORRELATION_ID_HEADER,
                    correlationId);
            headers.set(
                    PortfolioServiceConstants.X_DEADLINE_AT_HEADER,
                    deadlineAt);
            headers.set(
                    PortfolioServiceConstants.CONTRACT_VERSION_HEADER,
                    contractVersion);
            return headers;
        }
    }
}
