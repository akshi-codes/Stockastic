# Data Model: TR-US-001 Order-Entry Eligibility Guard

**Feature**: [spec.md](./spec.md)
**Persistence owner**: Trading Service owns existing order data; this feature adds no durable model.

## Persistence Decision

No database migration, table, index, seed data, entity, outbox record, order row, reservation row, or durable eligibility cache is required. OR-001 remains read-only. Trading must not read or write Identity, Market Data, or Portfolio schemas.

## Transient Request and Decision Models

### OrderPreviewRequest

| Field | Type | Required | Rules |
|---|---|---:|---|
| `stockId` | opaque UUID/string identifier | Yes | Canonical Market Data identifier; malformed values fail validation |
| `side` | enum/string | Yes | Existing OR-001 contract controls allowed values |
| `orderType` | enum/string | Yes | Existing OR-001 contract controls allowed values |
| `quantity` | positive number | Yes | Existing OR-001 rules own validation; TR-US-001 does not calculate it |
| `limitPrice` | nullable positive number | Conditional | Existing OR-001 rules own validation |

Unknown fields are rejected. No owner, account, role, KYC, or trading-eligibility field is accepted as authoritative.

### AuthenticatedSubject

| Field | Source | Rules |
|---|---|---|
| `userId` | verified security context | Required logical identifier; never sourced from request body |
| `role` | verified security context | Must represent an investor permitted to trade |
| `correlationId` | Gateway/request context | Preserved through all dependency calls and responses |

### IdentityEligibilityDecision

| Field | Type | Rules |
|---|---|---|
| `userId` | logical identifier | Must match the authenticated subject requested by Trading |
| `role` | enum | `INVESTOR` is required; other role values are not eligible for this flow |
| `accountStatus` | enum | `ACTIVE` passes; `BLOCKED`, `DELETED`, `INACTIVE`, and `PENDING` reject |
| `kycStatus` | enum | `NOT_SUBMITTED`, `PENDING`, `APPROVED`, `REJECTED`, or workflow-only `PENDING_REVIEW`; only `APPROVED` passes |
| `tradingEligible` | boolean | Must be `true` |
| `reviewRequired` | boolean | Must be contract-valid; it cannot override the four approval conditions |
| `reasonCode` | allow-listed value | May be retained internally and exposed only where the public error contract allows |
| `evaluatedAtUtc` | — | Not part of the approved Identity response fields |

Any missing, null, contradictory, stale, or schema-incompatible required field produces `DEPENDENCY_UNAVAILABLE`, not eligibility approval.

### StockEligibilityDecision

| Field | Type | Rules |
|---|---|---|
| `stockId` | logical identifier | Approved response field; must equal the requested canonical `stockId` |
| `exists` | boolean | Must be `true`; `false` follows the approved safe missing-stock mapping |
| `active` | boolean | Must be `true` |
| `supported` | boolean | Must be `true` |
| `tradable` | boolean | Must be `true` |
| `reasonCode` | allow-listed value | Safe business reason only |
| `evaluatedAtUtc` | — | Not part of the approved Market Data response fields |
| `freshness` | enum | `LIVE` or `DELAYED` passes; `STALE` or `UNAVAILABLE` is untrusted |

The adapter must reject a response whose `stockId` does not match the request or whose fields contradict one another.

### EligibilityDecision

The application-level decision is one of:

- `ELIGIBLE`: Identity and stock checks passed; preview may continue.
- `ACCOUNT_INELIGIBLE`: Identity returned a current negative business decision.
- `STOCK_NOT_TRADABLE`: Market Data returned a current negative stock decision.
- `STOCK_NOT_FOUND`: Market Data returned its approved non-disclosing not-found result.
- `DEPENDENCY_UNAVAILABLE`: A trustworthy current decision could not be obtained.

This is transient application state, not a persisted lifecycle.

### PreviewUiState

| State | Meaning | Permitted action |
|---|---|---|
| `idle` | No preview requested | Enter/modify valid order data |
| `loading` | Read-only preview in progress | Wait; prevent duplicate preview action |
| `success` | Approved preview result received | Review; explicit later submit remains separate |
| `validation` | Request data invalid | Correct associated fields |
| `unauthorized` | Authentication missing/invalid | Sign in or recover session |
| `denied` | Account or stock business rejection | Follow safe guidance; no automatic retry required |
| `unavailable` | Retryable dependency uncertainty | Explicitly retry read-only preview |
| `failure` | Unexpected safe failure | Follow support/recovery guidance |

Preview UI state must never be used as proof that an order was submitted.

## Relationships and Invariants

```text
AuthenticatedSubject
        |
        v
IdentityEligibilityDecision --approved--> StockEligibilityDecision --approved--> OR-001 PreviewResult
        |                                      |
        +--negative: account rejection         +--negative: stock rejection
        +--untrusted: retryable 503             +--untrusted: retryable 503
```

- Identity is evaluated before Market Data when Identity already rejects.
- Both decisions must be current and trustworthy before preview continues.
- No decision creates or updates durable Trading state.
- The later OR-002 submit flow must re-evaluate authoritative eligibility; a preview decision is not a durable authorization token.
