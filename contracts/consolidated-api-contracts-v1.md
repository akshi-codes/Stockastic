# Stockastic API Contracts — Consolidated v1

> **Status:** Approved  
> **Updated:** 2026-08-31  
> **Public base path:** `/api/v1`  
> **Trading source:** `All API Contracts/api.json` (`1.2.0-draft`)

This is the implementation-facing contract. It keeps endpoint ownership, required payloads, success shapes, business rules, dependencies, and unresolved decisions. Screen descriptions, repeated examples, loading-state prose, and duplicate source contracts are intentionally omitted.

## 1. Common Contract

| Concern | Rule |
|---|---|
| Gateway | All browser REST traffic uses `/api/v1`; browsers never call `/internal/v1` |
| Authentication | Bearer access token except public Market Data reads; refresh credential uses a protected cookie |
| Ownership | Derive `userId` and `reviewerUserId` from authentication; never trust browser-supplied ownership IDs |
| Trading eligibility | Trading writes require an `ACTIVE` account and `APPROVED` KYC |
| JSON | `camelCase` fields |
| Time | UTC ISO-8601; timestamp fields should use `*AtUtc` or `*TimestampUtc` |
| Money | Decimal-safe JSON numbers with ISO-4217 `currency`; no formatted currency strings |
| Correlation | Accept optional `X-Correlation-Id`; return/generated ID on every error |
| Idempotency | `Idempotency-Key` UUID is mandatory for order submission/cancellation, SIP creation/status changes, and money-affecting Portfolio mutations |
| Sensitive data | Never return/log passwords, protected tokens, OTP values, full PAN/Aadhaar, biometrics, or ordinary-response full bank account numbers |
| Missing prices | Return `null` plus freshness/reason; never substitute `0` |
| Price freshness | `LIVE`, `DELAYED`, `STALE`, or `UNAVAILABLE`, with provider/valuation timestamp |

### Error envelope

```json
{
  "code": "VALIDATION_ERROR",
  "message": "One or more fields are invalid.",
  "correlationId": "corr-8c9f2d",
  "fieldErrors": [
    { "field": "quantity", "code": "MUST_BE_POSITIVE", "message": "Quantity must be greater than zero." }
  ],
  "retryable": false
}
```

Standard statuses: `400` validation, `401` authentication, `403` ownership/eligibility, `404` non-disclosing not found, `409` state/idempotency conflict, `429` rate limited, `500` internal error, `503` dependency unavailable.

### Pagination

- Identity, Admin, Market Data, and Portfolio use 1-based `page`/`pageSize`.
- Trading lists use `cursor` and `limit` (default `25`, maximum `100`) and return:

```json
{ "items": [], "page": { "nextCursor": null, "hasMore": false, "limit": 25 } }
```

## 2. Identity Service

### 2.1 Authentication

| ID | Operation | Method | Endpoint | Access | Success |
|---|---|---|---|---|---|
| ID-AUTH-001 | Register | POST | `/api/v1/identity/auth/register` | Public, rate limited | `201` |
| ID-AUTH-001-POLICY | Read registration policy | GET | `/api/v1/identity/auth/registration-policy` | Public | `200` |
| ID-AUTH-001-STATUS | Resolve registration outcome | GET | `/api/v1/identity/auth/registration-status` | Public | `200` |
| ID-AUTH-002 | Login | POST | `/api/v1/identity/auth/login` | Public, rate limited | `200` |
| ID-AUTH-003 | Refresh access token | POST | `/api/v1/identity/auth/refresh` | Protected refresh cookie | `200` |
| ID-AUTH-004 | Logout/revoke session | POST | `/api/v1/identity/auth/logout` | Current session | `204` |
| ID-ME-001 | Read authoritative current user | GET | `/api/v1/identity/me` | `INVESTOR`, `ADMIN`, or `REVIEWER` bearer | `200` |

### 2.1.1 Internal Eligibility Read

| ID | Operation | Method | Endpoint | Access | Success |
|---|---|---|---|---|---|
| ID-ME-001-INTERNAL | Read current subject eligibility | GET | `/internal/v1/identity/users/{userId}/eligibility` | Authenticated internal `trading-service` caller | `200` |

