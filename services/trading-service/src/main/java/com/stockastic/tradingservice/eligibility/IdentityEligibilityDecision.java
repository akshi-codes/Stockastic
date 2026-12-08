package com.stockastic.tradingservice.eligibility;

import java.time.Instant;
import java.util.UUID;

/** Transient Identity-owned eligibility data; never a persisted Trading authority record. */
public record IdentityEligibilityDecision(
        UUID userId,
        String role,
        String accountStatus,
        String kycStatus,
        boolean tradingEligible,
        boolean reviewRequired,
        String reasonCode,
        Instant evaluatedAtUtc) {

    public boolean isEligibleFor(UUID authenticatedUserId) {
        return authenticatedUserId != null
                && authenticatedUserId.equals(userId)
                && "INVESTOR".equals(role)
                && "ACTIVE".equals(accountStatus)
                && "APPROVED".equals(kycStatus)
                && tradingEligible;
    }
}
