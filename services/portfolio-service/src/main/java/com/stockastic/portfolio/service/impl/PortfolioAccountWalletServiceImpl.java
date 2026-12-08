package com.stockastic.portfolio.service.impl;

import com.stockastic.portfolio.audit.ActorType;
import com.stockastic.portfolio.audit.AuditAction;
import com.stockastic.portfolio.audit.AuditCorrelationContext;
import com.stockastic.portfolio.audit.AuditEventRequest;
import com.stockastic.portfolio.audit.AuditEventService;
import com.stockastic.portfolio.audit.AuditOutcome;
import com.stockastic.portfolio.config.PortfolioAccountWalletProperties;
import com.stockastic.portfolio.dto.internal.PortfolioAccountWalletResult;
import com.stockastic.portfolio.dto.request.PortfolioAccountWalletRequest;
import com.stockastic.portfolio.entity.PortfolioAccountEntity;
import com.stockastic.portfolio.entity.WalletEntity;
import com.stockastic.portfolio.exception.PortfolioAccountWalletException;
import com.stockastic.portfolio.observability.PortfolioAccountWalletMetrics;
import com.stockastic.portfolio.repository.PortfolioAccountJpaRepository;
import com.stockastic.portfolio.repository.WalletJpaRepository;
import com.stockastic.portfolio.service.PortfolioAccountWalletService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionTimedOutException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ensures that each user has a valid, idempotent account-wallet pair.
 * Invalid existing wallet state is reported for reconciliation rather than
 * repaired automatically.
 */
