# TR-US-001 Eligibility Boundary Contract

**Status**: Approved feature integration contract; production implementation subject to verification
**Version**: v1
**Consumers**: Trading Service
**Producers**: Identity Service and Market Data Service
**Public route affected**: Existing OR-001 `POST /api/v1/trading/orders/preview` only

This artifact defines the minimal read-only dependency shapes required by TR-US-001. It does not create a second public endpoint, authorize browser calls to internal routes, or permit cross-schema access. If the owning service provides an equivalent approved path, Trading may configure the adapter to that path without changing the public OR-001 contract.

## Public Trading Contract

The Gateway continues to route:

```text
POST /api/v1/trading/orders/preview
```

The request and successful response remain the approved OR-001 shapes. The request contains the canonical `stockId`, side, order type, quantity, and optional limit price. The response is a side-effect-free preview and never indicates order persistence, submission, execution, or Portfolio reservation. TR-US-001 owns eligibility gating and orchestration only; it does not redefine OR-001 calculations or introduce an alternative preview schema. Contract-faithful preview-policy doubles are permitted for isolated tests when the approved OR-001 policy is not yet available.

The Gateway creates or preserves `X-Correlation-Id`, and Trading returns it in the shared response/error contract.

## Internal Request Rules

- Trading-to-Identity and Trading-to-Market Data calls use authenticated `/internal/v1` service-to-service transport.
- The caller presents a short-lived `X-Internal-Service-Token` issued by Identity and identifies itself as `trading-service`.
- The receiver validates signature, issuer, audience, expiry, service token type, caller allowlist, and correlation ID. This authentication behavior is approved for both dependency reads.
- No browser can call these routes. No user role or Gateway proof substitutes for service identity.
- The logical subject/stock IDs sent by Trading are derived from verified request context and validated request data, respectively.
- Secrets, tokens, dependency payloads, and raw KYC/account details never appear in logs or public errors.

## Identity Eligibility Read

**Logical operation**: Read current eligibility for the already verified subject.

**Approved internal route**: `GET /internal/v1/identity/users/{userId}/eligibility`

The path is the approved Identity-to-Trading internal route aligned with the approved `GET /api/v1/identity/me` response shape. The adapter must not fall back to direct database access or browser/Gateway replay. The approved response fields are `userId`, `role`, `accountStatus`, `kycStatus`, `tradingEligible`, and `reviewRequired`. The approved status values and acceptance rules are: `role=INVESTOR`; `accountStatus=ACTIVE` required, with `BLOCKED`, `DELETED`, `INACTIVE`, or `PENDING` rejected; `kycStatus` may be `NOT_SUBMITTED`, `PENDING`, `APPROVED`, `REJECTED`, or workflow-only `PENDING_REVIEW`, with only `APPROVED` accepted; `tradingEligible` is boolean and must be true; `reviewRequired` is boolean and cannot override these conditions. Identity reads use the approved timeout, retry, freshness, and error behavior defined below.

### Response minimum

```json
{
  "userId": "uuid",
  "role": "INVESTOR",
  "accountStatus": "ACTIVE",
  "kycStatus": "APPROVED",
  "tradingEligible": true,
  "reviewRequired": false
}
```

Trading accepts the decision only when `userId` matches the verified subject, role is `INVESTOR`, account status is `ACTIVE`, KYC status is `APPROVED`, and `tradingEligible` is true. Required missing or contradictory fields map to `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE` with `retryable=true`.

### Identity outcomes

| Producer outcome | Trading result |
|---|---|
| Current negative account/KYC/role/eligibility decision | `403 TRADING_ACCOUNT_INELIGIBLE`, retryable false |
| Unknown subject under the approved safe contract | Safe contract-defined 4xx result; no cross-user disclosure |
| Timeout, connection failure, `5xx`, malformed body, invalid fields, stale/contradictory response | `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE`, retryable true |
| Unauthorized/disallowed internal caller | Internal integration failure; never an investor eligibility rejection |

## Market Data Stock Eligibility Read

**Logical operation**: Read current order-entry eligibility for one canonical stock.

**Approved internal route**: `GET /internal/v1/market/stocks/{stockId}/eligibility`

The route is the approved Market Data-to-Trading internal read path. It is read-only and owned by Market Data. Trading must not query `market_data` PostgreSQL or Redis directly. The approved response fields are `stockId`, `exists`, `active`, `supported`, `tradable`, and `freshness`. `exists`, `active`, `supported`, and `tradable` are boolean fields; all four must be true for approval. `freshness` accepts `LIVE` or `DELAYED`; `STALE` and `UNAVAILABLE` are untrusted. Market Data reads use the approved timeout, retry, and error behavior defined below.

### Response minimum

```json
{
  "stockId": "uuid",
  "exists": true,
  "active": true,
  "supported": true,
  "tradable": true,
  "freshness": "LIVE"
}
```

Trading accepts the decision only when the returned `stockId` matches the requested identifier, all four boolean eligibility fields are true, and `freshness` is `LIVE` or `DELAYED`.

### Market Data outcomes

| Producer outcome | Trading result |
|---|---|
| Active, supported, tradable stock | Continue to OR-001 preview |
| Inactive, unsupported, or non-tradable stock | `403 STOCK_NOT_TRADABLE`, retryable false |
| Missing stock under approved non-disclosing behavior | `404 STOCK_NOT_FOUND`, retryable false |
| Timeout, connection failure, `5xx`, malformed body, mismatched ID, stale/unavailable/contradictory response | `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE`, retryable true |

## Shared Trading Errors

All public results use the approved safe error envelope with `code`, `message`, `correlationId`, optional `fieldErrors`, and `retryable`. The statuses are:

| Status | Code | Retryable | Use |
|---:|---|---:|---|
| 400 | `VALIDATION_ERROR` | false | Invalid request shape, malformed `stockId`, unknown field |
| 401 | `UNAUTHORIZED` | false | Missing/invalid end-user authentication |
| 403 | `TRADING_ACCOUNT_INELIGIBLE` | false | Current Identity business rejection |
| 403 | `STOCK_NOT_TRADABLE` | false | Current Market Data stock rejection |
| 404 | `STOCK_NOT_FOUND` | false | Approved non-disclosing missing-stock behavior |
| 409 | `ELIGIBILITY_STATE_CONFLICT` | false | Contract-defined evaluation conflict only |
| 503 | `ELIGIBILITY_DEPENDENCY_UNAVAILABLE` | true | No trustworthy current dependency decision |
| 500 | `INTERNAL_ERROR` | false | Unexpected safely mapped failure |

## Compatibility and Approval Gate

- No public route, OR-001 field, error envelope, or existing OR-002 idempotency behavior is changed by this artifact.
- The Identity and Market Data internal read routes, response fields, values, authentication, correlation, freshness, retry, and error behavior are approved as documented above.
- T003 is complete for the dependency approval gate. Production adapter enablement remains subject to the implementation sequence and normal verification tasks.
- Sprint 1 may use named contract-faithful mocks for both producers. Mocks must cover eligible, ineligible, missing, inactive, unsupported, non-tradable, timeout, unavailable, malformed, stale, and contradictory outcomes.
- `409 ELIGIBILITY_STATE_CONFLICT` is valid only when an owning producer contract explicitly defines the conflict. If no such approved contract exists, Trading must not invent a 409 mapping for this feature.
- Any producer contract change must update this artifact, fixtures, adapter tests, and the plan before implementation proceeds.
