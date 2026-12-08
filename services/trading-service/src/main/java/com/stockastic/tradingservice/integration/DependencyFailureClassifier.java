package com.stockastic.tradingservice.integration;

import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/** Single allow-listed classifier for dependency outcomes; it never exposes dependency payloads. */
public final class DependencyFailureClassifier {
    public DependencyUnavailableException classify(Throwable failure) {
        if (failure instanceof DependencyUnavailableException dependencyFailure) {
            return dependencyFailure;
        }
        if (failure instanceof RestClientResponseException response) {
            return new DependencyUnavailableException(
                    response.getStatusCode().is4xxClientError()
                            ? DependencyUnavailableException.Kind.UNAUTHORIZED_CALLER
                            : DependencyUnavailableException.Kind.UNAVAILABLE, failure);
        }
        if (failure instanceof ResourceAccessException) {
            return new DependencyUnavailableException(DependencyUnavailableException.Kind.TIMEOUT, failure);
        }
        return new DependencyUnavailableException(DependencyUnavailableException.Kind.UNAVAILABLE, failure);
    }

    public boolean isRetryable(DependencyUnavailableException failure) {
        return failure != null && (failure.kind() == DependencyUnavailableException.Kind.TIMEOUT
                || failure.kind() == DependencyUnavailableException.Kind.UNAVAILABLE);
    }
}