This route is the approved Identity-to-Trading internal read path. It is not a
public or browser-accessible endpoint and uses the approved internal
service-authentication contract. Its response uses the approved Identity
Current User / Eligibility shape with fields `userId`, `role`, `accountStatus`,
`kycStatus`, `tradingEligible`, and `reviewRequired`, as documented in the
Identity Service contract. Eligibility requires `role=INVESTOR`,
`accountStatus=ACTIVE`, `kycStatus=APPROVED`, and `tradingEligible=true`;
`reviewRequired` is non-authoritative. Identity reads preserve
`X-Correlation-Id`, use configured connect/read timeouts, permit at most one
retry for retryable transport failures, and map untrusted or producer `5xx`
results to retryable dependency-unavailable handling. The Identity status
values are documented in the Identity Service contract.

Register request:

```json
{
  "email": "investor@example.com",
  "mobile": "+919876543210",
  "password": "<password>",
  "fullName": "Asha Rao",
  "consents": [
    { "consentType": "TERMS_OF_SERVICE", "documentVersion": "2026-08" },
    { "consentType": "PRIVACY_NOTICE", "documentVersion": "2026-08" }
  ]
}
```

Register response (`201 Created`):

```json
{
  "userId": "uuid",
  "role": "INVESTOR",
  "accountStatus": "ACTIVE",
  "kycStatus": "NOT_SUBMITTED"
}
```

The registration receipt contains no password material, access/refresh token,
or raw consent payload. Duplicate normalized email/mobile values return
`409 DUPLICATE_REGISTRATION`; invalid input or consent returns
`400 VALIDATION_ERROR`.

The registration form must read the current consent versions from the policy
endpoint before submitting. If registration is uncertain or unavailable, the
status endpoint is the authoritative recovery check and returns only
`ALREADY_REGISTERED` or `NOT_REGISTERED`; clients must not blindly resubmit.

Login request:

```json
{ "identifier": "investor@example.com", "password": "<password>" }
```

Login/refresh response:

```json
{
  "accessToken": "<short-lived-token>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": { "userId": "uuid", "role": "INVESTOR", "status": "ACTIVE" }
}
```

The refresh token is never returned in JSON. Invalid login must not disclose whether an identifier exists.

Refresh is a strict one-time, row-locked rotation. The successor preserves the
family's original absolute expiry. Reusing a predecessor revokes only that
family and commits mandatory replay audit evidence before generic
`401 SESSION_INVALID`; persistence, signing, or required-audit uncertainty rolls
back and returns `503 AUTHENTICATION_UNAVAILABLE`. The endpoint accepts no body,
uses the protected cookie only, replaces or expires it as appropriate, and is
no-store. Existing login and registration shapes remain unchanged.

`GET /api/v1/identity/me` re-reads the verified subject's current Identity
account and returns all six fields: `userId`, `role`, `accountStatus`,
`kycStatus`, `tradingEligible`, and `reviewRequired`. Investor eligibility is
derived from current KYC; `ADMIN` and `REVIEWER` receive null investor-only
fields. Missing account is `401`, an existing denied account is `403`, and
unsupported/unavailable identity state is `503`. It does not rotate or extend
the session and never sets a cookie.

Exact metrics are `identity.session.refresh` and
`identity.current_user.read`, with only the bounded outcome/reason values in the
Identity service contract. Refresh lineage and audit/correlation evidence are
append-only; this feature introduces no automated purge while lifecycle policy
approval remains pending.

### 2.2 Investor KYC

| ID | Operation | Method | Endpoint | Owner | Success |
|---|---|---|---|---|---|
| ID-KYC-001 | Verify PAN and DOB | POST | `/api/v1/identity/kyc/pan/verify` | Identity | `200` |
| ID-KYC-002 | Get verified personal details | GET | `/api/v1/identity/kyc/personal-details` | Identity | `200` |
| PF-KYC-001 | Get linked bank account | GET | `/api/v1/portfolio/bank-accounts/linked` | Portfolio | `200` |
| PF-KYC-002 | Select linked bank | POST | `/api/v1/portfolio/bank-accounts/{bankAccountId}/select` | Portfolio | `200` |
| PF-KYC-003 | Add/select manual bank | POST | `/api/v1/portfolio/bank-accounts/manual` | Portfolio | `201` |
| ID-KYC-003 | Get application review | GET | `/api/v1/identity/kyc/application-review` | Identity | `200` |
| ID-KYC-004 | Submit KYC application | POST | `/api/v1/identity/kyc/application/submit` | Identity | `202` |

