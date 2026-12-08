# TR-US-001 - Validate User and Stock Eligibility for Order Entry

## Backlog Metadata

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-SPEC-001; PLAT-006; ID-US-001 and MD-US-001 contracts; contract-faithful mocks are permitted in Sprint 1
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

## User Story

As an authenticated investor,
I want the platform to validate my trading eligibility and the selected stock before order entry continues,
so that an order can proceed only when my account, KYC status, and the instrument satisfy the approved Trading, Identity, and Market Data contracts.

## Scope

Repository: `Stockastic` monorepo
Module: `services/trading-service` order-entry eligibility guard and its Gateway contract integration
Frontend: Use the Gateway order-preview route only; render actionable eligibility, unauthorized, unavailable, and correlation-aware error states. Do not duplicate account, KYC, or stock-tradability rules in React.
Backend: Authenticate the request, derive the subject from the verified security context, obtain current Identity eligibility, validate the canonical `stockId` with Market Data, map business rejection versus dependency failure, and run this guard before order persistence or Portfolio reservation. The guard must be reusable by order submit.
Database: No migration or new table. This story must not create an order, reservation, outbox event, or durable eligibility cache.
External Services: API Gateway; Identity for account status, role, KYC status, and trading eligibility; Market Data for stock identity, active/support status, tradability, and the current contract-required stock state. Portfolio is not called by this story.

## Functional Flow

1. The investor submits order-entry data through `POST /api/v1/trading/orders/preview`. The Gateway authenticates the request and forwards the request with the correlation ID; direct browser-to-Trading calls are not supported.
2. Trading derives `userId` and role from the verified authentication context. It never trusts a browser-supplied owner, account-status, KYC-status, or eligibility field.
3. Trading checks the Identity contract. The account must be `ACTIVE`, the subject must be an investor permitted to trade, KYC must be `APPROVED`, and the returned `tradingEligible` decision must be true.
4. If the account is not eligible, Trading returns a safe business rejection immediately. It does not call Portfolio and does not persist an order or reservation.
5. If the account is eligible, Trading validates the canonical `stockId` against the Market Data contract. The stock must exist, be active, supported, and tradable for order entry.
6. If the stock is inactive, unsupported, missing, or not tradable, Trading returns a safe business rejection before any order or reservation side effect.
7. If Identity or Market Data is unavailable, times out, returns an invalid contract response, or cannot establish a trustworthy decision, Trading fails closed with a distinct retryable `503` outcome and the original correlation ID. The client may retry the read-only preview, but must not automatically replay a later order mutation.
8. When both checks pass, Trading hands the request to the approved order-preview/rules flow and returns the existing OR-001 preview contract. This story does not itself calculate funds, holdings, market-session rules, charges, or execution.

## API Contract

### Endpoint

`POST /api/v1/trading/orders/preview`

This is the approved OR-001 Gateway endpoint. TR-US-001 adds the eligibility gate; it does not introduce a separate public `/eligibility` endpoint. The same server-side guard is required before the later idempotent submit operation, `POST /api/v1/trading/orders`.

### Request

The request follows the approved Trading order-preview contract. Eligibility uses the authenticated subject and `stockId`; the remaining fields are passed to the subsequent order-rule validation flow.

```json
{
  "stockId": "uuid",
  "side": "BUY",
  "orderType": "MARKET",
  "quantity": 50,
  "limitPrice": null
}
```

Request requirements:

- `stockId` is required and is the canonical stock identifier; a client cannot substitute an arbitrary symbol for eligibility.
- Unknown fields are rejected according to the shared DTO contract.
- Ownership and eligibility fields are server-owned and cannot be supplied by the client.
- The request carries the authenticated session/access token at the Gateway boundary and a correlation ID, generated if one was not provided.

### Success Response

After the eligibility gate succeeds, the endpoint returns the approved OR-001 preview response. The response is not an indication that an order has been persisted or accepted for execution.

```json
{
  "stockId": "uuid",
  "symbol": "RELIANCE",
  "side": "BUY",
  "orderType": "MARKET",
  "quantity": 50,
  "currency": "INR",
  "indicativePrice": 2485.50,
  "estimatedAmount": 124275.00,
  "charges": 18.45,
  "totalDebitOrCredit": 124293.45,
  "availableBalance": 125000.00,
  "marketSessionStatus": "OPEN",
  "warnings": [],
  "quotedAtUtc": "2026-08-27T06:49:00Z"
}
```

Eligibility facts are used as authoritative server-side inputs. They must not be replaced with stale client state or exposed beyond the fields approved by the public response contract.

### Error Response

