package com.stockastic.portfolio.observability;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Metrics for tracking operations related to portfolio account wallets.
 * Provides methods to increment various counters corresponding to different operations and outcomes.
 */
@Component
public class PortfolioAccountWalletMetrics {

    private final Counter attempts;
    private final Counter created;
    private final Counter retrieved;
    private final Counter conflicts;
    private final Counter failures;
    private final Counter duplicateRaces;
    private final Counter dependencyFailures;
    private final Counter transactionFailures;


    /**
     * Constructs a new instance of PortfolioAccountWalletMetrics and registers the counters with the provided MeterRegistry.
     * @param registry the MeterRegistry used to register the counters
     */
    public PortfolioAccountWalletMetrics(MeterRegistry registry) {
        attempts = registry.counter("portfolio.account_wallet.attempts");
        created = registry.counter("portfolio.account_wallet.created");
        retrieved = registry.counter("portfolio.account_wallet.retrieved");
        conflicts = registry.counter("portfolio.account_wallet.conflicts");
        failures = registry.counter("portfolio.account_wallet.failures");
        duplicateRaces = registry.counter("portfolio.account_wallet.duplicate_races");
        dependencyFailures = registry.counter("portfolio.account_wallet.dependency_failures");
        transactionFailures = registry.counter("portfolio.account_wallet.transaction_failures");
    }

    public void attempt() { attempts.increment(); }

    public void created() { created.increment(); }

    public void retrieved() { retrieved.increment(); }

    public void conflict() { conflicts.increment(); }

    public void failure() { failures.increment(); }

    public void duplicateRace() { duplicateRaces.increment(); }

    public void dependencyFailure() { dependencyFailures.increment(); }

    public void transactionFailure() { transactionFailures.increment(); }
}
