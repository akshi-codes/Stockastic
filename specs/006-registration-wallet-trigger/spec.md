# PF-US-001: Trigger wallet setup after registration

Branch: `chore/PF-US-001-trigger-wallet-creation`
Date: 2026-09-28
Scope approved by the user's implementation request and failure-handling clarification.

## Requirements and acceptance

- FR-001: Each successful new investor registration durably records exactly one Identity-owned wallet provisioning intent in the same transaction as the account, credentials and consent. Rejected or rolled-back registrations create no intent or outbound request.
- FR-002: After commit, Identity immediately calls `POST /internal/v1/portfolio/account-wallet` as `identity-service`, with the persisted user ID, `INVESTOR`, `ACTIVE`, a stable UUID idempotency key and a UUID correlation ID. Portfolio owns account/wallet creation and uniqueness.
- FR-003: Accept validated `201 CREATED` and `200 RETRIEVED` results. Successful intents are terminal; login, refresh, market navigation and page reload never initiate provisioning.
- FR-004: A failed or ambiguous call must not roll back the committed user or turn successful registration into a failure. Preserve durable reconciliation evidence. Do not blindly replay an ambiguous POST or repair Portfolio data.
- FR-005: Recover never-attempted pending intents after restart. Atomically claim each intent before sending, so concurrent instances cannot dispatch it twice. A process crash after claiming requires reconciliation, since whether Portfolio committed is unknown.
- FR-006: On successful registration replace the browser route with `/market/discovery`. Remove the account-created receipt page entirely. Keep the public route and existing authentication contract; registration does not issue a session.
- FR-007: Keep service tokens, registration passwords, PII, balances and remote response bodies out of provisioning storage/logs. Preserve correlation and bounded outcome metrics.

## Clarifications

The user confirmed that when Portfolio is unavailable, registration still succeeds and opens market discovery while wallet setup is recorded for recovery. Recovery of an attempted/ambiguous call requires operator reconciliation under the existing PF-US-001 contract. No automatic retries of an attempted POST are introduced. A pending, never-claimed intent can be delivered after restart.

## Success criteria

- SC-001: Contract tests prove correct service identity, required headers/body, both success responses and safe failure classification.
- SC-002: Transaction tests prove no pre-commit request, no request on rollback, atomic dispatch claims, terminal completion and recorded failures.
- SC-003: Registration success navigates directly to public market discovery; the receipt markup no longer exists.

## References

- [Portfolio contract](../002-pf-us-001-create-portfolio-account-wallet/contracts/pf-us-001-internal-boundary.md)
- [Plan](plan.md), [tasks](tasks.md), [validation and recovery](quickstart.md)
