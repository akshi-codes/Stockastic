package com.stockastic.portfolio.service;

import com.stockastic.portfolio.audit.AuditEventService;
import com.stockastic.portfolio.config.PortfolioAccountWalletProperties;
import com.stockastic.portfolio.dto.internal.PortfolioAccountWalletResult;
import com.stockastic.portfolio.entity.PortfolioAccountEntity;
import com.stockastic.portfolio.entity.WalletEntity;
import com.stockastic.portfolio.exception.PortfolioAccountWalletException;
import com.stockastic.portfolio.observability.PortfolioAccountWalletMetrics;
import com.stockastic.portfolio.repository.PortfolioAccountJpaRepository;
import com.stockastic.portfolio.repository.WalletJpaRepository;
import com.stockastic.portfolio.service.impl.PortfolioAccountWalletServiceImpl;
import com.stockastic.portfolio.service.impl.PortfolioAccountWalletCreateTransaction;
import com.stockastic.portfolio.support.PortfolioAccountWalletFixture;
import com.stockastic.portfolio.support.PortfolioAccountWalletRequestBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PortfolioAccountWalletServiceTest {

    @Mock private PortfolioAccountJpaRepository accounts;
    @Mock private WalletJpaRepository wallets;
    @Mock private AuditEventService audit;
    @Mock private PortfolioAccountWalletMetrics metrics;

    @Test
    void createsOneConfiguredInrWalletWithZeroBalances() {
        when(accounts.findByIdempotencyKey(any()))
                .thenReturn(Optional.empty());
        when(accounts.findByUserId(PortfolioAccountWalletFixture.USER_ID)).thenReturn(Optional.empty());
        when(accounts.saveAndFlush(any(PortfolioAccountEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(wallets.saveAndFlush(any(WalletEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PortfolioAccountWalletResult result = service().ensure(
                PortfolioAccountWalletFixture.validRequest(),
                PortfolioAccountWalletFixture.IDEMPOTENCY_KEY,
                PortfolioAccountWalletFixture.CORRELATION_ID,
                "trace-1", "request-1");

        assertThat(result.result()).isEqualTo(PortfolioAccountWalletResult.ResultType.CREATED);
        assertThat(result.wallet().getCurrency()).isEqualTo("INR");
        assertThat(result.wallet().getAvailableBalance()).isZero();
        assertThat(result.wallet().getLockedBalance()).isZero();
        verify(audit).record(any());
    }

    @Test
    void retrievesExistingValidPairWithoutCreatingAnother() {
        PortfolioAccountEntity account = PortfolioAccountWalletFixture.account(
                PortfolioAccountWalletFixture.USER_ID, PortfolioAccountWalletFixture.IDEMPOTENCY_KEY);
        when(accounts.findByIdempotencyKey(any()))
                .thenReturn(Optional.empty());
        when(accounts.findByUserId(PortfolioAccountWalletFixture.USER_ID)).thenReturn(Optional.of(account));
        when(wallets.findByAccountId(account.getAccountId()))
                .thenReturn(Optional.of(PortfolioAccountWalletFixture.wallet(account.getAccountId())));

        PortfolioAccountWalletResult result = service().ensure(
                new PortfolioAccountWalletRequestBuilder().build(),
                java.util.UUID.randomUUID(),
                PortfolioAccountWalletFixture.CORRELATION_ID,
                "trace-1", "request-1");

        assertThat(result.result()).isEqualTo(PortfolioAccountWalletResult.ResultType.RETRIEVED);
        verify(audit).record(any());
    }

    @Test
    void rejectsAccountWithoutWalletWithoutAutomaticRepair() {
        PortfolioAccountEntity account = PortfolioAccountWalletFixture.account(
                PortfolioAccountWalletFixture.USER_ID, PortfolioAccountWalletFixture.IDEMPOTENCY_KEY);
        when(accounts.findByIdempotencyKey(PortfolioAccountWalletFixture.IDEMPOTENCY_KEY))
                .thenReturn(Optional.of(account));
        when(wallets.findByAccountId(account.getAccountId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().ensure(
                PortfolioAccountWalletFixture.validRequest(),
                PortfolioAccountWalletFixture.IDEMPOTENCY_KEY,
                PortfolioAccountWalletFixture.CORRELATION_ID,
                "trace-1", "request-1"))
                .isInstanceOf(PortfolioAccountWalletException.class)
                .extracting("code")
                .isEqualTo(PortfolioAccountWalletException.Code.PORTFOLIO_INTEGRITY_CONFLICT);
    }

    @Test
    void rejectsIdempotencyKeyReusedForAnotherUser() {
        PortfolioAccountEntity account = PortfolioAccountWalletFixture.account(
                java.util.UUID.randomUUID(), PortfolioAccountWalletFixture.IDEMPOTENCY_KEY);
        when(accounts.findByIdempotencyKey(PortfolioAccountWalletFixture.IDEMPOTENCY_KEY))
                .thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service().ensure(
                PortfolioAccountWalletFixture.validRequest(),
                PortfolioAccountWalletFixture.IDEMPOTENCY_KEY,
                PortfolioAccountWalletFixture.CORRELATION_ID,
                "trace-1", "request-1"))
                .isInstanceOf(PortfolioAccountWalletException.class)
                .extracting("code")
                .isEqualTo(PortfolioAccountWalletException.Code.IDEMPOTENCY_CONFLICT);
    }

    @Test
    void resolvesConcurrentCreateAfterDatabaseUniquenessRace() {
        PortfolioAccountEntity winner = PortfolioAccountWalletFixture.account(
                PortfolioAccountWalletFixture.USER_ID, UUID.randomUUID());
        when(accounts.findByIdempotencyKey(PortfolioAccountWalletFixture.IDEMPOTENCY_KEY))
                .thenReturn(Optional.empty());
        when(accounts.findByUserId(PortfolioAccountWalletFixture.USER_ID))
                .thenReturn(Optional.empty(), Optional.of(winner));
        when(accounts.saveAndFlush(any(PortfolioAccountEntity.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate user_id"));
        when(wallets.findByAccountId(winner.getAccountId()))
                .thenReturn(Optional.of(PortfolioAccountWalletFixture.wallet(winner.getAccountId())));

        PortfolioAccountWalletResult result = service().ensure(
                PortfolioAccountWalletFixture.validRequest(),
                PortfolioAccountWalletFixture.IDEMPOTENCY_KEY,
                PortfolioAccountWalletFixture.CORRELATION_ID,
                "trace-1", "request-1");

        assertThat(result.result()).isEqualTo(PortfolioAccountWalletResult.ResultType.RETRIEVED);
        assertThat(result.account().getAccountId()).isEqualTo(winner.getAccountId());
        verify(audit).record(any());
    }

    @Test
    void concurrentRequestsForOneUserCommitOnePair() throws Exception {
        Map<UUID, PortfolioAccountEntity> accountsByUser = new ConcurrentHashMap<>();
        Map<UUID, WalletEntity> walletsByAccount = new ConcurrentHashMap<>();
        when(accounts.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(accounts.findByUserId(any(UUID.class)))
                .thenAnswer(invocation -> Optional.ofNullable(accountsByUser.get(invocation.getArgument(0))));
        when(accounts.saveAndFlush(any(PortfolioAccountEntity.class))).thenAnswer(invocation -> {
            PortfolioAccountEntity account = invocation.getArgument(0);
            if (accountsByUser.putIfAbsent(account.getUserId(), account) != null) {
                throw new DataIntegrityViolationException("duplicate user_id");
            }
            return account;
        });
        when(wallets.findByAccountId(any(UUID.class)))
                .thenAnswer(invocation -> {
                    UUID accountId = invocation.getArgument(0);
                    return Optional.ofNullable(walletsByAccount.get(accountId))
                            .or(() -> Optional.of(PortfolioAccountWalletFixture.wallet(accountId)));
                });
        when(wallets.saveAndFlush(any(WalletEntity.class))).thenAnswer(invocation -> {
            WalletEntity wallet = invocation.getArgument(0);
            walletsByAccount.put(wallet.getAccountId(), wallet);
            return wallet;
        });

        PortfolioAccountWalletServiceImpl service = service();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            var first = executor.submit(() -> concurrentEnsure(
                    service, ready, start, UUID.randomUUID()));
            var second = executor.submit(() -> concurrentEnsure(
                    service, ready, start, UUID.randomUUID()));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            PortfolioAccountWalletResult firstResult = first.get(5, TimeUnit.SECONDS);
            PortfolioAccountWalletResult secondResult = second.get(5, TimeUnit.SECONDS);

            assertThat(Set.of(firstResult.result(), secondResult.result()))
                    .containsExactlyInAnyOrder(PortfolioAccountWalletResult.ResultType.CREATED,
                            PortfolioAccountWalletResult.ResultType.RETRIEVED);
            assertThat(firstResult.account().getAccountId())
                    .isEqualTo(secondResult.account().getAccountId());
            assertThat(firstResult.wallet().getWalletId())
                    .isEqualTo(secondResult.wallet().getWalletId());
            assertThat(accountsByUser).hasSize(1);
            assertThat(walletsByAccount).hasSize(1);
        } finally {
            executor.shutdownNow();
        }
    }

    private PortfolioAccountWalletResult concurrentEnsure(
            PortfolioAccountWalletServiceImpl service,
            CountDownLatch ready,
            CountDownLatch start,
            UUID idempotencyKey) throws InterruptedException {
        ready.countDown();
        assertThat(start.await(5, TimeUnit.SECONDS)).isTrue();
        return service.ensure(
                PortfolioAccountWalletFixture.validRequest(),
                idempotencyKey,
                PortfolioAccountWalletFixture.CORRELATION_ID,
                "trace-1", "request-1");
    }

    private PortfolioAccountWalletServiceImpl service() {
        return new PortfolioAccountWalletServiceImpl(accounts, wallets,
                new PortfolioAccountWalletProperties("INR", "ACTIVE", "HEALTHY", "INVESTOR"),
                audit, metrics, new PortfolioAccountWalletCreateTransaction(accounts, wallets, audit));
    }
}