PAN verification request:

```json
{ "panNumber": "ABCDE1234F", "dateOfBirth": "1998-06-12" }
```

PAN verification response:

```json
{
  "kycSubmissionId": "uuid",
  "panVerificationStatus": "VERIFIED",
  "fullName": "Rahul Sharma",
  "nextStep": "PERSONAL_DETAILS"
}
```

Manual bank request:

```json
{ "accountNumber": "123456789012", "ifscCode": "AXIS0001234", "bankName": "Axis Bank" }
```

KYC submission must be idempotent by workflow state. Full PAN, Aadhaar, bank account, face data, OTP, and e-sign payloads must not appear in review responses.

### 2.3 Admin KYC

| ID | Operation | Method | Endpoint | Access | Success |
|---|---|---|---|---|---|
| ADM-KYC-001 | List submissions and counts | GET | `/api/v1/admin/kyc/submissions` | Admin/Reviewer | `200` |
| ADM-KYC-002 | Get review-safe application | GET | `/api/v1/admin/kyc/submissions/{kycSubmissionId}` | Admin/Reviewer | `200` |
| ADM-KYC-003 | Approve | POST | `/api/v1/admin/kyc/submissions/{kycSubmissionId}/approve` | Approval permission | `200` |
| ADM-KYC-004 | Reject | POST | `/api/v1/admin/kyc/submissions/{kycSubmissionId}/reject` | Rejection permission | `200` |

Approve request:

```json
{ "decision": "APPROVED" }
```

Reject request:

```json
{
  "decision": "REJECTED",
  "reasonCode": "INFORMATION_MISMATCH",
  "reason": "Information does not match submitted documents"
}
```

Valid rejection codes: `INFORMATION_MISMATCH`, `IDENTITY_VERIFICATION_FAILED`, `FACE_VERIFICATION_FAILED`, `ESIGN_VERIFICATION_FAILED`, `DOCUMENT_VERIFICATION_FAILED`, `OTHER`. A decision is allowed only from `PENDING_REVIEW`; write the review and submission transition atomically. Reviewer identity comes from the token.

## 3. Market Data Service

| ID | Operation | Method | Endpoint | Access |
|---|---|---|---|---|
| MD-001 | Get indices | GET | `/api/v1/market/indices` | Public |
| MD-002 | Get overview rankings | GET | `/api/v1/market/overview` | Public |
| MD-003 | Search/filter stocks | GET | `/api/v1/market/stocks` | Public |
| MD-004 | Get stock identity | GET | `/api/v1/market/stocks/{symbol}` | Public |
| MD-005 | Get current quote/OHLCV | GET | `/api/v1/market/quotes/{symbol}` | Public |
| MD-006 | Get chart history | GET | `/api/v1/market/history/{symbol}` | Public |
| MD-007 | Get technical indicators | GET | `/api/v1/market/indicators/{symbol}` | Public |
| MD-008 | Stream multiplexed updates | WebSocket | `/api/v1/market/stream` | Market policy |
| MD-009 | Get top gainers | GET | `/api/v1/market/top-gainers` | Public |
| MD-010 | Get top losers | GET | `/api/v1/market/top-losers` | Public |

### 3.1 Internal Trading Eligibility Read

| ID | Operation | Method | Endpoint | Access | Success |
|---|---|---|---|---|---|
| MD-TRADING-ELIGIBILITY-001 | Read stock eligibility | GET | `/internal/v1/market/stocks/{stockId}/eligibility` | Authenticated internal `trading-service` caller | `200` |

This is the approved Market Data-to-Trading internal read path. It is not a
public or browser-accessible endpoint. The response fields are `stockId`,
`exists`, `active`, `supported`, `tradable`, and `freshness`. The four boolean
eligibility fields must all be `true`; `freshness` accepts `LIVE` or `DELAYED`
and rejects `STALE` or `UNAVAILABLE`. Reads preserve `X-Correlation-Id`, use
configured connect/read timeouts, permit at most one retry for retryable
transport failures, and map timeout, connection failure, malformed response,
mismatched ID, stale/unavailable response, and producer `5xx` to retryable
dependency-unavailable handling.

