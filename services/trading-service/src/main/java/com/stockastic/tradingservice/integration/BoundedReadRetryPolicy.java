package com.stockastic.tradingservice.integration;

import java.util.Objects;

/** Executes idempotent dependency reads with a configured maximum of one retry. */
public final class BoundedReadRetryPolicy {
    @FunctionalInterface
    public interface Read<T> {
        T execute();
    }

    private final int maxRetries;
    private final DependencyFailureClassifier classifier;

    public BoundedReadRetryPolicy(int maxRetries, DependencyFailureClassifier classifier) {
        this.maxRetries = Math.max(0, Math.min(1, maxRetries));
        this.classifier = Objects.requireNonNull(classifier, "classifier");
    }

    public <T> T execute(Read<T> read) {
        Objects.requireNonNull(read, "read");
        int retries = 0;
        while (true) {
            try {
                return read.execute();
            } catch (DependencyUnavailableException failure) {
                if (retries < maxRetries && classifier.isRetryable(failure)) {
                    retries++;
                    continue;
                }
                throw retries == 0 ? failure : failure.withRetryCount(retries);
            }
        }
    }
}
