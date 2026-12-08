package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.stockastic.identity.dto.request.LoginRequest;
import com.stockastic.identity.entity.UserAccountEntity;
import com.stockastic.identity.entity.UserCredentialEntity;
import com.stockastic.identity.repository.RefreshSessionRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.repository.UserCredentialRepository;
import com.stockastic.identity.service.IdentityAuthenticationService;
import com.stockastic.identity.service.IdentitySessionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = "logging.structured.format.console=logstash")
@ActiveProfiles("database")
@EnabledIfSystemProperty(named = "postgres.integration-tests", matches = "true")
class IdentityRefreshPostgresIntegrationTest {
    private static final RSAKey TEST_KEY = key();

    @Autowired private IdentityAuthenticationService authentication;
    @Autowired private IdentitySessionService sessions;
    @Autowired private UserAccountRepository accounts;
    @Autowired private UserCredentialRepository credentials;
    @Autowired private RefreshSessionRepository refreshSessions;
    @Autowired private PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("security.jwt.signing-jwk", () -> TEST_KEY.toJSONString());
    }

    @Test
    void concurrentPresentationCreatesOneSuccessorThenDurablyRevokesOnlyThatFamily() throws Exception {
        UUID userId = UUID.randomUUID();
        String email = "refresh-" + userId + "@example.test";
        accounts.save(new UserAccountEntity(userId, email, "+91" + digits(userId), "Refresh User"));
        credentials.save(new UserCredentialEntity(userId, passwordEncoder.encode("ValidPassword!123"), "bcrypt"));
        var firstFamily = authentication.authenticate(new LoginRequest(email, "ValidPassword!123"), "test", UUID.randomUUID().toString());
        var unrelatedFamily = authentication.authenticate(new LoginRequest(email, "ValidPassword!123"), "test", UUID.randomUUID().toString());
        var root = refreshSessions.findByTokenHash(sha256(firstFamily.refreshToken())).orElseThrow();

        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<IdentitySessionService.RefreshResult> refresh = () -> sessions.refresh(firstFamily.refreshToken(), UUID.randomUUID().toString());
            var results = executor.invokeAll(List.of(refresh, refresh)).stream().map(future -> {
                try { return future.get(); } catch (Exception exception) { throw new IllegalStateException(exception); }
            }).toList();
            assertThat(results).extracting(IdentitySessionService.RefreshResult::status)
                    .containsExactlyInAnyOrder(IdentitySessionService.RefreshResult.Status.ROTATED,
                            IdentitySessionService.RefreshResult.Status.REJECTED);
        }

        var family = refreshSessions.findByFamilyIdOrderByIssuedAtAsc(root.getFamilyId());
        assertThat(family).hasSize(2).allSatisfy(row -> {
            assertThat(row.getExpiresAt()).isEqualTo(root.getExpiresAt());
            assertThat(row.getRevokedAt()).isNotNull();
        });
        assertThat(refreshSessions.findByTokenHash(sha256(unrelatedFamily.refreshToken())).orElseThrow().getRevokedAt()).isNull();
    }

    private static RSAKey key() {
        try { return new RSAKeyGenerator(2048).keyID("refresh-integration").generate(); }
        catch (Exception exception) { throw new IllegalStateException(exception); }
    }

    private static String digits(UUID value) { return value.toString().replaceAll("\\D", "").substring(0, 10); }

    private static String sha256(String value) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) { throw new IllegalStateException(exception); }
    }
}
