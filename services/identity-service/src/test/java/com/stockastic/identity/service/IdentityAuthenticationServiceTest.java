package com.stockastic.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.stockastic.identity.audit.AuditEventCommand;
import com.stockastic.identity.audit.AuditEventService;
import com.stockastic.identity.config.LoginSessionProperties;
import com.stockastic.identity.dto.request.LoginRequest;
import com.stockastic.identity.entity.FailedLoginAttemptEntity;
import com.stockastic.identity.entity.RefreshSessionEntity;
import com.stockastic.identity.entity.UserAccountEntity;
import com.stockastic.identity.entity.UserCredentialEntity;
import com.stockastic.identity.exception.InvalidCredentialsException;
import com.stockastic.identity.exception.LoginRateLimitedException;
import com.stockastic.identity.repository.FailedLoginAttemptRepository;
import com.stockastic.identity.repository.RefreshSessionRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.repository.UserCredentialRepository;
import com.stockastic.identity.service.impl.IdentityAuthenticationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class IdentityAuthenticationServiceTest {
    private UserAccountRepository accounts;
    private UserCredentialRepository credentials;
    private RefreshSessionRepository sessions;
    private FailedLoginAttemptRepository failures;
    private AuditEventService audit;
    private IdentityAuthenticationService service;

    @BeforeEach
    void setUp() throws Exception {
        accounts = mock(UserAccountRepository.class);
        credentials = mock(UserCredentialRepository.class);
        sessions = mock(RefreshSessionRepository.class);
        failures = mock(FailedLoginAttemptRepository.class);
        audit = mock(AuditEventService.class);
        SessionTokenService tokenService = mock(SessionTokenService.class);
        when(tokenService.newRefreshToken()).thenReturn("r".repeat(43));
        when(tokenService.fingerprint(anyString())).thenReturn("a".repeat(64));
        when(tokenService.issueAccessToken(any(), any()))
                .thenReturn(new SessionTokenService.IssuedAccessToken("access-token", 900));
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
        service = new IdentityAuthenticationServiceImpl(accounts, credentials, sessions, failures, passwordEncoder,
                new LoginSessionProperties("refresh", "/api/v1/identity/auth", false, Duration.ofDays(30), Duration.ofMinutes(15), 5),
                tokenService, audit);
        when(failures.countByIdentifierFingerprintAndClientSourceFingerprintAndAttemptedAtAfter(anyString(), anyString(), any())).thenReturn(0L);
    }

    @Test
    void authenticatesOnlyActiveCredentialsAndPersistsOpaqueIndependentSession() {
        UUID userId = UUID.randomUUID();
        UserAccountEntity account = new UserAccountEntity(userId, "investor@example.com", "+919876543210", "Asha Rao");
        when(accounts.findByEmailNormalized("investor@example.com")).thenReturn(Optional.of(account));
        when(credentials.findById(userId)).thenReturn(Optional.of(new UserCredentialEntity(userId,
                new BCryptPasswordEncoder(4).encode("ValidPassword!123"), "bcrypt")));

        var result = service.authenticate(new LoginRequest(" INVESTOR@EXAMPLE.COM ", "ValidPassword!123"), "203.0.113.10", UUID.randomUUID().toString());

        ArgumentCaptor<RefreshSessionEntity> session = ArgumentCaptor.forClass(RefreshSessionEntity.class);
        verify(sessions).save(session.capture());
        assertThat(result.response().accessToken()).isEqualTo("access-token");
        assertThat(result.response().expiresIn()).isEqualTo(900);
        assertThat(result.refreshToken()).hasSize(43);
        assertThat(session.getValue().getTokenHash()).hasSize(64).isNotEqualTo(result.refreshToken());
        assertThat(session.getValue().getExpiresAt()).isAfter(session.getValue().getIssuedAt());
        ArgumentCaptor<AuditEventCommand> event = ArgumentCaptor.forClass(AuditEventCommand.class);
        verify(audit).record(event.capture());
        assertThat(event.getValue().metadata()).doesNotContainKeys("password", "token", "identifier", "source");
    }

    @Test
    void recordsFingerprintedFailureWithoutDisclosingUnknownAccount() {
        when(accounts.findByEmailNormalized("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.authenticate(new LoginRequest("unknown@example.com", "wrong"), "203.0.113.10", "not-a-uuid"))
                .isInstanceOf(InvalidCredentialsException.class);

        ArgumentCaptor<FailedLoginAttemptEntity> attempt = ArgumentCaptor.forClass(FailedLoginAttemptEntity.class);
        verify(failures).save(attempt.capture());
        assertThat(attempt.getValue().getIdentifierFingerprint()).hasSize(64).isNotEqualTo("unknown@example.com");
        assertThat(attempt.getValue().getClientSourceFingerprint()).hasSize(64).isNotEqualTo("203.0.113.10");
        verify(sessions, never()).save(any());
    }

    @Test
    void rejectsBeforeCredentialVerificationWhenTheRollingWindowIsExhausted() {
        when(failures.countByIdentifierFingerprintAndClientSourceFingerprintAndAttemptedAtAfter(anyString(), anyString(), any())).thenReturn(5L);

        assertThatThrownBy(() -> service.authenticate(new LoginRequest("investor@example.com", "password"), "203.0.113.10", UUID.randomUUID().toString()))
                .isInstanceOf(LoginRateLimitedException.class);

        verify(credentials, never()).findById(any());
        verify(sessions, never()).save(any());
    }

    @Test
    void treatsIneligibleAccountsLikeUnknownCredentialsWithoutCreatingASession() {
        UserAccountEntity inactive = mock(UserAccountEntity.class);
        when(inactive.getUserId()).thenReturn(UUID.randomUUID());
        when(inactive.getAccountStatus()).thenReturn("BLOCKED");
        when(accounts.findByEmailNormalized("blocked@example.com")).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.authenticate(new LoginRequest("blocked@example.com", "password"), "203.0.113.10", UUID.randomUUID().toString()))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("The credentials are invalid or this account cannot sign in.");

        verify(credentials, never()).findById(any());
        verify(sessions, never()).save(any());
    }
}
