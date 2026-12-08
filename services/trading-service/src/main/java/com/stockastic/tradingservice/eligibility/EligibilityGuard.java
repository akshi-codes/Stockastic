package com.stockastic.tradingservice.eligibility;

import com.stockastic.tradingservice.dto.request.OrderPreviewRequest;

/** Performs authoritative user and stock checks before any order-entry workflow. */
@FunctionalInterface
public interface EligibilityGuard {
    EligibilityEvaluation evaluate(OrderPreviewRequest request);
}
