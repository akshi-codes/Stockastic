package com.stockastic.identity.service;

import java.time.Instant;

import com.stockastic.identity.entity.UserAccountEntity;

public interface SessionTokenService {
    String newRefreshToken();

    String fingerprint(String token);

    IssuedAccessToken issueAccessToken(UserAccountEntity account, Instant issuedAt);

    record IssuedAccessToken(String value, long expiresInSeconds) { }
}