Canonical search uses `/market/stocks` with `q`, `exchange`, `sector`, `marketCap`, `priceRange`, `sort`, `page`, and `pageSize`.

Quote response essentials:

```json
{
  "stockId": "uuid",
  "symbol": "RELIANCE",
  "exchange": "NSE",
  "currency": "INR",
  "lastPrice": 2956.40,
  "changeAmount": 61.10,
  "changePercent": 2.11,
  "open": 2912.00,
  "high": 2961.75,
  "low": 2904.25,
  "previousClose": 2895.30,
  "volume": 1680000,
  "marketStatus": "OPEN",
  "providerTimestampUtc": "2026-08-27T06:48:34Z",
  "freshness": "LIVE"
}
```

History ranges: `1D`, `5D`, `1M`, `1Y`, `5Y` only. The provider mappings are `1D` →
`1d / 5m`, `5D` → `5d / 5m`, `1M` → `1mo / 1d`, `1Y` → `1y / 1d`, and `5Y` →
`5y / 1wk`. The public Gateway WebSocket emits `market-data.price.updated` for
browser/display use only. It is created by visible-stock views and cannot trigger
orders or control Trading monitoring.

Trading separately registers and removes authenticated execution subscriptions for
stocks with active stop-loss or auto-sell rules. Market Data uses the shared provider
WebSocket connection and sends normalized low-latency
`market-data.realtime-price.updated` events to Trading independently of browser
subscriptions; those subscriptions continue when no user is viewing the stock.
Redis stores the latest normalized quote snapshot for initial synchronization and
recovery, but is not the sole live-delivery mechanism or durable event delivery.

The five-minute flow remains separate: Provider REST fetches completed candles,
Market Data persists finalized candles in PostgreSQL, then writes
`MARKET_5M_CANDLE_CLOSED` to `MARKET_PRICE_OUTBOX`. This outbox event is not suitable
for tick-sensitive stop-loss or auto-sell execution, and WebSocket ticks are not
written individually to PostgreSQL. The internal execution transport is an authenticated
WebSocket with one long-lived connection per Trading service instance, controlled by
Trading subscription lifecycle messages and supported by Redis snapshot synchronization,
sequence tracking, and recovery handling.

Market Data may use Redis for latest quotes, active display candles, normalized history
responses, top-gainer/top-loser rankings, market-overview results, and bounded request
coordination. Redis is rebuildable and is not the durable source; PostgreSQL remains the
durable Market Data source of truth. Future stock-master admin commands are reserved
under `/api/v1/admin/market/stocks/**`, owned by Market Data, administrator-authorized
through Identity, and audited; the endpoints are deferred.

## 4. Trading Service

`api.json` is authoritative for this section.

### 4.1 Rules

- Delivery-only; omit `productType`. Intraday and MTF must not be shown or accepted.
- SIPs support active `STOCK` instruments only.
- `MARKET` uses the latest indicative price; `LIMIT` requires `limitPrice`.
- `stockId` is canonical across watchlists, orders, holdings, SIPs, and streams.
- Filled quantity and average execution price are projections from order fills.
- Trading lists use cursor pagination.

### 4.2 Watchlists

| ID | Operation | Method | Endpoint | Success |
|---|---|---|---|---|
| WL-001 | List owned watchlists | GET | `/api/v1/trading/watchlists` | `200` |
| WL-002 | Create watchlist | POST | `/api/v1/trading/watchlists` | `201` |
| WL-003 | Get enriched items | GET | `/api/v1/trading/watchlists/{watchlistId}/items` | `200` |
| WL-004 | Add stock | POST | `/api/v1/trading/watchlists/{watchlistId}/items` | `201` |
| WL-005 | Remove stock | DELETE | `/api/v1/trading/watchlists/{watchlistId}/items/{stockId}` | `204` |

Create-watchlist request:

```json
{ "name": "Green Energy" }
```

Add-stock request:

```json
{ "stockId": "uuid" }
```

