# PLAT-011 trading-service audit implementation

This service implements `audit-event-v1` in `trading.audit_log` only. It does not
read or write another service's schema and does not create a centralized audit store.

## Wired scope

The existing scaffold has only order placement. Successful placement emits
`order.accepted`; service-level rejection and HTTP validation failures emit
`order.validation-failed`. The action vocabulary also reserves the approved Trading
names for reservation, execution, cancellation, duplicate/idempotency, timeout,
reconciliation, alert, auto-sell, and SIP workflows, but no workflow is invented or
emitted until its service implementation exists.

The existing scaffold has no persisted order mutation yet, so this story does not
introduce one. The order path still has a transaction boundary ready for the approved
order mutation; its successful audit insert runs in that caller transaction.
Validation failures use a new transaction so the failure evidence survives the
rejected request. An audit persistence failure is surfaced and cannot be reported as
a successful business mutation.

## Migration and recovery

`V3__create_trading_audit_log.sql` is the next version after V1 and V2. A clean
install applies V1, V2, and V3; an upgrade applies V3 after the existing V2 history
entry. The migration creates only `trading.audit_log` and its local indexes/append-only
guard. Applied migrations are never edited. Rollback is a compatible artifact rollback
or approved forward migration/restore procedure; `trading.flyway_schema_history` and
audit records are not deleted.

## Reads, export, retention, and unresolved decisions

`AuditEventService.find` is the service-local, bounded query hook and requires
`ROLE_ADMIN` or `ROLE_AUDIT_READ`. Queries can filter by time, correlation, entity,
actor, outcome, and reason code and should be paged with `occurredAt, auditId` ordering. There is no public
audit endpoint or asynchronous export/purge job in this scaffold. Retention duration,
archive medium, export format, legal hold, and purge authorization remain unresolved
repository decisions; implementing them requires an approved follow-up contract.
