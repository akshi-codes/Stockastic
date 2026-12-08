# Trading Service Contract

Status: Approved  
Version: v1  
Owner: Trading Service  
Owned schema: `trading`

## Ownership

Trading owns watchlists, order intent, order review, submitted order state, order execution workers, cancellation state, price alerts, auto-sell rules, SIP plans, SIP execution attempts, and trading audit facts.

Trading must not own wallet balances, holdings, ledger entries, settlements, stock master data, user credentials, KYC decisions, or notification inbox records.

## Common Trading Rules

1. Delivery-only trading. `productType`, Intraday, and MTF are excluded from v1 UI and API commands.
2. Trading writes require an `ACTIVE` account and `APPROVED` KYC.
3. `stockId` is canonical across watchlists, orders, holdings, SIPs, alerts, and streams.
4. `MARKET` uses the latest indicative price. `LIMIT` requires `limitPrice`.
5. Filled quantity and average execution price are projections from order fills.
6. Trading lists use cursor pagination with default `limit=25` and maximum `100`.

## Watchlist Endpoints

| ID | Method | Endpoint | Success | Rule |
| --- | --- | --- | --- | --- |
| WL-001 | GET | `/api/v1/trading/watchlists` | `200` | List owned watchlists |
| WL-002 | POST | `/api/v1/trading/watchlists` | `201` | Create owned watchlist; duplicate/limit returns `409` |
| WL-003 | GET | `/api/v1/trading/watchlists/{watchlistId}/items` | `200` | Enriched with Market Data quote fields |
| WL-004 | POST | `/api/v1/trading/watchlists/{watchlistId}/items` | `201` | Add supported stock; duplicate/limit returns `409` |
| WL-005 | DELETE | `/api/v1/trading/watchlists/{watchlistId}/items/{stockId}` | `204` | Remove owned item |

## Order Endpoints

| ID | Method | Endpoint | Success | Idempotency |
| --- | --- | --- | --- | --- |
| OR-001 | POST | `/api/v1/trading/orders/preview` | `200` | No side effect; no idempotency key required |
| OR-002 | POST | `/api/v1/trading/orders` | `201` | `Idempotency-Key` required |
| OR-003 | GET | `/api/v1/trading/orders` | `200` | Read-only |
| OR-004 | GET | `/api/v1/trading/orders/{orderId}` | `200` | Read-only |
| OR-005 | POST | `/api/v1/trading/orders/{orderId}/cancel` | `202` | `Idempotency-Key` required |

### Preview and Submit Request

```json
{
  "stockId": "uuid",
  "side": "BUY",
  "orderType": "MARKET",
  "quantity": 50,
  "limitPrice": null
}
```

### Preview Response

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

Order statuses: `PENDING`, `PARTIALLY_FILLED`, `EXECUTED`, `REJECTED`, `CANCEL_PENDING`, `CANCELLED`. Settlement status values: `NOT_APPLICABLE`, `PENDING`, `SETTLED`, `FAILED`.

Cancel request:

```json
{ "reason": "USER_REQUEST" }
```

Important conflicts: `MARKET_CLOSED`, `INSUFFICIENT_FUNDS`, `INSUFFICIENT_HOLDINGS`, `INSTRUMENT_NOT_TRADABLE`, `MARKET_STATE_CHANGED`, `ORDER_NOT_CANCELLABLE`, `IDEMPOTENCY_CONFLICT`.

## SIP Endpoints

| ID | Method | Endpoint | Success | Idempotency |
| --- | --- | --- | --- | --- |
| SIP-001 | GET | `/api/v1/trading/automations/sips` | `200` | Read-only |
| SIP-002 | GET | `/api/v1/trading/automations/sips/{sipId}` | `200` | Read-only |
| SIP-003 | POST | `/api/v1/trading/automations/sips` | `201` | `Idempotency-Key` required |
| SIP-004 | PUT | `/api/v1/trading/automations/sips/{sipId}/status` | `200` | `Idempotency-Key` required |

Create request:

```json
{
  "stockId": "uuid",
  "amount": 5000.00,
  "quantity": null,
  "frequency": "MONTHLY",
  "nextRunDate": "2026-09-15"
}
```

