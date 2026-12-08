package com.stockastic.tradingservice.service;

import com.stockastic.tradingservice.dto.request.OrderPreviewRequest;
import com.stockastic.tradingservice.dto.response.OrderPreviewResponse;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Service interface for generating read-only order previews.
 *
 * It defines the contract for validating an order request and returning
 * the estimated order details without submitting or persisting the order.
 */
public interface OrderPreviewService {

    /**
     * Generates a preview for the requested order.
     *
     * Access is restricted to users with USER or INVESTOR authorities.
     *
     * @param request details required to generate the order preview
     * @return response containing the estimated order details
     */
    @PreAuthorize("hasAnyAuthority('ROLE_USER', 'ROLE_INVESTOR', 'SCOPE_USER', 'SCOPE_INVESTOR')")
    OrderPreviewResponse preview(OrderPreviewRequest request);
}
