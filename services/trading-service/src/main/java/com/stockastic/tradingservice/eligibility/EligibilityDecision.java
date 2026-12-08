package com.stockastic.tradingservice.eligibility;

/** Closed set of transient eligibility outcomes used by preview and later submit orchestration. */
public enum EligibilityDecision {
    ELIGIBLE,
    ACCOUNT_INELIGIBLE,
    STOCK_NOT_TRADABLE,
    STOCK_NOT_FOUND,
    DEPENDENCY_UNAVAILABLE
}