Exactly one of `amount` or `quantity` must be positive. Filters: `ALL`, `ACTIVE`, `PAUSED`, `COMPLETED`. Resume requires approved KYC.

## Alert and Auto-Sell Contract

| Area | Required Contract |
| --- | --- |
| Price alerts | Create/list/delete valid above/below stock price alerts; trigger once on eligible price update; record observed price/time; deactivate after trigger. |
| Auto-sell rules | Create only for available non-locked holdings; at least one target/stop-loss trigger; execution submits through normal sell order path; success deactivates one-time rule. |
| Automation execution | Uses idempotency per rule/trigger and cannot bypass Portfolio reservation protocol. |

## Real-Time Execution Price Contract

Trading controls execution monitoring subscriptions. When an active stop-loss or
auto-sell rule requires monitoring, Trading registers the stock/provider symbol with
Market Data through an authenticated internal contract. When no active rule requires
monitoring, Trading removes that execution subscription. Registration and removal are
independent of browser viewers and browser display WebSockets.

Market Data uses the shared provider WebSocket connection and sends normalized,
authenticated low-latency updates using `market-data.realtime-price.updated`. Trading
owns subscription lifecycle, stop-loss/auto-sell evaluation, order creation, and
duplicate-trigger prevention. The public `market-data.price.updated` browser event is
display-only and must never control this monitoring path.

On registration and after reconnect/recovery, Trading uses the latest Redis/provider
quote snapshot for initial synchronization and gap recovery. Redis is a rebuildable
cache/coordination aid, not the sole live-delivery mechanism or durable event source.
Trading must handle stale feeds, provider disconnects, missing or out-of-order price
gaps, slippage, and idempotent/concurrent retries according to its fail-safe rule
policy. The transport is an authenticated internal WebSocket with one long-lived
connection per Trading service instance. Trading owns subscribe/unsubscribe lifecycle
messages, sequence tracking, snapshot reconciliation, reconnect/resubscribe, gap
recovery, stale-feed handling, rule evaluation, order creation, and duplicate-trigger
prevention.

## Cross-Service Dependencies

| Dependency | Required Behavior |
| --- | --- |
| Identity | Authenticate subject, role, account status, and KYC/trading eligibility. |
| Market Data | Validate stock, market session, indicative price, SIP eligibility, and price-trigger updates. |
| Portfolio | Reserve, commit, release, and reconcile cash/holdings using operation-scoped idempotency keys and correlation IDs. |
| Notification | Receive safe order, SIP, alert, and automation notification events. |

## Events

| Event Type | Producer | Consumer | Payload Minimum |
| --- | --- | --- | --- |
| `trading.order.submitted` | Trading | Notification | `userId`, `orderId`, side, status, submittedAtUtc |
| `trading.order.executed` | Trading | Portfolio, Notification | `orderId`, fills, average price, charges, execution ID, correlation ID |
| `trading.order.cancelled` | Trading | Portfolio, Notification | `orderId`, reservation ID, reason, cancelledAtUtc |
| `trading.order.rejected` | Trading | Portfolio, Notification | `orderId`, rejection code, rejectedAtUtc |
| `trading.alert.triggered` | Trading | Notification | `userId`, `alertId`, `stockId`, observed price/time |
| `trading.sip.execution-recorded` | Trading | Notification | `userId`, `sipId`, execution ID, order ID where created, status |

## Verification

- Order preview has no side effects.
- Submit/cancel/SIP status idempotency tests.
- Market session, KYC, account status, stock tradability, funds, and holdings validation tests.
- Reservation integration tests for reserve/commit/release/reconcile failure paths.
- Concurrency tests for duplicate execution, alert trigger, auto-sell trigger, and SIP execution.
- Execution-subscription registration/removal tests prove active-rule monitoring
  continues without browser viewers and stops when no active rule remains.
- Authenticated `market-data.realtime-price.updated` tests cover snapshot
  synchronization, stale/disconnected feeds, gaps, slippage, and duplicate-trigger
  prevention; browser display events are not accepted as the execution contract.
- Contract tests for Trading public endpoints and Portfolio internal client calls.
