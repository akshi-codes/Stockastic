package com.stockastic.identity.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.stockastic.identity.audit.AuditAction;
import com.stockastic.identity.audit.AuditEventCommand;
import com.stockastic.identity.audit.AuditEventService;
import com.stockastic.identity.config.LoginSessionProperties;
import com.stockastic.identity.dto.request.LoginRequest;
import com.stockastic.identity.dto.response.AuthenticatedUserResponse;
import com.stockastic.identity.dto.response.LoginResponse;
import com.stockastic.identity.entity.FailedLoginAttemptEntity;
import com.stockastic.identity.entity.RefreshSessionEntity;
import com.stockastic.identity.entity.UserAccountEntity;
import com.stockastic.identity.exception.AuthenticationUnavailableException;
import com.stockastic.identity.exception.InvalidCredentialsException;
import com.stockastic.identity.exception.LoginRateLimitedException;
import com.stockastic.identity.repository.FailedLoginAttemptRepository;
import com.stockastic.identity.repository.RefreshSessionRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.repository.UserCredentialRepository;
import com.stockastic.identity.service.IdentityAuthenticationService;
import com.stockastic.identity.service.SessionTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("database")
@RequiredArgsConstructor
public class IdentityAuthenticationServiceImpl implements IdentityAuthenticationService {
    public static final String TRUSTED_CLIENT_SOURCE_HEADER = "X-Stockastic-Client-Source";
    private final UserAccountRepository accountRepository;
    private final UserCredentialRepository credentialRepository;
    private final RefreshSessionRepository refreshSessionRepository;
    private final FailedLoginAttemptRepository failedLoginAttemptRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginSessionProperties loginProperties;
    private final SessionTokenService sessionTokenService;
    private final AuditEventService auditEventService;

    @Override
    @Transactional
    public AuthenticatedLogin authenticate(LoginRequest request, String trustedClientSource, String correlationId) {
        Instant now = Instant.now();
        String identifier = normalize(request.identifier());
        String identifierFingerprint = fingerprint(identifier);
        String sourceFingerprint = fingerprint(normalizeSource(trustedClientSource));
        try {
            if (failedLoginAttemptRepository.countByIdentifierFingerprintAndClientSourceFingerprintAndAttemptedAtAfter(
                    identifierFingerprint, sourceFingerprint, now.minus(loginProperties.failedAttemptWindow()))
                    >= loginProperties.maxFailedAttempts()) {
                recordFailure(null, correlationId, "RATE_LIMITED");
                throw new LoginRateLimitedException();
            }

            UserAccountEntity account = findAccount(identifier).orElse(null);
            boolean valid = account != null
                    && "ACTIVE".equals(account.getAccountStatus())
                    && credentialRepository.findById(account.getUserId())
                            .map(credential -> passwordEncoder.matches(request.password(), credential.getPasswordHash()))
                            .orElse(false);
            if (!valid) {
                failedLoginAttemptRepository.save(new FailedLoginAttemptEntity(UUID.randomUUID(), identifierFingerprint,
                        sourceFingerprint, now, now.plus(loginProperties.failedAttemptWindow())));
                recordFailure(account == null ? null : account.getUserId(), correlationId, "INVALID_CREDENTIALS");
                throw new InvalidCredentialsException();
            }

            String refreshToken = sessionTokenService.newRefreshToken();
            refreshSessionRepository.save(new RefreshSessionEntity(UUID.randomUUID(), account.getUserId(), sessionTokenService.fingerprint(refreshToken),
                    now, now.plus(loginProperties.refreshTokenTtl())));
            SessionTokenService.IssuedAccessToken accessToken = sessionTokenService.issueAccessToken(account, now);
            recordSuccess(account, correlationId);
            return new AuthenticatedLogin(new LoginResponse(accessToken.value(), "Bearer", accessToken.expiresInSeconds(),
                    new AuthenticatedUserResponse(account.getUserId(), account.getRole(), account.getAccountStatus())), refreshToken);
        } catch (InvalidCredentialsException | LoginRateLimitedException exception) {
            throw exception;
        } catch (DataAccessException | IllegalStateException exception) {
            throw new AuthenticationUnavailableException();
        }
    }

    private Optional<UserAccountEntity> findAccount(String identifier) {
        return identifier.contains("@") ? accountRepository.findByEmailNormalized(identifier) : accountRepository.findByMobileNormalized(identifier);
    }

    private String normalize(String value) { return value.trim().toLowerCase(Locale.ROOT); }
    private String normalizeSource(String value) { return value == null || value.isBlank() ? "unknown-client" : value.trim(); }

    private String fingerprint(String value) {
        try {
            return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private void recordSuccess(UserAccountEntity account, String correlationId) {
        auditEventService.record(new AuditEventCommand("user", account.getUserId(), AuditAction.AUTHENTICATION_SUCCEEDED.value(),
                "user_account", account.getUserId(), "SUCCESS", "NONE", correlation(correlationId), "login", "login",
                Map.of(), Map.of("status", "ACTIVE"), Map.of("channel", "gateway"), Instant.now()));
    }

    private void recordFailure(UUID userId, String correlationId, String reason) {
        auditEventService.recordFailure(new AuditEventCommand("anonymous", userId, AuditAction.AUTHENTICATION_FAILED.value(),
                "user_account", userId, "FAILURE", reason, correlation(correlationId), "login", "login",
                Map.of(), Map.of(), Map.of("channel", "gateway"), Instant.now()));
    }

    private UUID correlation(String value) {
        try { return UUID.fromString(value); } catch (IllegalArgumentException | NullPointerException ignored) { return UUID.randomUUID(); }
    }
}
