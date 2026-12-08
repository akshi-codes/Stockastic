package com.stockastic.portfolio.observability;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioAccountWalletObservabilityTest {

    @Test
    void recordsPayloadFreeOperationCounters() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        PortfolioAccountWalletMetrics metrics = new PortfolioAccountWalletMetrics(registry);

        metrics.attempt();
        metrics.created();
        metrics.retrieved();
        metrics.conflict();
        metrics.failure();
        metrics.duplicateRace();
        metrics.dependencyFailure();
        metrics.transactionFailure();

        assertThat(registry.counter("portfolio.account_wallet.attempts").count()).isEqualTo(1);
        assertThat(registry.counter("portfolio.account_wallet.created").count()).isEqualTo(1);
        assertThat(registry.counter("portfolio.account_wallet.retrieved").count()).isEqualTo(1);
        assertThat(registry.counter("portfolio.account_wallet.conflicts").count()).isEqualTo(1);
        assertThat(registry.counter("portfolio.account_wallet.failures").count()).isEqualTo(1);
        assertThat(registry.counter("portfolio.account_wallet.duplicate_races").count()).isEqualTo(1);
        assertThat(registry.counter("portfolio.account_wallet.dependency_failures").count()).isEqualTo(1);
        assertThat(registry.counter("portfolio.account_wallet.transaction_failures").count()).isEqualTo(1);
    }
}
