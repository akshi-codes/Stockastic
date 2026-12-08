package com.stockastic.portfolio.audit;


/**
 * Represents the possible audit actions in the system.
 *
 * @class AuditAction
 * @brief Defines the possible audit actions in the system.
 */
/** Stable Portfolio audit action names; these are logical operations, not Java methods or URLs. */
public final class AuditAction {

    public static final String ACCOUNT_WALLET_CREATED = "account-wallet.created";
    public static final String ACCOUNT_WALLET_RETRIEVED = "account-wallet.retrieved";
    public static final String ACCOUNT_WALLET_RECONCILIATION_REQUIRED = "account-wallet.reconciliation-required";

    public static final String WALLET_FUNDED = "wallet.funded";
    public static final String WALLET_FUNDING_FAILED = "wallet.funding-failed";
    public static final String WITHDRAWAL_REQUESTED = "withdrawal.requested";
    public static final String WITHDRAWAL_CANCELLED = "withdrawal.cancelled";
    public static final String WITHDRAWAL_SUCCEEDED = "withdrawal.succeeded";
    public static final String WITHDRAWAL_FAILED = "withdrawal.failed";
    public static final String CASH_RESERVED = "reservation.cash-reserved";
    public static final String SHARES_RESERVED = "reservation.shares-reserved";
    public static final String RESERVATION_COMMITTED = "reservation.committed";
    public static final String RESERVATION_RELEASED = "reservation.released";
    public static final String RESERVATION_RECONCILED = "reservation.reconciled";
    public static final String LEDGER_MUTATED = "ledger.mutated";
    public static final String HOLDING_MUTATED = "holding.mutated";
    public static final String SETTLEMENT_COMPLETED = "settlement.completed";
    public static final String SETTLEMENT_FAILED = "settlement.failed";
    public static final String SETTLEMENT_RECONCILED = "settlement.reconciled";
    public static final String EXPORT_REQUESTED = "audit.export-requested";
    public static final String RETENTION_ARCHIVED = "audit.retention-archived";
    public static final String RETENTION_PURGED = "audit.retention-purged";
    public static final String RETENTION_FAILED = "audit.retention-failed";

    private AuditAction() {
    }
}
