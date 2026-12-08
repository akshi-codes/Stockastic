package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.UUID;

import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.stockastic.identity.dto.request.LoginRequest;
import com.stockastic.identity.entity.RefreshSessionEntity;
import com.stockastic.identity.entity.UserAccountEntity;
import com.stockastic.identity.entity.UserCredentialEntity;
import com.stockastic.identity.exception.InvalidCredentialsException;
import com.stockastic.identity.exception.LoginRateLimitedException;
import com.stockastic.identity.repository.RefreshSessionRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.repository.UserCredentialRepository;
import com.stockastic.identity.service.IdentityAuthenticationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Runs only against an explicitly supplied disposable PostgreSQL integration database. */
@SpringBootTest(properties = "logging.structured.format.console=logstash")
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class IdentityLoginPostgresIntegrationTest {
    private static final RSAKey TEST_SIGNING_KEY = signingKey();

    @Autowired private IdentityAuthenticationService authenticationService;
    @Autowired private UserAccountRepository accountRepository;
    @Autowired private UserCredentialRepository credentialRepository;
    @Autowired private RefreshSessionRepository refreshSessionRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void signingProperties(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.signing-jwk", () -> TEST_SIGNING_KEY.toJSONString());
    }

    @Test
    void activeAccountCreatesIndependentHashedSessionsWithTheApprovedAccessLifetime() {
        UUID userId = UUID.randomUUID();
        String email = "login-" + userId + "@example.test";
        accountRepository.save(new UserAccountEntity(userId, email, "+91" + digits(userId), "Integration User"));
        credentialRepository.save(new UserCredentialEntity(userId, passwordEncoder.encode("ValidPassword!123"), "bcrypt"));

        var first = authenticationService.authenticate(new LoginRequest(email, "ValidPassword!123"), "198.51.100.10", UUID.randomUUID().toString());
        var second = authenticationService.authenticate(new LoginRequest(email, "ValidPassword!123"), "198.51.100.10", UUID.randomUUID().toString());

        assertThat(first.response().expiresIn()).isEqualTo(900);
        assertThat(first.refreshToken()).isNotEqualTo(second.refreshToken());
        assertThat(refreshSessionRepository.findByTokenHash(sha256(first.refreshToken()))).isPresent();
        assertThat(refreshSessionRepository.findByTokenHash(sha256(second.refreshToken()))).isPresent();
        assertThat(refreshSessionRepository.findAll().stream().filter(session -> session.getUserId().equals(userId)))
                .allSatisfy(session -> {
                    assertThat(session.getTokenHash()).hasSize(64);
                    assertThat(session.getExpiresAt()).isAfter(session.getIssuedAt());
                    assertThat(session.getRevokedAt()).isNull();
                }).hasSize(2);
    }

    @Test
    void throttleIsIsolatedByGatewaySuppliedClientSource() {
        String identifier = "unknown-" + UUID.randomUUID() + "@example.test";
        for (int attempt = 0; attempt < 5; attempt++) {
            assertThatThrownBy(() -> authenticationService.authenticate(new LoginRequest(identifier, "wrong-password"),
                    "198.51.100.11", UUID.randomUUID().toString())).isInstanceOf(InvalidCredentialsException.class);
        }
        assertThatThrownBy(() -> authenticationService.authenticate(new LoginRequest(identifier, "wrong-password"),
                "198.51.100.11", UUID.randomUUID().toString())).isInstanceOf(LoginRateLimitedException.class);
        assertThatThrownBy(() -> authenticationService.authenticate(new LoginRequest(identifier, "wrong-password"),
                "198.51.100.12", UUID.randomUUID().toString())).isInstanceOf(InvalidCredentialsException.class);
    }

    private static RSAKey signingKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("integration-test").generate();
        } catch (Exception exception) {
            throw new IllegalStateException("Could not generate the test-only signing key", exception);
        }
    }

    private static String digits(UUID value) {
        return value.toString().replaceAll("\\D", "").substring(0, 10);
    }

    private static String sha256(String value) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
