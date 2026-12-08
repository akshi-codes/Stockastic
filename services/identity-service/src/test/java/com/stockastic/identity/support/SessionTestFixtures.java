package com.stockastic.identity.support;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.stockastic.identity.entity.RefreshSessionEntity;
import com.stockastic.identity.entity.UserAccountEntity;
import org.springframework.security.oauth2.jwt.Jwt;

public final class SessionTestFixtures {
    public static final UUID INVESTOR_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    public static final UUID ADMIN_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    public static final UUID REVIEWER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    public static final Instant ISSUED_AT = Instant.parse("2026-09-25T10:00:00Z");
    public static final Instant EXPIRES_AT = Instant.parse("2026-10-25T10:00:00Z");

    private SessionTestFixtures() { }

    public static UserAccountEntity account(UUID userId, String role, String accountStatus, String kycStatus) {
        UserAccountEntity account = mock(UserAccountEntity.class);
        when(account.getUserId()).thenReturn(userId);
        when(account.getRole()).thenReturn(role);
        when(account.getAccountStatus()).thenReturn(accountStatus);
        when(account.getKycStatus()).thenReturn(kycStatus);
        return account;
    }

    public static UserAccountEntity persistedInvestor(UUID userId) {
        return new UserAccountEntity(userId, "investor-" + userId + "@example.test",
                "+91" + userId.toString().replaceAll("\\D", "").substring(0, 10), "Session Investor");
    }

    public static RefreshSessionEntity rootSession(UUID sessionId, UUID userId, String tokenHash) {
        return new RefreshSessionEntity(sessionId, userId, tokenHash, ISSUED_AT, EXPIRES_AT);
    }

    public static Jwt jwt(UUID userId, String role) {
        return new Jwt("access-token", ISSUED_AT, ISSUED_AT.plusSeconds(900),
                Map.of("alg", "RS256"), Map.of(
                        "sub", userId.toString(),
                        "aud", List.of("stockastic"),
                        "role", role,
                        "roles", List.of(role)));
    }
}
