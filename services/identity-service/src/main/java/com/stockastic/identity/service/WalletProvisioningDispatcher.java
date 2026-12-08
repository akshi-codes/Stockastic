package com.stockastic.identity.service;

import java.util.UUID;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@Profile("database")
@RequiredArgsConstructor
public class WalletProvisioningDispatcher {
    private final WalletProvisioningStore store;
    private final PortfolioWalletClient client;
    private final MeterRegistry metrics;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterRegistration(Registered event) {
        dispatch(event.userId());
    }

    public void dispatch(UUID userId) {
        try {
            store.claim(userId).ifPresent(intent -> {
                var outcome = store.isEligible(userId)
                        ? client.provision(intent) : PortfolioWalletClient.Outcome.INELIGIBLE;
                store.finish(userId, outcome.succeeded(), outcome.name());
                metrics.counter("identity.wallet.provisioning", "outcome", outcome.name()).increment();
                if (outcome.succeeded()) {
                    log.info("Wallet provisioning completed outcome={} correlationId={}", outcome, intent.correlationId());
                } else {
                    log.warn("Wallet provisioning requires reconciliation reason={} correlationId={}", outcome, intent.correlationId());
                }
            });
        } catch (RuntimeException exception) {
            // Account is already committed. Pending/in-flight state survives for recovery.
            log.error("Wallet provisioning dispatch could not complete; inspect durable delivery state");
            metrics.counter("identity.wallet.provisioning", "outcome", "STORE_FAILURE").increment();
        }
    }

    @Scheduled(fixedDelayString = "${identity.portfolio.sweep-delay-ms:5000}",
            initialDelayString = "${identity.portfolio.sweep-delay-ms:5000}")
    public void recoverPending() {
        try {
            int interrupted = store.reconcileInterrupted();
            if (interrupted > 0) {
                metrics.counter("identity.wallet.provisioning", "outcome", "INTERRUPTED").increment(interrupted);
                log.warn("Wallet provisioning interrupted count={}; reconciliation required", interrupted);
            }
            store.pending().forEach(this::dispatch);
        } catch (RuntimeException exception) {
            log.error("Wallet provisioning recovery unavailable; pending intents retained");
        }
    }

    public record Registered(UUID userId) { }
}
