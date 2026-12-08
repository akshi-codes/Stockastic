package com.stockastic.tradingservice.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.URI;
import java.util.UUID;

/**
 * Trading transport for the six approved Portfolio reservation surfaces. The
 * request/response JSON remains owned by Portfolio and Trading domain stories;
 * this client does not define or mutate business fields.
 */
public final class PortfolioReservationClient {
    public static final String CASH_RESERVATION = "/internal/v1/portfolio/reservations/cash";
    public static final String HOLDINGS_RESERVATION = "/internal/v1/portfolio/reservations/holdings";
    public static final String RESERVATION_LOOKUP = "/internal/v1/portfolio/reservations/{reservationId}";
    public static final String RESERVATION_COMMIT = "/internal/v1/portfolio/reservations/{reservationId}/commit";
    public static final String RESERVATION_RELEASE = "/internal/v1/portfolio/reservations/{reservationId}/release";
    public static final String RESERVATION_RECONCILE = "/internal/v1/portfolio/reservations/{reservationId}/reconcile";

    private final DiscoveryClient discoveryClient;
    private final RestClient restClient;
    private final ServiceTokenProvider tokenProvider;

    public PortfolioReservationClient(
            DiscoveryClient discoveryClient,
            RestClient restClient,
            ServiceTokenProvider tokenProvider) {
        this.discoveryClient = discoveryClient;
        this.restClient = restClient;
        this.tokenProvider = tokenProvider;
    }

    public JsonNode reserveCash(Object request, String idempotencyKey, String correlationId, String deadlineAt) {
        return post(CASH_RESERVATION, request, requireIdempotencyKey(idempotencyKey), correlationId, deadlineAt);
    }

    public JsonNode reserveHoldings(Object request, String idempotencyKey, String correlationId, String deadlineAt) {
        return post(HOLDINGS_RESERVATION, request, requireIdempotencyKey(idempotencyKey), correlationId, deadlineAt);
    }

    public JsonNode lookup(UUID reservationId, String correlationId, String deadlineAt) {
        return get(path(RESERVATION_LOOKUP, reservationId), correlationId, deadlineAt);
    }

    public JsonNode commit(UUID reservationId, Object request, String idempotencyKey,
                           String correlationId, String deadlineAt) {
        return post(path(RESERVATION_COMMIT, reservationId), request, requireIdempotencyKey(idempotencyKey), correlationId, deadlineAt);
    }

    public JsonNode release(UUID reservationId, Object request, String idempotencyKey,
                            String correlationId, String deadlineAt) {
        return post(path(RESERVATION_RELEASE, reservationId), request, requireIdempotencyKey(idempotencyKey), correlationId, deadlineAt);
    }

    public JsonNode reconcile(UUID reservationId, Object request, String idempotencyKey,
                              String correlationId, String deadlineAt) {
        return post(path(RESERVATION_RECONCILE, reservationId), request, requireIdempotencyKey(idempotencyKey), correlationId, deadlineAt);
    }

    private JsonNode post(String path, Object request, String idempotencyKey,
                          String correlationId, String deadlineAt) {
        try {
            return restClient.post()
                    .uri(resolve(path))
                    .headers(headers -> applyHeaders(headers, idempotencyKey, correlationId, deadlineAt))
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException exception) {
            throw new PortfolioDependencyException(
                    exception.getStatusCode().is5xxServerError() || exception.getStatusCode().value() == 429,
                    exception);
        } catch (RestClientException exception) {
            throw new PortfolioDependencyException(true, exception);
        }
    }

    private JsonNode get(String path, String correlationId, String deadlineAt) {
        try {
            return restClient.get()
                    .uri(resolve(path))
                    .headers(headers -> applyHeaders(headers, null, correlationId, deadlineAt))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException exception) {
            throw new PortfolioDependencyException(true, exception);
        }
    }

    private URI resolve(String path) {
        ServiceInstance instance = discoveryClient.getInstances("portfolio-service").stream()
                .findFirst()
                .orElseThrow(() -> new PortfolioDependencyException(true,
                        new IllegalStateException("Portfolio service discovery returned no healthy instance.")));
        return instance.getUri().resolve(path);
    }

    private void applyHeaders(org.springframework.http.HttpHeaders headers, String idempotencyKey,
                              String correlationId, String deadlineAt) {
        headers.set("X-Internal-Service-Token", tokenProvider.currentToken());
        headers.set("X-Correlation-Id", correlationId);
        headers.set("X-Deadline-At", deadlineAt);
        headers.set("Contract-Version", "1");
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            headers.set("X-Idempotency-Key", idempotencyKey);
        }
    }

    private String requireIdempotencyKey(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Mutation calls require X-Idempotency-Key");
        }
        try {
            UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("X-Idempotency-Key must be a UUID", exception);
        }
        return value;
    }

    private String path(String template, UUID reservationId) {
        return template.replace("{reservationId}", reservationId.toString());
    }
}