@Slf4j
@Service
@Profile("database")
public class PortfolioAccountWalletServiceImpl implements PortfolioAccountWalletService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final PortfolioAccountJpaRepository accountRepository;
    private final WalletJpaRepository walletRepository;
    private final PortfolioAccountWalletProperties properties;
    private final AuditEventService auditEventService;
    private final PortfolioAccountWalletMetrics metrics;
    private final PortfolioAccountWalletCreateTransaction createTransaction;

    public PortfolioAccountWalletServiceImpl(
            PortfolioAccountJpaRepository accountRepository,
            WalletJpaRepository walletRepository,
            PortfolioAccountWalletProperties properties,
            AuditEventService auditEventService,
            PortfolioAccountWalletMetrics metrics,
            PortfolioAccountWalletCreateTransaction createTransaction) {
        this.accountRepository = accountRepository;
        this.walletRepository = walletRepository;
        this.properties = properties;
        this.auditEventService = auditEventService;
        this.metrics = metrics;
        this.createTransaction = createTransaction;
    }


    /**
     * Ensures that a valid account-wallet pair exists for the requested user.
     * The operation is idempotent and concurrency-safe.
     */
    @Override
    public PortfolioAccountWalletResult ensure(
            PortfolioAccountWalletRequest request,
            UUID idempotencyKey,
            UUID correlationId,
            String traceId,
            String requestId) {
        metrics.attempt();
        validate(request, idempotencyKey, correlationId);
        AuditCorrelationContext context = new AuditCorrelationContext(correlationId, traceId, requestId);
        return ensureAccountWallet(request, idempotencyKey, context);
    }

    /**
     * Performs the ensure operation using the database uniqueness constraints as
     * the cross-instance concurrency boundary.
     */
    private PortfolioAccountWalletResult ensureAccountWallet(
            PortfolioAccountWalletRequest request,
            UUID idempotencyKey,
            AuditCorrelationContext context) {
        try {
            PortfolioAccountEntity byKey = accountRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
            if (byKey != null) {
                if (!byKey.getUserId().equals(request.userId())) {
                    metrics.conflict();
                    throw failure(PortfolioAccountWalletException.Code.IDEMPOTENCY_CONFLICT,
                            "The idempotency key is already associated with another investor.", false);
                }
                return resolveExisting(byKey, context, "IDEMPOTENCY_REPLAY");
            }

            PortfolioAccountEntity existing = accountRepository.findByUserId(request.userId()).orElse(null);
            if (existing != null) {
                return resolveExisting(existing, context, "EXISTING_ACCOUNT");
            }

            Instant now = Instant.now();
            PortfolioAccountEntity account = PortfolioAccountEntity.builder()
                    .accountId(UUID.randomUUID())
                    .userId(request.userId())
                    .idempotencyKey(idempotencyKey)
                    .status(properties.accountStatus())
                    .createdAtUtc(now)
                    .updatedAtUtc(now)
                    .build();
            WalletEntity wallet = WalletEntity.builder()
                    .walletId(UUID.randomUUID())
                    .accountId(account.getAccountId())
                    .currency(properties.currency())
                    .availableBalance(ZERO)
                    .lockedBalance(ZERO)
                    .status(properties.walletStatus())
                    .createdAtUtc(now)
                    .updatedAtUtc(now)
                    .build();

            PortfolioAccountWalletResult created = createTransaction.create(
                    account,
                    wallet,
                    auditRequest(context, AuditAction.ACCOUNT_WALLET_CREATED, account.getAccountId(),
                            AuditOutcome.SUCCESS, "NONE", "CREATED"),
                    context.correlationId());
            metrics.created();
            log.info("PF-US-001 account-wallet created result=CREATED correlationId={}", context.correlationId());
            return created;
        } catch (TransactionTimedOutException | QueryTimeoutException exception) {
            metrics.transactionFailure();
            log.warn(
                    "PF-US-001 {} correlationId={}",
                    exception instanceof TransactionTimedOutException
                            ? "transaction timeout"
                            : "query timeout",
                    context.correlationId(),
                    exception);
            throw failure(PortfolioAccountWalletException.Code.TIMEOUT,
                    "The account-wallet operation timed out; reconcile before retrying.", true);
        } catch (DataIntegrityViolationException exception) {
            metrics.duplicateRace();
            PortfolioAccountEntity winner = accountRepository.findByUserId(request.userId())
                    .orElseGet(() -> accountRepository.findByIdempotencyKey(idempotencyKey).orElse(null));
            if (winner != null && winner.getUserId().equals(request.userId())) {
                log.info("PF-US-001 duplicate create resolved by authoritative read correlationId={}",
                        context.correlationId());
                return resolveExisting(winner, context, "DUPLICATE_CREATE_RACE");
            }
            metrics.conflict();
            log.warn("PF-US-001 uniqueness conflict correlationId={}", context.correlationId());
            throw failure(PortfolioAccountWalletException.Code.PORTFOLIO_INTEGRITY_CONFLICT,
                    "The account-wallet operation could not be completed safely.", false);
        } catch (DataAccessException exception) {
            metrics.dependencyFailure();
            metrics.failure();
            log.warn("PF-US-001 persistence dependency unavailable correlationId={}", context.correlationId());
            throw failure(PortfolioAccountWalletException.Code.DEPENDENCY_UNAVAILABLE,
                    "The Portfolio persistence boundary is unavailable.", true);
        }
    }

    /**
     * Returns the existing account-wallet pair after validating wallet integrity.
     * Invalid state requires reconciliation and is never repaired automatically.
     */
    private PortfolioAccountWalletResult resolveExisting(
            PortfolioAccountEntity account,
            AuditCorrelationContext context,
            String reasonCode) {
        WalletEntity wallet = walletRepository.findByAccountId(account.getAccountId()).orElse(null);
        if (wallet == null || !properties.currency().equals(wallet.getCurrency())
                || wallet.getAvailableBalance() == null || wallet.getAvailableBalance().signum() < 0
                || wallet.getLockedBalance() == null || wallet.getLockedBalance().signum() < 0
                || !properties.walletStatus().equals(wallet.getStatus())) {
            PortfolioAccountWalletReconciliationSignal signal =
                    new PortfolioAccountWalletReconciliationSignal(
                            account.getUserId(), account.getAccountId(), context.correlationId(),
                            "INTEGRITY_CONFLICT");
            audit(context, AuditAction.ACCOUNT_WALLET_RECONCILIATION_REQUIRED, signal.accountId(),
                    AuditOutcome.FAILURE, signal.reasonCode(), "RECONCILIATION_REQUIRED");
            metrics.conflict();
            log.error("PF-US-001 integrity reconciliation required correlationId={} reasonCode={}",
                    signal.correlationId(), signal.reasonCode());
            throw failure(PortfolioAccountWalletException.Code.PORTFOLIO_INTEGRITY_CONFLICT,
                    "The Portfolio account-wallet state requires reconciliation.", false);
        }
        audit(context, AuditAction.ACCOUNT_WALLET_RETRIEVED, account.getAccountId(),
                AuditOutcome.NOOP, reasonCode, "RETRIEVED");
        metrics.retrieved();
        log.info("PF-US-001 account-wallet retrieved result=RETRIEVED correlationId={}", context.correlationId());
        return new PortfolioAccountWalletResult(account, wallet,
                PortfolioAccountWalletResult.ResultType.RETRIEVED, context.correlationId());
    }


    /**
     * Validates required identifiers and investor eligibility.
     */
    private void validate(PortfolioAccountWalletRequest request, UUID idempotencyKey, UUID correlationId) {
        if (request == null || request.userId() == null || idempotencyKey == null || correlationId == null) {
            throw failure(PortfolioAccountWalletException.Code.VALIDATION_ERROR,
                    "The account-wallet request is invalid.", false);
        }
        if (!properties.allowedRole().equals(request.role())
                || !properties.accountStatus().equals(request.accountStatus())) {
            throw failure(PortfolioAccountWalletException.Code.FORBIDDEN,
                    "The investor identity is not eligible for this operation.", false);
        }
    }


    /**
     * Records a standardized audit event for the account-wallet operation.
     */
    private void audit(AuditCorrelationContext context, String action, UUID accountId,
                       AuditOutcome outcome, String reasonCode, String result) {
        auditEventService.record(auditRequest(context, action, accountId, outcome, reasonCode, result));
    }

    private AuditEventRequest auditRequest(AuditCorrelationContext context, String action, UUID accountId,
                                           AuditOutcome outcome, String reasonCode, String result) {
        return new AuditEventRequest(
                ActorType.SERVICE,
                null,
                action,
                "PortfolioAccount",
                accountId,
                outcome,
                reasonCode,
                context.correlationId(),
                context.traceId(),
                context.requestId(),
                null,
                Map.of("state", result),
                Map.of("operation", "account-wallet", "transport", "internal-rest"),
                Instant.now());
    }

    /**
     * Creates a domain exception with its retry classification.
     */
    private PortfolioAccountWalletException failure(
            PortfolioAccountWalletException.Code code,
            String message,
            boolean retryable) {
        return new PortfolioAccountWalletException(code, message, retryable, List.of());
    }

    /**
     * Internal signal describing account-wallet state that requires reconciliation.
     */
    private record PortfolioAccountWalletReconciliationSignal(
            UUID userId,
            UUID accountId,
            UUID correlationId,
            String reasonCode) {
    }
}
