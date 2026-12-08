package com.stockastic.identity.service.impl;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.stockastic.identity.audit.AuditAction;
import com.stockastic.identity.audit.AuditEventCommand;
import com.stockastic.identity.audit.AuditEventService;
import com.stockastic.identity.dto.response.AuthenticatedUserResponse;
import com.stockastic.identity.dto.response.LoginResponse;
import com.stockastic.identity.entity.RefreshSessionEntity;
import com.stockastic.identity.entity.UserAccountEntity;
import com.stockastic.identity.exception.AuthenticationUnavailableException;
import com.stockastic.identity.repository.RefreshSessionRepository;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.service.IdentitySessionService;
import com.stockastic.identity.service.SessionMetrics;
import com.stockastic.identity.service.SessionTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("database")
@RequiredArgsConstructor
public class IdentitySessionServiceImpl implements IdentitySessionService {
    private static final Set<String> ELIGIBLE_ROLES = Set.of("INVESTOR", "ADMIN", "REVIEWER");

    private final RefreshSessionRepository sessionRepository;
    private final UserAccountRepository accountRepository;
    private final SessionTokenService tokenService;
    private final AuditEventService auditEventService;
    private final SessionMetrics metrics;

    @Override
    @Transactional
    public RefreshResult refresh(String refreshToken, String correlationId) {
        Instant now = Instant.now();
        RefreshSessionEntity session = null;
        try {
            session = sessionRepository.findByTokenHashForUpdate(tokenService.fingerprint(refreshToken)).orElse(null);
            if (session == null) {
                return reject(null, AuditAction.SESSION_REFRESH_REJECTED, "TOKEN_UNKNOWN", correlationId, now,
                        "rejected", "invalid");
            }
            if (session.wasRotated()) {
                sessionRepository.revokeActiveFamily(session.getFamilyId(), now);
                audit(session.getUserId(), session.getFamilyId(), AuditAction.SESSION_REFRESH_REPLAYED,
                        "REJECTED", "TOKEN_REPLAY", correlationId, now);
                metrics.refresh("replay", "reused");
                return RefreshResult.rejected();
            }
            if (session.getRevokedAt() != null) {
                return reject(session, AuditAction.SESSION_REFRESH_REJECTED, "SESSION_REVOKED", correlationId, now,
                        "rejected", "revoked");
            }
            if (!now.isBefore(session.getExpiresAt())) {
                session.revoke(now);
                return reject(session, AuditAction.SESSION_REFRESH_REJECTED, "SESSION_EXPIRED", correlationId, now,
                        "rejected", "expired");
            }

            UserAccountEntity account = accountRepository.findById(session.getUserId()).orElse(null);
            if (account == null || !"ACTIVE".equals(account.getAccountStatus()) || !ELIGIBLE_ROLES.contains(account.getRole())) {
                sessionRepository.revokeActiveFamily(session.getFamilyId(), now);
                return reject(session, AuditAction.SESSION_REFRESH_REJECTED, "ACCOUNT_INELIGIBLE", correlationId, now,
                        "rejected", "ineligible");
            }

            String successorToken = tokenService.newRefreshToken();
            RefreshSessionEntity successor = RefreshSessionEntity.successor(
                    UUID.randomUUID(), session, tokenService.fingerprint(successorToken), now);
            sessionRepository.saveAndFlush(successor);
            session.rotateTo(successor, now);
            sessionRepository.saveAndFlush(session);

            SessionTokenService.IssuedAccessToken access;
            try {
                access = tokenService.issueAccessToken(account, now);
            } catch (RuntimeException exception) {
                throw new SessionSigningException(exception);
            }
            audit(account.getUserId(), session.getFamilyId(), AuditAction.SESSION_REFRESH_SUCCEEDED,
                    "SUCCESS", "NONE", correlationId, now);
            metrics.refresh("success", "none");
            return RefreshResult.rotated(new LoginResponse(access.value(), "Bearer", access.expiresInSeconds(),
                    new AuthenticatedUserResponse(account.getUserId(), account.getRole(), account.getAccountStatus())),
                    successorToken);
        } catch (RuntimeException exception) {
            String reason = exception instanceof SessionSigningException ? "signing"
                    : exception instanceof MandatoryAuditException ? "audit"
                    : exception instanceof DataAccessException ? "persistence" : "dependency";
            metrics.refresh("failure", reason);
            recordTechnicalFailure(session, correlationId, now);
            throw new AuthenticationUnavailableException();
        }
    }

    private RefreshResult reject(
            RefreshSessionEntity session,
            AuditAction action,
            String reason,
            String correlationId,
            Instant now,
            String metricOutcome,
            String metricReason) {
        UUID userId = session == null ? null : session.getUserId();
        UUID familyId = session == null ? null : session.getFamilyId();
        audit(userId, familyId, action, "REJECTED", reason, correlationId, now);
        metrics.refresh(metricOutcome, metricReason);
        return RefreshResult.rejected();
    }

    private void audit(
            UUID userId,
            UUID familyId,
            AuditAction action,
            String outcome,
            String reason,
            String correlationId,
            Instant now) {
        try {
            auditEventService.record(new AuditEventCommand(
                    userId == null ? "anonymous" : "user",
                    userId,
                    action.value(),
                    "refresh_session_family",
                    familyId,
                    outcome,
                    reason,
                    correlation(correlationId),
                    "session-refresh",
                    "session-refresh",
                    Map.of(),
                    Map.of(),
                    Map.of("channel", "gateway", "schema", "v1"),
                    now));
        } catch (RuntimeException exception) {
            throw new MandatoryAuditException(exception);
        }
    }

    private void recordTechnicalFailure(RefreshSessionEntity session, String correlationId, Instant now) {
        try {
            UUID userId = session == null ? null : session.getUserId();
            UUID familyId = session == null ? null : session.getFamilyId();
            auditEventService.recordFailure(new AuditEventCommand(
                    userId == null ? "anonymous" : "user",
                    userId,
                    AuditAction.SESSION_REFRESH_FAILED.value(),
                    "refresh_session_family",
                    familyId,
                    "FAILURE",
                    "TECHNICAL_FAILURE",
                    correlation(correlationId),
                    "session-refresh",
                    "session-refresh",
                    Map.of(),
                    Map.of(),
                    Map.of("channel", "gateway", "schema", "v1"),
                    now));
        } catch (RuntimeException ignored) {
            // Preserve the safe 503 contract even when failure-audit persistence is unavailable.
        }
    }

    private UUID correlation(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return UUID.randomUUID();
        }
    }

    private static final class SessionSigningException extends RuntimeException {
        private SessionSigningException(Throwable cause) { super(cause); }
    }

    private static final class MandatoryAuditException extends RuntimeException {
        private MandatoryAuditException(Throwable cause) { super(cause); }
    }
}
