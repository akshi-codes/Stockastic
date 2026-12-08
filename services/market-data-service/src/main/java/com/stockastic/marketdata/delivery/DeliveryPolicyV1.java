package com.stockastic.marketdata.delivery;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** The bounded delivery policy approved by PLAT-009. */
public final class DeliveryPolicyV1 {
    public static final int MAX_ATTEMPTS = 5;
    public static final int MAX_INSPECTION_PAGE_SIZE = 100;
    public static final int MAX_REPLAY_ATTEMPTS = 3;
    public static final List<Duration> BACKOFF = List.of(
            Duration.ofSeconds(1),
            Duration.ofSeconds(5),
            Duration.ofSeconds(30),
            Duration.ofMinutes(2),
            Duration.ofMinutes(5));

    private DeliveryPolicyV1() {
    }

    public static boolean canAttempt(int completedAttempts, Instant now, Instant deadlineAt) {
        return completedAttempts < MAX_ATTEMPTS && deadlineAt != null && now.isBefore(deadlineAt);
    }

    public static Duration backoffAfterAttempt(int completedAttempts) {
        if (completedAttempts < 1 || completedAttempts > MAX_ATTEMPTS) {
            throw new IllegalArgumentException("attempt must be between 1 and 5");
        }
        return BACKOFF.get(completedAttempts - 1);
    }

    public static int boundedPageSize(int requestedPageSize) {
        if (requestedPageSize < 1) {
            throw new IllegalArgumentException("page size must be positive");
        }
        return Math.min(requestedPageSize, MAX_INSPECTION_PAGE_SIZE);
    }

    public static boolean canReplay(int previousReplayAttempts) {
        return previousReplayAttempts >= 0 && previousReplayAttempts < MAX_REPLAY_ATTEMPTS;
    }
}
