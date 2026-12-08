package com.stockastic.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.stockastic.identity.config.InternalServiceAuthenticationProperties;
import com.stockastic.identity.config.PortfolioProvisioningProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PortfolioWalletClientTest {
    private MockRestServiceServer server;
    private PortfolioWalletClient client;
    private RSAKey key;
    private final DiscoveryClient discovery = mock(DiscoveryClient.class);
    private final WalletProvisioningStore.Intent intent = new WalletProvisioningStore.Intent(
            UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());

    @BeforeEach
    void setup() throws Exception {
        key = new RSAKeyGenerator(2048).keyID("test-wallet-key").generate();
        JwtEncoder encoder = new NimbusJwtEncoder((selector, context) -> selector.select(new JWKSet(key)));
        ObjectProvider<JwtEncoder> encoders = mock(ObjectProvider.class);
        ObjectProvider<RSAKey> keys = mock(ObjectProvider.class);
        when(encoders.getIfAvailable()).thenReturn(encoder);
        when(keys.getIfAvailable()).thenReturn(key);
        when(discovery.getInstances("portfolio-service")).thenReturn(List.of(
                new DefaultServiceInstance("test", "portfolio-service", "portfolio.test", 8084, false)));
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new PortfolioWalletClient(builder.build(),
                new PortfolioProvisioningProperties("", "portfolio-service", null, null),
                new InternalServiceAuthenticationProperties(true, "X-Internal-Service-Token", "https://identity.test",
                        null, "stockastic", "identity-service", Duration.ofSeconds(60), List.of(), Map.of()),
                discovery, encoders, keys);
    }

    @Test
    void sendsSignedServiceIdentityAndOnlyAuthoritativeFields() throws Exception {
        var decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
        server.expect(requestTo("http://portfolio.test:8084/internal/v1/portfolio/account-wallet"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Idempotency-Key", intent.idempotencyKey().toString()))
                .andExpect(header("X-Correlation-Id", intent.correlationId().toString()))
                .andExpect(request -> {
                    var jwt = decoder.decode(request.getHeaders().getFirst("X-Internal-Service-Token"));
                    assertThat(jwt.getSubject()).isEqualTo("identity-service");
                    assertThat(jwt.getClaimAsString("service_name")).isEqualTo("identity-service");
                    assertThat(jwt.getClaimAsString("token_type")).isEqualTo("service");
                    assertThat(jwt.getClaimAsString("scope")).isEqualTo("internal");
                    assertThat(jwt.getClaimAsStringList("permissions"))
                            .containsExactly("portfolio.account-wallet.provision");
                    assertThat(jwt.getIssuer().toString()).isEqualTo("https://identity.test");
                    assertThat(jwt.getAudience()).containsExactly("stockastic");
                    assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofSeconds(60));
                    assertThat(request.getHeaders().getFirst("Authorization")).isNull();
                })
                .andExpect(content().json("""
                        {"userId":"%s","role":"INVESTOR","accountStatus":"ACTIVE"}
                        """.formatted(intent.userId()), org.springframework.test.json.JsonCompareMode.STRICT))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body(receipt("CREATED")));
        assertThat(client.provision(intent)).isEqualTo(PortfolioWalletClient.Outcome.CREATED);
        server.verify();
    }

    @Test
    void acceptsExistingPairWithoutRequiringZeroBalance() {
        server.expect(anything()).andRespond(withSuccess(receipt("RETRIEVED").replace("0.00", "25.00"), MediaType.APPLICATION_JSON));
        assertThat(client.provision(intent)).isEqualTo(PortfolioWalletClient.Outcome.RETRIEVED);
        server.verify();
    }

    @Test
    void malformedSuccessRequiresReconciliation() {
        server.expect(anything()).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThat(client.provision(intent)).isEqualTo(PortfolioWalletClient.Outcome.INVALID_RESPONSE);
        server.verify();
    }

    @Test
    void conflictingOrUnauthorizedRequestsAreNotRetried() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.CONFLICT));
        server.expect(anything()).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        assertThat(client.provision(intent)).isEqualTo(PortfolioWalletClient.Outcome.CONFLICT);
        assertThat(client.provision(intent)).isEqualTo(PortfolioWalletClient.Outcome.AUTH_REJECTED);
        server.verify();
    }

    @Test
    void unavailableAndAmbiguousTransportAreNotRetried() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        server.expect(anything()).andRespond(withException(new IOException("private upstream content")));
        assertThat(client.provision(intent)).isEqualTo(PortfolioWalletClient.Outcome.REMOTE_FAILURE);
        assertThat(client.provision(intent)).isEqualTo(PortfolioWalletClient.Outcome.AMBIGUOUS_TRANSPORT);
        server.verify();
    }

    @Test
    void absentDiscoveryInstanceMakesNoRequest() {
        when(discovery.getInstances("portfolio-service")).thenReturn(List.of());
        assertThat(client.provision(intent)).isEqualTo(PortfolioWalletClient.Outcome.SERVICE_UNAVAILABLE);
        server.verify();
    }

    private String receipt(String result) {
        return """
                {"accountId":"%s","walletId":"%s","currency":"INR","availableBalance":0.00,
                 "lockedBalance":0.00,"accountStatus":"ACTIVE","walletStatus":"HEALTHY",
                 "result":"%s","correlationId":"%s","createdAtUtc":"2026-09-28T00:00:00Z"}
                """.formatted(UUID.randomUUID(), UUID.randomUUID(), result, intent.correlationId());
    }
}
