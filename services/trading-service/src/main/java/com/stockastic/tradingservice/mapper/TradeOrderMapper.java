package com.stockastic.tradingservice.mapper;

import com.stockastic.tradingservice.dto.request.PlaceOrderRequest;
import com.stockastic.tradingservice.dto.response.OrderResponse;
import com.stockastic.tradingservice.entity.TradeOrder;
import org.springframework.stereotype.Component;

/**
 * Mapper class responsible for converting trade order data between
 * request DTOs, response DTOs, and the TradeOrder entity.
 * It converts PlaceOrderRequest into TradeOrder when creating a new order,
 * and converts TradeOrder into OrderResponse when returning order details
 * to the client.
 */
@Component
public class TradeOrderMapper {

    public TradeOrder toEntity(PlaceOrderRequest request) {
        return TradeOrder.builder()
            .userId(request.userId())
            .stockId(request.stockId())
            .orderSide(request.orderSide())
            .orderType(request.orderType())
            .quantity(request.quantity())
            .limitPrice(request.limitPrice())
            .indicativePrice(request.indicativePrice())
            .estimatedAmount(request.estimatedAmount())
            .charges(request.charges())
            .orderStatus("RECEIVED")
            .marketSessionStatus(request.marketSessionStatus())
            .reservationId(request.reservationId())
            .idempotencyKey(request.idempotencyKey())
            .rejectionReason(null)
            .executedAt(null)
            .build();
    }

    public OrderResponse toResponse(TradeOrder order) {
        return new OrderResponse(
            order.getOrderId(),
            order.getUserId(),
            order.getStockId(),
            order.getOrderSide(),
            order.getOrderType(),
            order.getQuantity(),
            order.getLimitPrice(),
            order.getIndicativePrice(),
            order.getEstimatedAmount(),
            order.getCharges(),
            order.getOrderStatus(),
            order.getMarketSessionStatus(),
            order.getReservationId(),
            order.getIdempotencyKey(),
            order.getRejectionReason(),
            order.getPlacedAt(),
            order.getExecutedAt(),
            order.getUpdatedAt()
        );
    }
}
