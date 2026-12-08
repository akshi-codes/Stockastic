# Portfolio Service Contract

Status: Approved  
Version: v1  
Owner: Portfolio Service  
Owned schema: `portfolio`

## PLAT-006 API conventions

- Public routes use explicit request/response DTOs; JPA entities are never serialized as API contracts.
- JSON property names are camelCase. Unknown request properties are rejected with `MALFORMED_REQUEST`.
- Monetary values use decimal-safe JSON numbers and timestamps use UTC ISO-8601 strings.
- Every response echoes `X-Correlation-Id`; the service generates one when the Gateway does not provide it.
- Validation failures use `VALIDATION_ERROR` and include field-level errors where available.
- Mutating internal endpoints require `X-Idempotency-Key` and authenticated service identity.

## Ownership

Portfolio owns wallet balances, linked bank accounts, OTP/action challenges, funding and withdrawal requests, cash and holding reservations, holdings, average cost, realized/unrealized P&L, immutable ledger records, settlement state, reconciliation, and portfolio-owned report projections.

Portfolio is the only writer of funds, holdings, reservations, settlements, and ledger records. It must not own order intent/status, stock master records, user credentials, KYC decisions, notification inboxes, or AI action execution.

## Public REST Endpoints

| Area | Method | Endpoint | Purpose |
| --- | --- | --- | --- |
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

## Canonical Wallet Response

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

## Internal Trading/Portfolio REST Endpoints

All endpoints require service identity, correlation ID, and idempotency for mutations.

| Method | Endpoint | Purpose | Idempotency Scope |
| --- | --- | --- | --- |
| POST | `/internal/v1/portfolio/reservations/cash` | Reserve buy funds | order ID + reserve operation |
| POST | `/internal/v1/portfolio/reservations/holdings` | Reserve sell shares | order ID + reserve operation |
| GET | `/internal/v1/portfolio/reservations/{reservationId}` | Read reservation state | Read-only |
| POST | `/internal/v1/portfolio/reservations/{reservationId}/commit` | Apply execution once | reservation ID + execution ID |
| POST | `/internal/v1/portfolio/reservations/{reservationId}/release` | Release after cancel/reject/failure | reservation ID + release reason |
| POST | `/internal/v1/portfolio/reservations/{reservationId}/reconcile` | Audited repair | reservation ID + reconcile operation |
| GET | `/internal/v1/portfolio/settlements/eligible` | Find eligible settlements | Read-only |
| POST | `/internal/v1/portfolio/settlements/{settlementId}/settle` | Settle once | settlement ID |
| POST | `/internal/v1/portfolio/settlements/{settlementId}/reconcile` | Reconcile mismatch | settlement ID + reconcile operation |
| POST | `/internal/v1/portfolio/wallet/funding-requests/{fundingRequestId}/fail` | Record simulated funding failure | funding request ID + outcome |
| POST | `/internal/v1/portfolio/wallet/withdrawal-requests/{withdrawalId}/outcome` | Consume or restore withdrawal lock | withdrawal ID + provider outcome |

## Invariants

1. Available cash and available shares never become negative.
2. Locked funds and locked shares cannot be reused.
3. Cancels and rejections release reservations without final holding or settled-cash effects.
4. Executions, funding, withdrawals, releases, and settlements update the ledger exactly once.
5. Sell proceeds remain unsettled until the settlement worker makes them available.
6. OTP challenges are short-lived, single-use, attempt-limited, and action-bound.
7. Bank responses are masked; exports contain only authenticated-user safe fields.
8. Price-dependent values carry valuation timestamp and freshness; unavailable values are `null`.

## Market Data Valuation Reads

Portfolio obtains latest valuation prices from Market Data through authenticated internal
REST reads. Responses include requested stock identifiers, prices, valuation timestamps,
and freshness. Portfolio must not read the Market Data PostgreSQL schema or Redis directly,
and Portfolio does not receive a tick-level internal stream in v1.

## Events

| Event Type | Producer | Consumer | Payload Minimum |
| --- | --- | --- | --- |
| `portfolio.wallet.funded` | Portfolio | Notification | `userId`, `fundingRequestId`, safe amount/currency, status, timestamp |
| `portfolio.wallet.withdrawal-requested` | Portfolio | Notification | `userId`, `withdrawalId`, safe amount/currency, status, timestamp |
| `portfolio.wallet.withdrawal-completed` | Portfolio | Notification | `userId`, `withdrawalId`, status, timestamp |
| `portfolio.reservation.committed` | Portfolio | Trading, Notification | `reservationId`, `orderId`, ledger references, settlement ID where applicable |
| `portfolio.settlement.settled` | Portfolio | Trading, Notification | `settlementId`, `orderId`, ledger ID, settledAtUtc |

## Verification

- Decimal-safe balance and P&L calculation tests.
- Reservation reserve/commit/release/reconcile idempotency tests.
- Ledger exactly-once tests.
- Cross-user bank, wallet, holding, ledger, and report access denial tests.
- OTP expiry, attempt, resend cooldown, and action-token tests.
- Settlement worker restart and duplicate-run tests.
- Contract tests for Trading internal APIs.