Item list filters: `segment=ALL|GAINERS|LOSERS|MOST_ACTIVE`, `q`, `market`, `sort`, `cursor`, `limit`. Items include `watchlistItemId`, stock identity, currency, quote fields, optional `marketCap`, sparkline, provider timestamp, and freshness. `marketCap` remains nullable until a fundamentals read model exists. Create/add returns `409` for duplicates or configured limits.

### 4.3 Orders

| ID | Operation | Method | Endpoint | Success |
|---|---|---|---|---|
| OR-001 | Preview order | POST | `/api/v1/trading/orders/preview` | `200` |
| OR-002 | Submit confirmed order | POST | `/api/v1/trading/orders` | `201` |
| OR-003 | List orders + summary | GET | `/api/v1/trading/orders` | `200` |
| OR-004 | Get order detail | GET | `/api/v1/trading/orders/{orderId}` | `200` |
| OR-005 | Cancel eligible order | POST | `/api/v1/trading/orders/{orderId}/cancel` | `202` |

Preview and submit input:

```json
{
  "stockId": "uuid",
  "side": "BUY",
  "orderType": "MARKET",
  "quantity": 50,
  "limitPrice": null
}
```

Preview response:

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

Submit requires `Idempotency-Key` and returns `orderId`, echoed order identity, `status`, rejection reason, and placed/executed timestamps.

Statuses: `PENDING`, `PARTIALLY_FILLED`, `EXECUTED`, `REJECTED`, `CANCEL_PENDING`, `CANCELLED`. List filters: `status`, `q`, `sort`, `cursor`, `limit`. List response contains unfiltered summary counts and row-level fills, average price, total, timestamps, status, rejection reason, and `canCancel`.

Detail additionally returns fills, chronological status history, charges, reservation reference, and `settlementStatus=NOT_APPLICABLE|PENDING|SETTLED|FAILED`.

Cancel request (`Idempotency-Key` required):

```json
{ "reason": "USER_REQUEST" }
```

Important conflicts: `MARKET_CLOSED`, `INSUFFICIENT_FUNDS`, `INSUFFICIENT_HOLDINGS`, `INSTRUMENT_NOT_TRADABLE`, `MARKET_STATE_CHANGED`, `ORDER_NOT_CANCELLABLE`, `IDEMPOTENCY_CONFLICT`.

### 4.4 Stock SIPs

| ID | Operation | Method | Endpoint | Success |
|---|---|---|---|---|
| SIP-001 | List plans + summary | GET | `/api/v1/trading/automations/sips` | `200` |
| SIP-002 | Get plan + executions | GET | `/api/v1/trading/automations/sips/{sipId}` | `200` |
| SIP-003 | Create plan | POST | `/api/v1/trading/automations/sips` | `201` |
| SIP-004 | Pause/resume | PUT | `/api/v1/trading/automations/sips/{sipId}/status` | `200` |

Create-SIP request (`Idempotency-Key` required):

```json
{
  "stockId": "uuid",
  "amount": 5000.00,
  "quantity": null,
  "frequency": "MONTHLY",
  "nextRunDate": "2026-09-15"
}
```

Exactly one of `amount` or `quantity` must be positive. Creation requires active account and approved KYC. List/detail returns stock identity, amount/quantity, currency, frequency, next run, status, total invested, latest outcome/failure, allowed actions, and paginated executions. Filters: `ALL`, `ACTIVE`, `PAUSED`, `COMPLETED`.

Pause/resume request (`Idempotency-Key` required):

```json
{ "status": "PAUSED", "reason": "USER_REQUEST" }
```

Approved KYC is required to resume. Conflicts: `SIP_ALREADY_EXISTS`, `STOCK_NOT_SIP_ELIGIBLE`, `INVALID_SIP_TRANSITION`, `EXECUTION_IN_PROGRESS`, `IDEMPOTENCY_CONFLICT`.

## 5. Portfolio Service

### 5.1 Public endpoints

