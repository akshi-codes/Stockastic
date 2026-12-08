package com.stockastic.tradingservice.eligibility;

import java.util.Objects;

/** Transient aggregate passed between the eligibility guard and preview policy. */
public record EligibilityEvaluation(
        EligibilityDecision decision,
        AuthenticatedSubject subject,
        IdentityEligibilityDecision identity,
        StockEligibilityDecision stock,
        String reasonCode) {

    public EligibilityEvaluation {
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(subject, "subject");
    }
}
