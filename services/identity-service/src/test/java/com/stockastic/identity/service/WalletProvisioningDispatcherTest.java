package com.stockastic.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.transaction.event.TransactionalEventListenerFactory;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.TransactionDefinition;

class WalletProvisioningDispatcherTest {
    private final WalletProvisioningStore store = mock(WalletProvisioningStore.class);
    private final PortfolioWalletClient client = mock(PortfolioWalletClient.class);
    private final SimpleMeterRegistry metrics = new SimpleMeterRegistry();
    private final WalletProvisioningDispatcher dispatcher = new WalletProvisioningDispatcher(store, client, metrics);
    private final UUID userId = UUID.randomUUID();
    private final WalletProvisioningStore.Intent intent = new WalletProvisioningStore.Intent(userId, userId, UUID.randomUUID());

    @BeforeEach
    void eligibleInvestor() {
        when(store.isEligible(userId)).thenReturn(true);
    }

    @Test
    void pendingDeliveryForAnInactiveOrMissingUserDoesNotCallPortfolio() {
        when(store.claim(userId)).thenReturn(Optional.of(intent));
        when(store.isEligible(userId)).thenReturn(false);
        dispatcher.dispatch(userId);
        verifyNoInteractions(client);
        verify(store).finish(userId, false, "INELIGIBLE");
    }

    @Test
    void successfulClaimIsFinishedAndRepeatedDispatchDoesNothing() {
        when(store.claim(userId)).thenReturn(Optional.of(intent), Optional.empty());
        when(client.provision(intent)).thenReturn(PortfolioWalletClient.Outcome.CREATED);
        dispatcher.dispatch(userId);
        dispatcher.dispatch(userId);
        verify(client, times(1)).provision(intent);
        verify(store).finish(userId, true, "CREATED");
    }

    @Test
    void failedCallIsRecordedWithoutThrowingOrRetrying() {
        when(store.claim(userId)).thenReturn(Optional.of(intent));
        when(client.provision(intent)).thenReturn(PortfolioWalletClient.Outcome.AMBIGUOUS_TRANSPORT);
        assertThatCode(() -> dispatcher.dispatch(userId)).doesNotThrowAnyException();
        verify(store).finish(userId, false, "AMBIGUOUS_TRANSPORT");
        verify(client, times(1)).provision(intent);
    }

    @Test
    void databaseFailureCannotFailCommittedRegistration() {
        when(store.claim(userId)).thenThrow(new IllegalStateException("private data"));
        assertThatCode(() -> dispatcher.dispatch(userId)).doesNotThrowAnyException();
        verifyNoInteractions(client);
        assertThat(metrics.get("identity.wallet.provisioning").tag("outcome", "STORE_FAILURE").counter().count()).isEqualTo(1);
    }

    @Test
    void recoveryOnlyDispatchesPendingAndRecordsInterruptedRows() {
        when(store.reconcileInterrupted()).thenReturn(1);
        when(store.pending()).thenReturn(List.of(userId));
        when(store.claim(userId)).thenReturn(Optional.of(intent));
        when(client.provision(intent)).thenReturn(PortfolioWalletClient.Outcome.RETRIEVED);
        dispatcher.recoverPending();
        verify(store).finish(userId, true, "RETRIEVED");
        assertThat(metrics.get("identity.wallet.provisioning").tag("outcome", "INTERRUPTED").counter().count()).isEqualTo(1);
    }

    @Test
    void listenerRunsOnlyAfterCommitAndNeverOnRollback() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles("database");
            context.registerBean(TransactionalEventListenerFactory.class);
            context.registerBean(WalletProvisioningDispatcher.class, () -> dispatcher);
            context.refresh();
            var tx = new TransactionTemplate(new TestTransactionManager());
            when(store.claim(userId)).thenReturn(Optional.of(intent));
            when(client.provision(intent)).thenReturn(PortfolioWalletClient.Outcome.CREATED);
            tx.executeWithoutResult(status -> {
                context.publishEvent(new WalletProvisioningDispatcher.Registered(userId));
                verifyNoInteractions(store, client);
                status.setRollbackOnly();
            });
            verifyNoInteractions(store, client);
            tx.executeWithoutResult(status -> {
                context.publishEvent(new WalletProvisioningDispatcher.Registered(userId));
                verifyNoInteractions(store, client);
            });
            verify(client).provision(intent);
            context.publishEvent(new WalletProvisioningDispatcher.Registered(UUID.randomUUID()));
            verify(store, times(1)).claim(any());
        }
    }

    static class TestTransactionManager extends AbstractPlatformTransactionManager {
        protected Object doGetTransaction() { return new Object(); }
        protected void doBegin(Object transaction, TransactionDefinition definition) { }
        protected void doCommit(DefaultTransactionStatus status) { }
        protected void doRollback(DefaultTransactionStatus status) { }
    }
}
