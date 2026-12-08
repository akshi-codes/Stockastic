package com.stockastic.tradingservice.constants;

/** Shared order values used by the trading service application layer. */
public final class OrderConstants {

    public static final String SIDE_BUY = "BUY";
    public static final String SIDE_SELL = "SELL";
    public static final String TYPE_LIMIT = "LIMIT";
    public static final String STATUS_RECEIVED = "RECEIVED";
    public static final String STATUS_REJECTED = "REJECTED";

    public static final String DUPLICATE_IDEMPOTENCY_KEY_MESSAGE = "Duplicate idempotency key";
    public static final String ORDER_SIDE_REQUIRED_MESSAGE = "Order side is required";
    public static final String INVALID_ORDER_SIDE_MESSAGE = "Order side must be BUY or SELL";
    public static final String INVALID_QUANTITY_MESSAGE = "Quantity must be greater than zero";
    public static final String ORDER_TYPE_REQUIRED_MESSAGE = "Order type is required";
    public static final String IDEMPOTENCY_KEY_REQUIRED_MESSAGE = "Idempotency key is required";
    public static final String LIMIT_PRICE_REQUIRED_MESSAGE = "Limit price is required for LIMIT orders";

    public static final String AUDIT_REASON_NONE = "NONE";
    public static final String AUDIT_REASON_VALIDATION_FAILED = "VALIDATION_FAILED";
    public static final String AUDIT_STATUS_KEY = "status";
    public static final String AUDIT_OPERATION_KEY = "operation";
    public static final String AUDIT_OPERATION_ORDER_SUBMIT = "order.submit";
    public static final String AUDIT_TRANSPORT_KEY = "transport";
    public static final String AUDIT_TRANSPORT_REST = "rest";

    private OrderConstants() {
        throw new IllegalStateException("Utility class");
    }
}