```json
{
  "timestamp": "2026-09-16T00:00:00Z",
  "status": 403,
  "code": "TRADING_ACCOUNT_INELIGIBLE",
  "message": "This account is not currently eligible to place orders.",
  "fieldErrors": [],
  "correlationId": "correlation-id",
  "retryable": false,
  "details": {
    "reasonCode": "KYC_NOT_APPROVED"
  }
}
```

Error response requirements:

- Use the shared error envelope and preserve the correlation ID across Gateway, Trading, and dependency calls.
- Messages and details are safe and must not reveal credentials, KYC documents, provider internals, database information, or another user’s data.
- Business ineligibility is not reported as dependency unavailability.
- A dependency failure is retryable only when the decision could not be obtained; a failed preview must never be treated as a successful order.

### Error Cases

- `400 Bad Request`: Missing or malformed `stockId`, invalid request shape, or unsupported input fields. Code: `VALIDATION_ERROR`; `retryable: false`.
- `401 Unauthorized`: Missing, expired, malformed, or invalid access authentication. Code: `UNAUTHORIZED`; `retryable: false`.
- `403 Forbidden`: Account is blocked, inactive, deleted, pending, non-investor, not `tradingEligible`, or KYC is not `APPROVED`. Code: `TRADING_ACCOUNT_INELIGIBLE`; `retryable: false`.
- `403 Forbidden`: Stock is inactive, unsupported, or not tradable for order entry. Code: `STOCK_NOT_TRADABLE`; `retryable: false`.
- `404 Not Found`: The requested stock cannot be resolved by the approved Market Data contract and the contract requires non-disclosing not-found behavior. Code: `STOCK_NOT_FOUND`; `retryable: false`.
- `409 Conflict`: Reserved for an approved contract/state conflict that prevents the preview from being evaluated; no order or reservation may be created. Code: `ELIGIBILITY_STATE_CONFLICT`; `retryable: false`.
- `503 Service Unavailable`: Identity or Market Data is unavailable, times out, returns an invalid response, or cannot provide a trustworthy current decision. Code: `ELIGIBILITY_DEPENDENCY_UNAVAILABLE`; `retryable: true`.
- `500 Internal Server Error`: Unexpected failure after safe error mapping. Code: `INTERNAL_ERROR`; `retryable: false` unless the shared error policy explicitly classifies the failure as retryable.

## Database Changes

- Migration: None.
- Tables: No changes. Existing `trading` tables must not receive a row for a rejected or unavailable eligibility check.
- Indexes: None.
- Seed data: Add only contract-faithful test fixtures/mocks for active and ineligible Identity subjects and active, inactive, unsupported, and missing Market Data stocks; do not add production seed data.

## Security

- Token or session type: Authenticated Gateway request with the approved short-lived access token; refresh credentials remain protected by the Identity cookie contract and are not handled by Trading.
- Required permissions: Authenticated investor with `accountStatus=ACTIVE`, `kycStatus=APPROVED`, and `tradingEligible=true`.
- Ownership rules: Derive `userId` from the verified token or approved trusted Identity read. Ignore or reject any client-supplied owner/account identifier. This story checks eligibility for the current subject only.

### Authentication and Authorization

- Access classification: KYC-gated
- Authentication behavior: Gateway authenticates the request. Trading accepts only the approved authenticated context and propagates correlation metadata to Identity and Market Data calls.
- Authorization behavior: Trading requires an investor subject whose current Identity state permits trading. Identity remains the owner of account status, role, KYC, and derived trading eligibility.
- Unauthorized behavior: Return `401` without disclosing whether the account, KYC record, or stock exists.
- Forbidden behavior: Return a safe `403` business rejection with an allow-listed reason code; do not call Portfolio or persist order-side effects.

## Acceptance Criteria

- [ ] An authenticated investor request checks current account status, investor permission, approved KYC, and `tradingEligible` through the versioned Identity contract before order entry continues.
- [ ] The request checks the canonical `stockId` through the versioned Market Data contract and accepts only an active, supported, tradable stock.
- [ ] Blocked, inactive, deleted, pending, or non-investor accounts, and inactive, unsupported, missing, or non-tradable stocks, receive a safe business rejection before order persistence or Portfolio reservation.
- [ ] Identity and Market Data failures, timeouts, malformed responses, and unavailable decisions return a distinct retryable `503` outcome with correlation context; they are never mapped to an ineligible business result or a successful order.
- [ ] The browser reaches Trading only through the Gateway, and the server ignores client-supplied ownership or eligibility fields.
- [ ] Rejected and unavailable checks create no order, reservation, outbox, or Portfolio side effect, and no sensitive data is written to logs.
- [ ] When both checks pass, the existing OR-001 preview flow receives the authoritative eligibility result and returns the approved preview contract; this story does not claim order persistence, funds/holdings validation, or execution.

