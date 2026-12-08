package com.stockastic.tradingservice.service.impl;

import com.stockastic.tradingservice.dto.request.PlaceOrderRequest;
import com.stockastic.tradingservice.dto.response.OrderResponse;
import com.stockastic.tradingservice.audit.AuditActorResolver;
import com.stockastic.tradingservice.audit.AuditContext;
import com.stockastic.tradingservice.audit.AuditEventRequest;
import com.stockastic.tradingservice.audit.AuditEventService;
import com.stockastic.tradingservice.audit.AuditOutcome;
import com.stockastic.tradingservice.audit.TradingAuditAction;
import com.stockastic.tradingservice.constants.OrderConstants;
import com.stockastic.tradingservice.entity.TradeOrder;
import com.stockastic.tradingservice.exception.InvalidTradeOrderException;
import com.stockastic.tradingservice.mapper.TradeOrderMapper;
import com.stockastic.tradingservice.repository.TradeOrderRepository;
import com.stockastic.tradingservice.service.TradeOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;

/**
 * Service implementation responsible for handling trade order placement.
 *
 * It validates incoming order requests, prevents duplicate submissions using
 * idempotency keys, converts requests into entities, saves orders to the
 * database, returns response data, and records success or failure audit events.
 */
@Service
@RequiredArgsConstructor
public class TradeOrderServiceImpl implements TradeOrderService {

    private final TradeOrderMapper tradeOrderMapper;
    private final TradeOrderRepository tradeOrderRepository;
    private final AuditEventService auditEventService;
    private final AuditActorResolver auditActorResolver;

    /**
     * Places a new trade order.
     *
     * The method normalizes and validates the order request, checks for duplicate
     * idempotency keys, saves the valid order, records a successful audit event,
     * and returns the saved order as a response DTO.
     *
     * If validation fails, a failure audit event is recorded and the exception
     * is propagated to the caller.
     */
    @Override
    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        String side = normalizeSide(request.orderSide());

        try {
            validateRequest(request, side);

            if (tradeOrderRepository.existsByIdempotencyKey(
                request.idempotencyKey())) {

                throw new InvalidTradeOrderException(
                    OrderConstants.DUPLICATE_IDEMPOTENCY_KEY_MESSAGE
                );
            }

            TradeOrder order = tradeOrderMapper.toEntity(request);

            order.setOrderSide(side);
            order.setOrderStatus(OrderConstants.STATUS_RECEIVED);

            TradeOrder savedOrder = tradeOrderRepository.saveAndFlush(order);

            recordSuccessAudit(savedOrder);

            return tradeOrderMapper.toResponse(savedOrder);
        } catch (InvalidTradeOrderException exception) {
            recordFailureAudit(exception);
            throw exception;
        }
    }

    /**
     * Normalizes the order side by removing unnecessary spaces and converting
     * the value to uppercase.
     *
     * An exception is thrown when the order side is missing or blank.
     */
    private String normalizeSide(String side) {
        if (side == null || side.isBlank()) {
            throw new InvalidTradeOrderException(
                OrderConstants.ORDER_SIDE_REQUIRED_MESSAGE
            );
        }

        return side.trim().toUpperCase(Locale.ROOT);
    }

    /**
     * Validates the business rules for a trade order request.
     *
     * It verifies that the order side is BUY or SELL, the quantity is greater
     * than zero, the order type is provided, the idempotency key is provided,
     * and LIMIT orders contain a limit price.
     */
    private void validateRequest(
        PlaceOrderRequest request,
        String side
    ) {
        validateSide(side);
        validateQuantity(request);
        validateOrderType(request);
        validateIdempotencyKey(request);
        validateLimitPrice(request);
    }

    private void validateSide(String side) {
        if (!OrderConstants.SIDE_BUY.equals(side) && !OrderConstants.SIDE_SELL.equals(side)) {
            throw new InvalidTradeOrderException(OrderConstants.INVALID_ORDER_SIDE_MESSAGE);
        }
    }

    private void validateQuantity(PlaceOrderRequest request) {
        if (request.quantity() == null || request.quantity().signum() <= 0) {
            throw new InvalidTradeOrderException(OrderConstants.INVALID_QUANTITY_MESSAGE);
        }
    }

    private void validateOrderType(PlaceOrderRequest request) {
        if (request.orderType() == null || request.orderType().isBlank()) {
            throw new InvalidTradeOrderException(OrderConstants.ORDER_TYPE_REQUIRED_MESSAGE);
        }
    }

    private void validateIdempotencyKey(PlaceOrderRequest request) {
        if (request.idempotencyKey() == null || request.idempotencyKey().isBlank()) {
            throw new InvalidTradeOrderException(OrderConstants.IDEMPOTENCY_KEY_REQUIRED_MESSAGE);
        }
    }

    private void validateLimitPrice(PlaceOrderRequest request) {
        if (OrderConstants.TYPE_LIMIT.equalsIgnoreCase(request.orderType())
                && request.limitPrice() == null) {
            throw new InvalidTradeOrderException(OrderConstants.LIMIT_PRICE_REQUIRED_MESSAGE);
        }
    }

    /**
     * Records an audit event when an order is successfully accepted.
     *
     * The audit event contains the acting user, order identifier, success result,
     * current order status, request context, and operation metadata.
     */
    private void recordSuccessAudit(TradeOrder order) {
        var actor = auditActorResolver.resolve();

        auditEventService.record(new AuditEventRequest(
            TradingAuditAction.ORDER_ACCEPTED,
            actor.type(),
            actor.id(),
            order.getOrderId(),
            AuditOutcome.SUCCESS,
            OrderConstants.AUDIT_REASON_NONE,
            AuditContext.current(),
            null,
            Map.of(OrderConstants.AUDIT_STATUS_KEY, order.getOrderStatus()),
            Map.of(
                OrderConstants.AUDIT_OPERATION_KEY, OrderConstants.AUDIT_OPERATION_ORDER_SUBMIT,
                OrderConstants.AUDIT_TRANSPORT_KEY, OrderConstants.AUDIT_TRANSPORT_REST
            ),
            Instant.now()
        ));
    }

    /**
     * Records an audit event when order validation fails.
     *
     * The audit event identifies the validation failure, records the rejected
     * status, captures the current audit context, and stores operation metadata.
     */
    private void recordFailureAudit(
        InvalidTradeOrderException exception
    ) {
        var actor = auditActorResolver.resolve();

        auditEventService.recordFailure(new AuditEventRequest(
            TradingAuditAction.ORDER_VALIDATION_FAILED,
            actor.type(),
            actor.id(),
            null,
            AuditOutcome.FAILURE,
            OrderConstants.AUDIT_REASON_VALIDATION_FAILED,
            AuditContext.current(),
            null,
            Map.of(OrderConstants.AUDIT_STATUS_KEY, OrderConstants.STATUS_REJECTED),
            Map.of(
                OrderConstants.AUDIT_OPERATION_KEY, OrderConstants.AUDIT_OPERATION_ORDER_SUBMIT,
                OrderConstants.AUDIT_TRANSPORT_KEY, OrderConstants.AUDIT_TRANSPORT_REST
            ),
            Instant.now()
        ));
    }
}
