package com.stockastic.identity.service;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.nimbusds.jose.jwk.RSAKey;
import com.stockastic.identity.config.InternalServiceAuthenticationProperties;
import com.stockastic.identity.config.PortfolioProvisioningProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
@Profile("database")
public class PortfolioWalletClient {
    private static final String PATH = "/internal/v1/portfolio/account-wallet";
    private final RestClient http;
    private final PortfolioProvisioningProperties properties;
    private final InternalServiceAuthenticationProperties internal;
    private final DiscoveryClient discovery;
    private final ObjectProvider<JwtEncoder> encoder;
    private final ObjectProvider<RSAKey> signingKey;

    public PortfolioWalletClient(@Qualifier("portfolioRestClient") RestClient http,
            PortfolioProvisioningProperties properties, InternalServiceAuthenticationProperties internal,
            DiscoveryClient discovery, ObjectProvider<JwtEncoder> encoder, ObjectProvider<RSAKey> signingKey) {
        this.http = http;
        this.properties = properties;
        this.internal = internal;
        this.discovery = discovery;
        this.encoder = encoder;
        this.signingKey = signingKey;
    }

    public Outcome provision(WalletProvisioningStore.Intent intent) {
        try {
            JwtEncoder jwtEncoder = encoder.getIfAvailable();
            RSAKey key = signingKey.getIfAvailable();
            if (!internal.enabled() || jwtEncoder == null || key == null) return Outcome.AUTH_UNAVAILABLE;
            URI origin = origin();
            if (origin == null) return Outcome.SERVICE_UNAVAILABLE;
            Instant now = Instant.now();
            JwtClaimsSet claims = JwtClaimsSet.builder()
                    .issuer(internal.issuerUri()).audience(List.of(internal.audience()))
                    .subject("identity-service").issuedAt(now).expiresAt(now.plus(internal.tokenTtl()))
                    .claim("service_name", "identity-service").claim("token_type", "service")
                    .claim("scope", "internal")
                    .claim("permissions", List.of("portfolio.account-wallet.provision")).build();
            String token = jwtEncoder.encode(JwtEncoderParameters.from(
                    JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build(), claims)).getTokenValue();
            var response = http.post().uri(origin.resolve(PATH))
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(internal.headerName(), token)
                    .header("X-Correlation-Id", intent.correlationId().toString())
                    .header("X-Idempotency-Key", intent.idempotencyKey().toString())
                    .body(new Request(intent.userId(), "INVESTOR", "ACTIVE"))
                    .retrieve().toEntity(Receipt.class);
            Receipt receipt = response.getBody();
            if (receipt == null || !receipt.valid(intent.correlationId())) return Outcome.INVALID_RESPONSE;
            if (response.getStatusCode().value() == 201 && "CREATED".equals(receipt.result())
                    && receipt.availableBalance().signum() == 0 && receipt.lockedBalance().signum() == 0) {
                return Outcome.CREATED;
            }
            if (response.getStatusCode().value() == 200 && "RETRIEVED".equals(receipt.result())) return Outcome.RETRIEVED;
            return Outcome.INVALID_RESPONSE;
        } catch (RestClientResponseException exception) {
            return switch (exception.getStatusCode().value()) {
                case 401, 403 -> Outcome.AUTH_REJECTED;
                case 409 -> Outcome.CONFLICT;
                default -> Outcome.REMOTE_FAILURE;
            };
        } catch (ResourceAccessException exception) {
            return Outcome.AMBIGUOUS_TRANSPORT;
        } catch (RuntimeException exception) {
            // Never persist/log exception messages: HTTP errors can contain tokens or private payloads.
            return Outcome.CLIENT_FAILURE;
        }
    }

    private URI origin() {
        if (!properties.baseUrl().isBlank()) return URI.create(properties.baseUrl());
        return discovery.getInstances(properties.serviceId()).stream().findFirst().map(instance -> instance.getUri()).orElse(null);
    }

    public enum Outcome {
        CREATED, RETRIEVED, INELIGIBLE, AUTH_UNAVAILABLE, SERVICE_UNAVAILABLE, AUTH_REJECTED,
        CONFLICT, REMOTE_FAILURE, AMBIGUOUS_TRANSPORT, INVALID_RESPONSE, CLIENT_FAILURE;

        public boolean succeeded() { return this == CREATED || this == RETRIEVED; }
    }

    public record Request(UUID userId, String role, String accountStatus) { }

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    public record Receipt(UUID accountId, UUID walletId, String currency, BigDecimal availableBalance,
            BigDecimal lockedBalance, String accountStatus, String walletStatus, String result, UUID correlationId) {
        boolean valid(UUID expectedCorrelation) {
            return accountId != null && walletId != null && "INR".equals(currency)
                    && availableBalance != null && availableBalance.signum() >= 0
                    && lockedBalance != null && lockedBalance.signum() >= 0
                    && "ACTIVE".equals(accountStatus) && "HEALTHY".equals(walletStatus)
                    && expectedCorrelation.equals(correlationId);
        }
    }
}