## Tests

- Unit tests: Eligibility decision matrix for every account/KYC/trading-status combination; stock active/support/tradability matrix; fail-closed handling for null, stale, contradictory, and malformed dependency responses; error-code and retryability mapping; prevention of client-field authority.
- Integration tests: Gateway-to-Trading authenticated preview flow; Identity and Market Data contract-faithful mocks; account rejection before Market Data when appropriate; stock rejection after account approval; dependency timeout/unavailable paths; assertions that no order, reservation, outbox, or Portfolio client call occurs on rejection/failure.
- Contract tests: OR-001 request/response and shared error envelope; Identity current-user/eligibility DTO and status enums; Market Data stock/tradability response; correlation propagation; Gateway-only routing and direct-service access rejection.
- Security tests: Missing/expired token, non-investor role, cross-user or forged eligibility fields, sensitive-log redaction, and non-disclosure behavior.
- End-to-end/accessibility tests: Authenticated order-entry success, account-denied, stock-denied, and dependency-degraded states; actionable error announcement, focus handling, retry affordance for `503`, and no automatic order replay.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

-
  The approved v1 baseline requires `ACTIVE` account status and `APPROVED` KYC for Trading writes; no client-side or cached eligibility result is authoritative.
-
  Market Data owns stock master data and decides whether a stock is active, supported, and tradable. Trading does not read the Market Data database or Redis directly.
-
  The preview operation is side-effect-free. Portfolio reservation occurs only in a later approved order flow after eligibility and order rules succeed.
-
  Sprint 1 may use contract-faithful Identity and Market Data mocks, but mock behavior must match the versioned response and error contracts.

### Dependencies

- TR-SPEC-001 order-entry contract and approved Trading service contract.
- PLAT-006 Gateway authentication, routing, correlation, and standard error behavior.
- ID-US-001 Identity account/KYC/trading-eligibility contract, including `/api/v1/identity/me` or its approved trusted service-read equivalent.
- MD-US-001 Market Data stock-master/tradability contract.
- Shared error envelope, service-identity authentication, observability, and redaction policies.

### Environment Configuration

- Variable or setting: Trading-to-Identity and Trading-to-Market-Data service endpoints.
- Required value/source: Environment-specific service discovery/configuration; never a browser-provided URL.
- Local development behavior: Use deterministic contract-faithful mocks when dependent services are not running; expose mock outage and malformed-response cases for tests.
- Variable or setting: Dependency connect/read timeout and bounded retry policy.
- Required value/source: Deployment configuration reviewed with the service contract; read-only preview checks may use bounded retry, while order mutations must not be automatically replayed.
- Local development behavior: Keep timeouts short enough to exercise `503` behavior deterministically.
- Secret handling: Service credentials, signing keys, and tokens come from the approved secret/configuration mechanism. Never put them in source, request bodies, fixtures, logs, or error details.

## Out of Scope

- Capturing or editing the complete order form beyond the shared preview request shape; see TR-US-002.
- Market-session, quantity, limit-price, funds, holdings, charge, or fee validation; see TR-US-003 and the Portfolio reservation contracts.
- Creating, persisting, submitting, filling, cancelling, or reconciling an order.
- Calling Portfolio, locking funds/shares, creating an outbox event, or writing a durable eligibility cache.
- Implementing Identity account/KYC decisions or Market Data stock-master administration.
- Browser-direct calls to Trading or reproducing server-side eligibility rules in the frontend.

## Implementation Notes

- Implement a small server-side eligibility policy/guard with an explicit decision type such as `ELIGIBLE`, `ACCOUNT_INELIGIBLE`, `STOCK_NOT_TRADABLE`, or `DEPENDENCY_UNAVAILABLE`; keep dependency DTOs behind typed clients/adapters.
- Validate Identity first so an ineligible account receives a consistent business result without unnecessary stock-data disclosure. After account approval, validate `stockId` with Market Data.
- Treat missing, contradictory, stale, or schema-incompatible dependency fields as unavailable unless the approved contract explicitly defines a safe business interpretation. Fail closed.
- Preserve the incoming correlation ID and log only decision category, dependency outcome, latency, and safe identifiers. Never log access tokens, refresh tokens, KYC data, full account details, or provider payloads.
- Keep the guard reusable by both OR-001 preview and OR-002 submit. OR-002 still requires its own idempotency key and authoritative result handling; a successful preview never authorizes automatic submission.
- Update the approved Trading/OpenAPI and contract-test fixtures if implementation names or response fields change; do not invent a second public eligibility route.
