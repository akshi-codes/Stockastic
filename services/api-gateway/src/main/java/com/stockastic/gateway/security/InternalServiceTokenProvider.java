package com.stockastic.gateway.security;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.stockastic.gateway.config.InternalServiceAuthenticationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/** Obtains and briefly caches the Gateway's signed service token from Identity. */
@Component
@ConditionalOnProperty(name = "stockastic.security.internal.enabled", havingValue = "true")
public class InternalServiceTokenProvider implements InternalServiceTokenSupplier {

    private final WebClient webClient;
    private final InternalServiceAuthenticationProperties properties;
    private final AtomicReference<CachedToken> cachedToken = new AtomicReference<>();

    public InternalServiceTokenProvider(
            WebClient.Builder loadBalancedWebClientBuilder,
            InternalServiceAuthenticationProperties properties) {
        this.webClient = loadBalancedWebClientBuilder.build();
        this.properties = properties;
    }

    @Override
    public Mono<String> token() {
        CachedToken current = cachedToken.get();
        if (current != null && current.isUsable()) {
            return Mono.just(current.value());
        }

        return webClient.post()
                .uri(properties.tokenEndpointUri())
                .headers(headers -> headers.setBasicAuth(properties.clientId(), properties.clientSecret()))
                .retrieve()
                .onStatus(HttpStatusCode::is5xxServerError,
                        response -> response.createException().map(TransientTokenException::new))
                .bodyToMono(TokenResponse.class)
                .switchIfEmpty(Mono.error(new IllegalStateException("Identity returned an empty service token")))
                .filter(response -> StringUtils.hasText(response.accessToken()))
                .switchIfEmpty(Mono.error(new IllegalStateException("Identity returned an invalid service token")))
                .map(this::cache)
                .map(CachedToken::value)
                .timeout(properties.requestTimeout())
                .retryWhen(Retry.backoff(2, Duration.ofMillis(100))
                        .maxBackoff(Duration.ofSeconds(1))
                        .filter(TransientTokenException.class::isInstance))
                .doOnError(ignored -> cachedToken.set(null));
    }

    private CachedToken cache(TokenResponse response) {
        long expiresIn = Math.max(1, response.expiresIn());
        Instant usableUntil = Instant.now()
                .plusSeconds(expiresIn)
                .minus(properties.tokenRefreshSkew());
        CachedToken token = new CachedToken(response.accessToken(), usableUntil);
        cachedToken.set(token);
        return token;
    }

    private record CachedToken(String value, Instant usableUntil) {
        boolean isUsable() {
            return StringUtils.hasText(value) && Instant.now().isBefore(usableUntil);
        }
    }

    private record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") long expiresIn) { }

    private static final class TransientTokenException extends RuntimeException {
        private TransientTokenException(Throwable cause) {
            super("Identity service temporarily rejected the service-token request", cause);
        }
    }
}