| Area | Method | Endpoint | Purpose |
|---|---|---|---|
| Overview | GET | `/api/v1/portfolio` | Portfolio totals/P&L |
| Overview | GET | `/api/v1/portfolio/allocation` | Allocation |
| Overview | GET | `/api/v1/portfolio/performance` | Performance history |
| Holdings | GET | `/api/v1/portfolio/holdings` | Positions and valuations |
| Holdings | GET | `/api/v1/portfolio/holdings/{holdingId}` | Holding detail |
| Wallet | GET | `/api/v1/portfolio/wallet` | Available/locked/unsettled/total balances |
| Transactions | GET | `/api/v1/portfolio/wallet/transactions` | Transaction list |
| Transactions | GET | `/api/v1/portfolio/wallet/transactions/{transactionId}` | Transaction detail |
| Transactions | GET | `/api/v1/portfolio/wallet/transactions/export` | Export |
| Funding | POST | `/api/v1/portfolio/wallet/funding-requests` | Create simulated funding |
| Funding | GET | `/api/v1/portfolio/wallet/funding-requests/{fundingRequestId}` | Funding status |
| Funding | GET | `/api/v1/portfolio/wallet/funding-requests/{fundingRequestId}/payment-instructions` | Instructions |
| Funding | POST | `/api/v1/portfolio/wallet/funding-requests/{fundingRequestId}/confirm` | Simulation confirmation |
| Withdrawal | POST | `/api/v1/portfolio/wallet/withdrawal-requests` | Create withdrawal |
| Withdrawal | GET | `/api/v1/portfolio/wallet/withdrawal-requests/{withdrawalId}` | Withdrawal status |
| Withdrawal | POST | `/api/v1/portfolio/wallet/withdrawal-requests/{withdrawalId}/cancel` | Cancel pending withdrawal |
| Banks | GET/POST | `/api/v1/portfolio/bank-accounts` | List/add banks |
| Banks | GET/DELETE | `/api/v1/portfolio/bank-accounts/{bankAccountId}` | Detail/remove bank |
| Banks | PUT | `/api/v1/portfolio/bank-accounts/{bankAccountId}/primary` | Set primary |
| OTP | POST | `/api/v1/portfolio/otp-challenges` | Create challenge |
| OTP | POST | `/api/v1/portfolio/otp-challenges/{challengeId}/verify` | Verify/action token |
| OTP | POST | `/api/v1/portfolio/otp-challenges/{challengeId}/resend` | Resend with cooldown |
| P&L | GET | `/api/v1/portfolio/pnl/realized/summary` | Realized summary |
| P&L | GET | `/api/v1/portfolio/pnl/realized/holdings` | Realized by holding |
| P&L | GET | `/api/v1/portfolio/pnl/realized/export` | Realized export |
| P&L | GET | `/api/v1/portfolio/pnl/unrealized` | Unrealized values |
| P&L | GET | `/api/v1/portfolio/pnl/statement` | Statement |
| P&L | GET | `/api/v1/portfolio/pnl/statement/export` | Statement export |
| Settlement | GET | `/api/v1/portfolio/settlements/{settlementId}` | Settlement detail |
| Ledger | GET | `/api/v1/portfolio/wallet/ledger` | Immutable ledger |
| Ledger | GET | `/api/v1/portfolio/wallet/ledger/references/{referenceType}/{referenceId}` | Trace references |

Canonical wallet response:

```json
{
  "walletId": "uuid",
  "currency": "INR",
  "availableBalance": 46678.90,
  "lockedBalance": 10600.00,
  "unsettledProceeds": 2250.00,
  "totalWalletValue": 57278.90,
  "status": "HEALTHY",
  "updatedAtUtc": "2026-08-27T06:48:35Z"
}
```

### 5.2 Invariants

- Available balance cannot become negative; locked funds/shares cannot be reused.
- Pending buys lock cash; pending sells lock eligible shares.
- Cancels/rejections release reservations without final holding/settled-cash effects.
- Executions, funding, withdrawals, releases, and settlements update the immutable ledger exactly once.
- Sell proceeds remain unsettled until the settlement worker makes them available.
- OTP challenges are short-lived, single-use, attempt-limited, and action-bound.
- Bank responses are masked; exports contain only authenticated-user safe fields.
- Price-dependent values carry valuation timestamp/freshness; unavailable values are null.

