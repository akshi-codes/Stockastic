package com.stockastic.identity.service.impl;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.stockastic.identity.audit.AuditAction;
import com.stockastic.identity.audit.AuditEventCommand;
import com.stockastic.identity.audit.AuditEventService;
import com.stockastic.identity.dto.response.CurrentUserResponse;
import com.stockastic.identity.entity.UserAccountEntity;
import com.stockastic.identity.exception.AuthenticationUnavailableException;
import com.stockastic.identity.exception.CurrentUserForbiddenException;
import com.stockastic.identity.exception.CurrentUserUnauthorizedException;
import com.stockastic.identity.repository.UserAccountRepository;
import com.stockastic.identity.service.CurrentUserService;
import com.stockastic.identity.service.SessionMetrics;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("database")
@RequiredArgsConstructor
public class CurrentUserServiceImpl implements CurrentUserService {
    private static final Set<String> DENIED_STATUSES = Set.of("BLOCKED", "INACTIVE", "DELETED");
    private static final Set<String> SUPPORTED_ROLES = Set.of("INVESTOR", "ADMIN", "REVIEWER");

    private final UserAccountRepository accountRepository;
    private final AuditEventService auditEventService;
    private final SessionMetrics metrics;

    @Override
    @Transactional
    public CurrentUserResponse getCurrentUser(UUID verifiedSubject, String correlationId) {
        Instant now = Instant.now();
        try {
            UserAccountEntity account = accountRepository.findById(verifiedSubject).orElse(null);
            if (account == null) {
                auditDenial(null, verifiedSubject, "MISSING_ACCOUNT",
                        correlationId, now);
                metrics.currentUser("unauthorized", "missing_account");
                throw new CurrentUserUnauthorizedException();
            }
            if (DENIED_STATUSES.contains(account.getAccountStatus())) {
                auditDenial(account.getUserId(), account.getUserId(), "ACCOUNT_DENIED", correlationId, now);
                metrics.currentUser("forbidden", "account_denied");
                throw new CurrentUserForbiddenException();
            }
            if (!"ACTIVE".equals(account.getAccountStatus()) || !SUPPORTED_ROLES.contains(account.getRole())) {
                throw new IllegalStateException("Unsupported current-user identity state");
            }

            CurrentUserResponse response = response(account);
            audit(account.getUserId(), account.getUserId(), AuditAction.CURRENT_USER_READ_SUCCEEDED,
                    "SUCCESS", "NONE", correlationId, now);
            metrics.currentUser("success", "none");
            return response;
        } catch (CurrentUserUnauthorizedException | CurrentUserForbiddenException exception) {
            throw exception;
        } catch (IllegalStateException exception) {
            metrics.currentUser("failure", "unsupported_identity");
            recordFailure(verifiedSubject, correlationId, now);
            throw new AuthenticationUnavailableException();
        } catch (RuntimeException exception) {
            metrics.currentUser("failure", "dependency");
            recordFailure(verifiedSubject, correlationId, now);
            throw new AuthenticationUnavailableException();
        }
    }

    private CurrentUserResponse response(UserAccountEntity account) {
        if (!"INVESTOR".equals(account.getRole())) {
            return new CurrentUserResponse(account.getUserId(), account.getRole(), account.getAccountStatus(),
                    null, null, null);
        }
        String kyc = account.getKycStatus();
        if (!Set.of("APPROVED", "PENDING", "NOT_SUBMITTED", "REJECTED").contains(kyc)) {
            throw new IllegalStateException("Unsupported investor KYC state");
        }
        return new CurrentUserResponse(
                account.getUserId(),
                account.getRole(),
                account.getAccountStatus(),
                kyc,
                "APPROVED".equals(kyc),
                "PENDING".equals(kyc));
    }

    private void audit(
            UUID actorId,
            UUID targetId,
            AuditAction action,
            String outcome,
            String reason,
            String correlationId,
            Instant now) {
        auditEventService.record(new AuditEventCommand(
                actorId == null ? "anonymous" : "user", actorId, action.value(), "user_account", targetId,
                outcome, reason, correlation(correlationId), "current-user", "current-user",
                Map.of(), Map.of(), Map.of("channel", "gateway", "schema", "v1"), now));
    }

    private void auditDenial(UUID actorId, UUID targetId, String reason, String correlationId, Instant now) {
        auditEventService.recordFailure(new AuditEventCommand(
                actorId == null ? "anonymous" : "user", actorId,
                AuditAction.CURRENT_USER_READ_DENIED.value(), "user_account", targetId,
                "DENIED", reason, correlation(correlationId), "current-user", "current-user",
                Map.of(), Map.of(), Map.of("channel", "gateway", "schema", "v1"), now));
    }

    private void recordFailure(UUID targetId, String correlationId, Instant now) {
        try {
            auditEventService.recordFailure(new AuditEventCommand(
                    "user", targetId, AuditAction.CURRENT_USER_READ_FAILED.value(), "user_account", targetId,
                    "FAILURE", "DEPENDENCY", correlation(correlationId), "current-user", "current-user",
                    Map.of(), Map.of(), Map.of("channel", "gateway", "schema", "v1"), now));
        } catch (RuntimeException ignored) {
            // The externally visible response remains the stable unavailable contract.
        }
    }

    private UUID correlation(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return UUID.randomUUID();
        }
    }
}
