package com.stockastic.identity.service;

import static com.stockastic.identity.support.SessionTestFixtures.EXPIRES_AT;
import static com.stockastic.identity.support.SessionTestFixtures.INVESTOR_ID;
import static com.stockastic.identity.support.SessionTestFixtures.account;
import static com.stockastic.identity.support.SessionTestFixtures.rootSession;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import com.stockastic.identity.audit.AuditEventService;
import com.stockastic.identity.dto.response.LoginResponse;
import com.stockastic.identity.entity.RefreshSessionEntity;
import com.stockastic.identity.exception.AuthenticationUnavailableException;
import com.stockastic.identity.repository.RefreshSessionRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.service.impl.IdentitySessionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class IdentitySessionServiceTest {
    private RefreshSessionRepository sessions;
    private UserAccountRepository accounts;
    private SessionTokenService tokens;
    private AuditEventService audit;
    private SessionMetrics metrics;
    private IdentitySessionService service;
    private RefreshSessionEntity root;

    @BeforeEach
    void setUp() {
        sessions = mock(RefreshSessionRepository.class);
        accounts = mock(UserAccountRepository.class);
        tokens = mock(SessionTokenService.class);
        audit = mock(AuditEventService.class);
        metrics = mock(SessionMetrics.class);
        service = new IdentitySessionServiceImpl(sessions, accounts, tokens, audit, metrics);
        root = rootSession(UUID.randomUUID(), INVESTOR_ID, "root-hash");
        when(tokens.fingerprint("root-token")).thenReturn("root-hash");
        when(sessions.findByTokenHashForUpdate("root-hash")).thenReturn(Optional.of(root));
        var activeInvestor = account(INVESTOR_ID, "INVESTOR", "ACTIVE", "APPROVED");
        when(accounts.findById(INVESTOR_ID)).thenReturn(Optional.of(activeInvestor));
        when(tokens.newRefreshToken()).thenReturn("successor-token");
        when(tokens.fingerprint("successor-token")).thenReturn("successor-hash");
        when(tokens.issueAccessToken(any(), any())).thenReturn(new SessionTokenService.IssuedAccessToken("access", 900));
        when(sessions.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void rotatesOnceAndPreservesTheFamilyAbsoluteExpiry() {
        IdentitySessionService.RefreshResult result = service.refresh("root-token", UUID.randomUUID().toString());

        assertThat(result.status()).isEqualTo(IdentitySessionService.RefreshResult.Status.ROTATED);
        assertThat(result.response()).isEqualTo(new LoginResponse("access", "Bearer", 900, result.response().user()));
        ArgumentCaptor<RefreshSessionEntity> saved = ArgumentCaptor.forClass(RefreshSessionEntity.class);
        verify(sessions, org.mockito.Mockito.atLeastOnce()).saveAndFlush(saved.capture());
        RefreshSessionEntity successor = saved.getAllValues().stream()
                .filter(value -> "successor-hash".equals(value.getTokenHash())).findFirst().orElseThrow();
        assertThat(successor.getFamilyId()).isEqualTo(root.getFamilyId());
        assertThat(successor.getExpiresAt()).isEqualTo(EXPIRES_AT);
        assertThat(root.getReplacedBySessionId()).isEqualTo(successor.getSessionId());
        verify(metrics).refresh("success", "none");
    }

    @Test
    void predecessorReuseRevokesOnlyItsFamilyAndReturnsACommittedRejection() {
        RefreshSessionEntity successor = RefreshSessionEntity.successor(UUID.randomUUID(), root, "next", root.getIssuedAt().plusSeconds(1));
        root.rotateTo(successor, root.getIssuedAt().plusSeconds(1));

        IdentitySessionService.RefreshResult result = service.refresh("root-token", UUID.randomUUID().toString());

        assertThat(result.status()).isEqualTo(IdentitySessionService.RefreshResult.Status.REJECTED);
        verify(sessions).revokeActiveFamily(org.mockito.ArgumentMatchers.eq(root.getFamilyId()), org.mockito.ArgumentMatchers.any());
        verify(metrics).refresh("replay", "reused");
    }

    @Test
    void ineligibleAccountRevokesThePresentedFamily() {
        var blockedInvestor = account(INVESTOR_ID, "INVESTOR", "BLOCKED", "APPROVED");
        when(accounts.findById(INVESTOR_ID)).thenReturn(Optional.of(blockedInvestor));
        assertThat(service.refresh("root-token", "correlation").status())
                .isEqualTo(IdentitySessionService.RefreshResult.Status.REJECTED);
        verify(sessions).revokeActiveFamily(org.mockito.ArgumentMatchers.eq(root.getFamilyId()), org.mockito.ArgumentMatchers.any());
        verify(metrics).refresh("rejected", "ineligible");
    }

    @Test
    void signingOrMandatoryAuditFailureMapsToUnavailable() {
        doThrow(new IllegalStateException("signing unavailable")).when(tokens).issueAccessToken(any(), any());
        assertThatThrownBy(() -> service.refresh("root-token", "correlation"))
                .isInstanceOf(AuthenticationUnavailableException.class);
        verify(audit).recordFailure(any());

        setUp();
        doAnswer(invocation -> { throw new IllegalStateException("audit unavailable"); }).when(audit).record(any());
        assertThatThrownBy(() -> service.refresh("root-token", "correlation"))
                .isInstanceOf(AuthenticationUnavailableException.class);
    }
}
