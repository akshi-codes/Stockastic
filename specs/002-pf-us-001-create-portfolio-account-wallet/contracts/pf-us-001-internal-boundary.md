# PF-US-001 Internal Boundary Contract Profile

**Status**: Approved implementation contract
**Producer**: Identity Service
**Consumer**: Portfolio Service
**Boundary**: Authenticated versioned internal service boundary

## Purpose

Identity requests Portfolio to create or retrieve the Portfolio account-wallet pair
for an authoritative investor identity. Portfolio owns the resulting account, wallet,
balances, and local audit outcome. The operation is not exposed directly to browsers.

This document is the concrete PF-US-001 contract, using the approved repository-level
internal-service, REST, Portfolio, and audit contract conventions.

## Approved concrete v1 operation

| Method | Endpoint | Success | Allowed caller |
|---|---|---:|---|
| POST | `/internal/v1/portfolio/account-wallet` | `201` when created; `200` when retrieved | `identity-service` only |

Required headers are `X-Internal-Service-Token`, `X-Correlation-Id`, and
`X-Idempotency-Key`. The internal token must be a signed service token with
`token_type=service`, `scope=internal`, and `service_name=identity-service`.
Browsers, user tokens, Gateway proofs, and administrative tokens are rejected.

The request body is:

```json
{
  "userId": "018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e20",
  "role": "INVESTOR",
  "accountStatus": "ACTIVE"
}
```

`userId`, `role`, and `accountStatus` are supplied by the authenticated Identity
workflow. `role=INVESTOR` and `accountStatus=ACTIVE` are required. Unknown fields
return `MALFORMED_REQUEST`. Account/wallet identifiers, balances, currency, wallet
status, credentials, tokens, and other ownership claims are forbidden.

The safe response body is:

```json
{
  "accountId": "018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e21",
  "walletId": "018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e22",
  "currency": "INR",
  "availableBalance": 0.00,
  "lockedBalance": 0.00,
  "accountStatus": "ACTIVE",
  "walletStatus": "HEALTHY",
  "result": "CREATED",
  "createdAtUtc": "2026-09-11T10:15:30Z",
  "updatedAtUtc": "2026-09-11T10:15:30Z",
  "correlationId": "018f5f3e-0e54-7a34-b3a5-5c2c5a1f6e23"
}
```

`result` is `CREATED` for a new pair and `RETRIEVED` for an existing valid pair.

The idempotency scope is `identity-service + account-wallet operation + userId`.
Replaying the same key and request returns the authoritative result. Reusing a key
for another user returns `409 IDEMPOTENCY_CONFLICT`. A different key for an existing
user safely retrieves the pair. A uniqueness race returns the committed pair or the
approved conflict and never creates a duplicate financial effect.

## Required boundary properties

- Identity authenticates as an approved service principal; Portfolio independently
  validates authentication, issuer/audience, allowed caller, and request correlation.
- The request identifies the authoritative logical `userId` through the approved
  contract context. It must not accept client-controlled ownership claims, account or
  wallet identifiers, opening balances, wallet status, or currency overrides.
- Unknown request fields are rejected according to PLAT-006. API DTOs remain distinct
  from persistence entities.
- The operation is a create-or-retrieve command with duplicate-safe semantics. A
  repeated or concurrent request returns the existing authoritative result or the
  approved duplicate response; it never creates a second wallet or financial effect.
- The mutation uses the required UUID `X-Idempotency-Key` with the scope and replay
  behavior defined above. It is never used to authorize a different investor.
- A successful new result contains only approved opaque account/wallet identifiers,
  configured INR currency, zero available/locked balances, approved state, and safe
  UTC timestamps where applicable.
- The response echoes or exposes the approved correlation identifier and never contains
  credentials, tokens, secrets, unrelated investor data, raw personal data, or private
  financial payloads.
- Errors use the common safe envelope and map to `VALIDATION_ERROR` or
  `MALFORMED_REQUEST` (400), `UNAUTHORIZED` (401), `FORBIDDEN` (403),
  `IDEMPOTENCY_CONFLICT` or `PORTFOLIO_INTEGRITY_CONFLICT` (409),
  `DEPENDENCY_UNAVAILABLE` (503), or `INTERNAL_ERROR` (500).
- Identity/database unavailability and timeout ambiguity return a safe correlation-
  linked failure/degraded result. No blind second mutation is permitted.
- An existing account without a wallet returns a safe integrity conflict and creates
  reconciliation evidence. The boundary does not authorize automatic wallet repair.

## Transaction and audit behavior

Portfolio owns the transaction covering account creation, wallet creation, uniqueness
outcome, and required audit outcome. The existing Portfolio audit service is the local
write boundary; audit-write failure must prevent a successful mutation result. Audit
content is validated through the shared redaction allowlists and uses the approved
audit-event-v1 alignment.

## Persistence and audit decisions

Portfolio creates `portfolio.portfolio_account` and `portfolio.wallet` in one
transaction. Account ownership is unique by `user_id`; wallet ownership is one-to-one
by `account_id`; balances use `NUMERIC(19,2)` with non-negative checks; currency is
server-owned `INR`; account status is `ACTIVE`; wallet status is `HEALTHY`.

The required audit actions are `account-wallet.created`, `account-wallet.retrieved`,
and `account-wallet.reconciliation-required`. New-pair audit writes occur in the same
transaction as account and wallet creation. Audit payloads use audit-event-v1 and the
shared redaction policy.

## Compatibility and rollout

Identity's registration caller is specified in [registration wallet trigger](../../006-registration-wallet-trigger/spec.md).
It durably records one intent per newly registered user and sends only after the account commits.
Its saved user UUID is also the operation-scoped idempotency key. Failed or ambiguous attempts retain
reconciliation evidence; they do not roll back registration or trigger automatic POST replay.

Compatibility tests must prove the approved v1 contract and must not expose the
temporary scaffold endpoint as the PF-US-001 contract.

## Operations and verification evidence

Migration `V3__create_portfolio_account_wallet.sql` is forward-only. Backout uses an
approved database backup/snapshot or a corrective migration; neither the account-wallet
tables, `portfolio.audit_log`, nor Flyway history may be manually deleted or edited.
Persistence/dependency failures map to the safe retryable unavailable outcome, timeout
ambiguity maps to the safe retryable timeout outcome, and unresolved account-wallet
invariants emit `account-wallet.reconciliation-required` before returning the conflict.

The repository verification evidence is maintained with this contract so the concrete
wire and operational decisions remain in one file:

- Java compilation passed with the Portfolio Maven wrapper.
- The complete unit test suite (45 tests) passed with zero failures and zero errors; six PostgreSQL
  integration tests were skipped because the opt-in database profile was not enabled.
- Feature tests cover request/forbidden-field validation, configured INR and zero balances,
  persistence constraints, migration shape, internal-token authority, safe DTO mapping,
  redaction, metrics, account-without-wallet reconciliation, idempotency conflict, and
  concurrent same-user create/retrieve behavior.
- Opt-in PostgreSQL clean-install/upgrade verification remains environment-dependent and
  must be run when the local PostgreSQL container is available.