### 5.3 Internal Trading/Portfolio endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/internal/v1/portfolio/reservations/cash` | Reserve buy funds |
| POST | `/internal/v1/portfolio/reservations/holdings` | Reserve sell shares |
| GET | `/internal/v1/portfolio/reservations/{reservationId}` | Read state |
| POST | `/internal/v1/portfolio/reservations/{reservationId}/commit` | Apply execution once |
| POST | `/internal/v1/portfolio/reservations/{reservationId}/release` | Release after cancel/reject/failure |
| POST | `/internal/v1/portfolio/reservations/{reservationId}/reconcile` | Audited repair |
| GET | `/internal/v1/portfolio/settlements/eligible` | Find eligible settlements |
| POST | `/internal/v1/portfolio/settlements/{settlementId}/settle` | Settle once |
| POST | `/internal/v1/portfolio/settlements/{settlementId}/reconcile` | Reconcile mismatch |
| POST | `/internal/v1/portfolio/wallet/funding-requests/{fundingRequestId}/fail` | Record simulated funding failure |
| POST | `/internal/v1/portfolio/wallet/withdrawal-requests/{withdrawalId}/outcome` | Consume or restore withdrawal lock |

## 6. Supporting Notification Contract

Required by `api.json`, but a standalone Notification source was not supplied:

| ID | Method | Endpoint | Purpose |
|---|---|---|---|
| NT-001 | POST | `/api/v1/notifications/ws-ticket` | Create short-lived single-use socket ticket |
| NT-002 | WebSocket | `/api/v1/notifications/ws?ticket={singleUseTicket}` | Stream user-owned order/SIP updates |

Until approved, order/SIP screens must support bounded polling. Notification payloads contain safe resource IDs/statuses only.

## 7. Dependencies and Order Flow

| Consumer | Dependency | Required behavior |
|---|---|---|
| Protected APIs | Identity/Gateway | Authenticate subject, role, account and KYC state |
| Investor KYC | Portfolio | Linked/manual bank workflow with masked responses |
| Admin KYC | Identity persistence | Atomic, concurrency-safe decision |
| Market Data | Yahoo adapter/read model | Normalize, cache, rate-limit, timestamp and classify freshness |
| Trading | Market Data | Validate stock, market state and indicative price |
| Trading | Portfolio internal API | Reserve/commit/release cash or holdings idempotently |
| Trading UI | Notification or polling | Refresh terminal order/SIP states |
| Portfolio | Trading fills | Apply quantity/price/charges exactly once |
| Portfolio | Market Data | Value holdings and P&L with freshness |
| Portfolio | Settlement worker | Make proceeds available exactly once |

Order flow: read market/wallet data → preview → explicit confirmation → submit with new idempotency key → reserve cash/shares → execute/reject/cancel → commit/release exactly once → update Portfolio ledger/holdings/P&L/settlement → notify or poll.

## 8. Open Decisions and Gaps

| ID | Issue | Required action |
|---|---|---|
| D-01 | `api.json` uses `/market/stocks/search`; Market Data owns `/market/stocks?q=` | Use owner route `/market/stocks`; update Trading integration |
| D-03 | Portfolio v1 is INR-only; `api.json` allows native currencies with FX-converted totals | Choose INR-only v1 or add an auditable FX snapshot/provider model |
| D-04 | SIP create/status and order cancel lack general idempotency persistence | Add generic operation-idempotency storage before implementation |
| D-05 | SIP plan lacks version/update history | Add version/history or transactional checks with auditable events |
| D-06 | Market cap, indices, and some derived fields are absent from the ERD | Keep nullable/unavailable until provider/read model approval |
| D-07 | Notification endpoints lack a service-owned contract | Approve Notification contract or use bounded polling |
| D-09 | KYC bank commands overlap normal Portfolio bank CRUD | Retain only as onboarding workflow commands over canonical resources |
| D-10 | Admin face/e-sign statuses lack a real investor verification workflow | Keep nullable/hidden until auditable persistence exists |

## 9. Release Gate

1. Service owners accept Trading endpoints and resolve or defer `D-01` through `D-05` and `D-07` with an explicit fallback.
2. Frontend removes mutual-fund SIP content and Intraday/MTF controls.
3. Integration tests prove idempotent submit/cancel/SIP and reserve/commit/release behavior.
4. Privacy tests prove no cross-user access or sensitive values in responses/logs.
