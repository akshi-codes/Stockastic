package com.stockastic.tradingservice.service;

import com.stockastic.tradingservice.dto.request.PlaceOrderRequest;
import com.stockastic.tradingservice.dto.response.OrderResponse;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Service interface for trade order operations.
 * Defines the contract for placing trade orders.
 */
public interface TradeOrderService {

    /**
     * Places a new trade order.
     * Access is allowed for users with USER or INVESTOR roles/scopes.
     * @param request details of the order to be placed
     * @return response containing the placed order details
     */
    @PreAuthorize("hasAnyAuthority('ROLE_USER', 'ROLE_INVESTOR', 'SCOPE_USER', 'SCOPE_INVESTOR')")
    OrderResponse placeOrder(PlaceOrderRequest request);

}
