package com.stockastic.tradingservice.service;

import com.stockastic.tradingservice.dto.request.OrderPreviewRequest;
import com.stockastic.tradingservice.dto.response.OrderPreviewResponse;
import com.stockastic.tradingservice.eligibility.EligibilityEvaluation;

/**
 * Read-only policy interface for OR-001 order previews.
 *
 * Implementations must only evaluate and generate a preview response.
 * They must not persist data, reserve funds or holdings, submit orders,
 * or publish any events.
 */
/** Read-only OR-001 policy seam. It must not persist, reserve, submit, or emit events. */
@FunctionalInterface
public interface OrderPreviewPolicy {
    /**
     * Generates a read-only preview for the requested order.
     *
     * @param request order preview details provided by the client
     * @param evaluation eligibility evaluation result for the request
     * @return preview response containing the calculated order details
     */
    OrderPreviewResponse preview(OrderPreviewRequest request, EligibilityEvaluation evaluation);
}
