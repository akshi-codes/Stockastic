package com.stockastic.tradingservice.integration.identity;

import com.stockastic.tradingservice.eligibility.AuthenticatedSubject;
import com.stockastic.tradingservice.eligibility.IdentityEligibilityDecision;
import com.stockastic.tradingservice.integration.DependencyRequestMetadata;

@FunctionalInterface
public interface IdentityEligibilityClient {
    IdentityEligibilityDecision getEligibility(AuthenticatedSubject subject, DependencyRequestMetadata metadata);
}
