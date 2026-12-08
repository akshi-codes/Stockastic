package com.stockastic.tradingservice.audit;

/**
 * Trading-owned audit vocabulary. Only actions for implemented workflows are
 * emitted; the remaining values reserve the shared names for later approved
 * Trading workflows without creating those workflows here.
 */
public enum TradingAuditAction {
    ORDER_ACCEPTED("order.accepted", "order"),
    ORDER_REJECTED("order.rejected", "order"),
    ORDER_VALIDATION_FAILED("order.validation-failed", "order"),
    RESERVATION_REQUESTED("reservation.requested", "reservation"),
    ORDER_EXECUTED("order.executed", "order"),
    ORDER_CANCELLED("order.cancelled", "order"),
    CANCELLATION_REJECTED("order.cancellation-rejected", "order"),
    DUPLICATE_DETECTED("order.duplicate-detected", "order"),
    TIMEOUT_AMBIGUOUS("order.timeout-ambiguous", "order"),
    ORDER_RECONCILED("order.reconciled", "order"),
    ALERT_CREATED("alert.created", "alert"),
    ALERT_TRIGGERED("alert.triggered", "alert"),
    ALERT_DEACTIVATED("alert.deactivated", "alert"),
    AUTO_SELL_CREATED("auto-sell.created", "autoSell"),
    AUTO_SELL_TRIGGERED("auto-sell.triggered", "autoSell"),
    AUTO_SELL_COMPLETED("auto-sell.completed", "autoSell"),
    SIP_CREATED("sip.created", "sip"),
    SIP_STATUS_CHANGED("sip.status-changed", "sip"),
    SIP_EXECUTION_RECORDED("sip.execution-recorded", "sip");

    private final String value;
    private final String entityType;

    TradingAuditAction(String value, String entityType) {
        this.value = value;
        this.entityType = entityType;
    }

    public String value() {
        return value;
    }

    public String entityType() {
        return entityType;
    }
}
