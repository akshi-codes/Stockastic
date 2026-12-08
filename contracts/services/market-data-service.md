# Market Data Service Contract

Status: Approved  
Version: v1  
Owner: Market Data Service  
Owned schema: `market_data`

## Ownership

Market Data owns stock master records, provider adapters, normalized quotes, price history, technical indicators, market rankings, Strong Buy Today scanner results, the shared provider WebSocket connection, browser display delivery, and authenticated Trading execution-price delivery.

Market Data must not own watchlists, orders, alerts, holdings, wallet records, personalized recommendations, or AI-generated advice.

PostgreSQL is the durable source of truth for the Market Data stock master, finalized
five-minute candles, indicator state, outbox records, and audit history. Redis is
rebuildable cache/coordination storage only; it must never replace the `market_data`
schema as the durable source.

## Public REST Endpoints

| ID | Method | Endpoint | Access | Success |
| --- | --- | --- | --- | --- |
| MD-001 | GET | `/api/v1/market/indices` | Public | `200` |
| MD-002 | GET | `/api/v1/market/overview` | Public | `200` |
| MD-003 | GET | `/api/v1/market/stocks` | Public | `200` |
| MD-004 | GET | `/api/v1/market/stocks/{symbol}` | Public | `200` |
| MD-005 | GET | `/api/v1/market/quotes/{symbol}` | Public | `200` |
| MD-006 | GET | `/api/v1/market/history/{symbol}` | Public | `200` |
| MD-007 | GET | `/api/v1/market/indicators/{symbol}` | Public | `200` |
| MD-008 | WebSocket | `/api/v1/market/stream` | Market policy | Price stream |
| MD-009 | GET | `/api/v1/market/top-gainers` | Public | `200` |
| MD-010 | GET | `/api/v1/market/top-losers` | Public | `200` |

Canonical stock search uses `/api/v1/market/stocks` with `q`, `exchange`, `sector`, `marketCap`, `priceRange`, `sort`, `page`, and `pageSize`. `/market/stocks/search` is not canonical for v1 unless an alias is explicitly approved.

## Internal Trading Eligibility Read

| ID | Method | Endpoint | Access | Success |
| --- | --- | --- | --- | --- |
| MD-TRADING-ELIGIBILITY-001 | GET | `/internal/v1/market/stocks/{stockId}/eligibility` | Authenticated internal service (`trading-service`) | `200` |

This read-only route is the approved Market Data-to-Trading stock-eligibility
boundary. Its response fields are `stockId`, `exists`, `active`, `supported`,
`tradable`, and `freshness`. The four eligibility fields are booleans and must
all be `true`; `freshness` accepts `LIVE` or `DELAYED` and rejects `STALE` or
`UNAVAILABLE`. The approved read behavior preserves `X-Correlation-Id`, uses
configured connect/read timeouts, permits at most one retry for retryable
transport failures, and does not retry business rejection or malformed
contracts. Known stock business `4xx` results map safely; timeout, connection
failure, malformed response, mismatched ID, stale/unavailable response, and
producer `5xx` map to retryable dependency-unavailable handling. No `409` is
emitted unless an owning contract defines it.

## Quote Response Minimum

```json
{
  "stockId": "uuid",
  "symbol": "RELIANCE",
  "market": "NSE",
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

`market` is the canonical stock-master exchange (`NSE` or `BSE`) and remains separate from `marketStatus`.

## Freshness and Indicator Contract

| Concern | Rule |
| --- | --- |
| Freshness | `LIVE`, `DELAYED`, `STALE`, or `UNAVAILABLE`, with provider and valuation timestamp where price-dependent. |
| Missing price | Return `null` plus freshness/reason; never substitute `0`. |
| Chart ranges | `1D`, `5D`, `1M`, `1Y`, `5Y` only. |
| Provider mapping | `1D` → `1d / 5m`; `5D` → `5d / 5m`; `1M` → `1mo / 1d`; `1Y` → `1y / 1d`; `5Y` → `5y / 1wk`. |
| Chart presentation | `chartType` may select line or candlestick presentation; it does not change the provider mapping or candle response shape. |
| RSI | 14-period calculation. |
| MACD | 12-period, 26-period, and 9-period signal values over latest 50 eligible closing prices. |
| Scanner verdicts | `STRONG BUY`, `BUY`, `NEUTRAL`, `SELL`, `STRONG SELL`. |
| Strong Buy Today | At most five `STRONG BUY` or `BUY` candidates, ranked by verdict, volume, percentage change, and symbol. |
| Exclusions | Scanner must not use fundamentals, financial statements, valuation ratios, news sentiment, user risk tolerance, portfolio suitability, or personalized advice. |

History requests accept the UI `range` values above. The provider `range` and
`interval` are derived by the Market Data Service from that value; a client must not
select a different provider interval. Normalized history responses use the same OHLC
shape for line and candlestick presentation.

## Live Price Delivery Contracts

Market Data maintains one shared provider WebSocket connection and a provider-symbol
subscription set. Each symbol has separate `displaySubscriberCount` and
`executionSubscriberCount` values. A provider symbol remains subscribed while either
count is non-zero; a browser viewer must never be required to keep an execution
subscription alive.

### Browser display stream

The public Gateway WebSocket is for browser/display use only. It is created when a
user views a stock, supplies live UI updates, and cannot trigger orders or control
Trading monitoring. Its event type is `market-data.price.updated`.

```json
{
  "type": "market-data.price.updated",
  "sequence": 101234,
  "stockId": "uuid",
  "symbol": "RELIANCE",
  "lastPrice": 2956.40,
  "changeAmount": 61.10,
  "changePercent": 2.11,
  "volume": 1680000,
  "providerTimestampUtc": "2026-08-27T06:48:34Z",
  "receivedAtUtc": "2026-08-27T06:48:35Z",
  "freshness": "LIVE"
}
```

### Trading execution stream

Trading creates and removes execution subscriptions for stocks with active stop-loss
or auto-sell rules through an authenticated internal contract. The subscription is
owned by Trading's monitoring lifecycle and continues when no browser is viewing the
stock. Market Data sends normalized low-latency prices to Trading using the event type
`market-data.realtime-price.updated`; this stream is not a browser endpoint and must
not depend on browser WebSocket subscriptions.

Trading receives the latest Redis quote snapshot during initial synchronization and
after recovery/reconnect as a reconciliation aid. Redis is not the only live-delivery
channel and is not durable event delivery. The transport is an authenticated internal
WebSocket with one long-lived connection per Trading service instance. It supports
Trading-owned subscribe/unsubscribe messages, sequence numbers, snapshot
synchronization, reconnect/resubscribe, sequence-gap recovery, and stale-feed handling.

```json
{
  "type": "market-data.realtime-price.updated",
  "eventId": "uuid",
  "sequence": 101234,
  "stockId": "uuid",
  "symbol": "RELIANCE",
  "price": 2956.40,
  "change": 61.10,
  "changePercent": 2.11,
  "providerTimestampUtc": "2026-08-27T06:48:34Z",
  "receivedAtUtc": "2026-08-27T06:48:35Z",
  "freshness": "LIVE"
}
```

The normalized provider tick updates `quote:latest:{stock_id}` and, for display
purposes, `candle:active:{stock_id}:5m`. Market Data validates provider symbols,
normalizes fields, tracks freshness, reconnects with bounded backoff, and resubscribes
to the active union after reconnect. It must not write every WebSocket tick to
PostgreSQL.

The public display stream is read-only; mutations are forbidden.

Clients must support connected, reconnecting, disconnected, stale, and fallback-refresh
states. The only v1 public Market Data WebSocket route is
`/api/v1/market/stream`. A stock-detail page may subscribe to that route with one stock
ID; `/api/v1/market/stocks/{stockId}/stream` is excluded from v1.

The five-minute scheduler processes every active stock independently of either live
subscription type. Provider-side connections and symbol subscriptions are shared;
browser display subscribers and Trading execution subscribers are counted separately.
The provider WebSocket is not a PostgreSQL write path for every tick.

## Redis Responsibilities

Redis is a temporary, high-speed layer with explicit expiration and rebuild behavior.
The following responsibilities are approved:

| Responsibility | Use | Durable/recovery source |
| --- | --- | --- |
| Latest quotes | Low-latency selected-stock quote reads and normalized provider tick state | Provider REST plus finalized Market Data state |
| Active display candles | The currently forming selected-stock 5-minute candle for display only | Provider-finalized 5-minute candle persisted in PostgreSQL |
| History cache | Normalized history responses keyed as `history:{stock_id}:{range}:{interval}` | PostgreSQL current-day candles or provider REST history |
| Top-gainer/top-loser rankings | Precomputed latest completed 5-minute rankings | Finalized PostgreSQL candles and previous-close reference |
| Market overview cache | Scheduler-produced indices, breadth, rankings, and market status aggregation | PostgreSQL/provider inputs and exchange-calendar logic |
| Request coordination | Bounded in-flight request deduplication, shared rate-limit coordination, and provider recovery coordination where appropriate | Re-run/rebuild from service state; coordination loss must fail safe |

Redis entries must carry TTL/freshness semantics. A cache miss or Redis outage must
degrade to a bounded PostgreSQL/provider/rebuild path and must not cause an unbounded
provider request burst.

## Deferred Stock-Master Administration Route

The future stock-master command surface is reserved as:

`/api/v1/admin/market/stocks/**`

The Market Data Service owns the stock-master records and the future command contract.
The API Gateway remains the only public HTTP entry point. Identity supplies the
administrator authorization decision; every stock-master mutation must be audited in
the Market Data-owned audit history. The route is reserved for planning and contract
compatibility only; no admin endpoint is implemented in the current scope.

## WebSocket Implementation Decision

The Market Data Service will use Spring MVC with native WebSocket support for the
browser display stream and authenticated Trading execution stream. This is the approved
choice for the current scaffold and keeps the existing blocking JPA/persistence model
consistent. Trading is the only v1 downstream service requiring the authenticated
low-latency execution stream. Portfolio uses authenticated internal REST valuation reads
and does not receive a tick-level stream in v1. The internal execution stream must not be
exposed through the browser Gateway stream.

## Five-Minute Outbox Contract

The five-minute flow is separate from both live price streams:

1. Provider REST fetches a completed five-minute candle.
2. Market Data validates and persists the finalized candle in PostgreSQL.
3. In the same transactional boundary, Market Data writes `MARKET_5M_CANDLE_CLOSED`
   to the Market Data transactional outbox (`MARKET_PRICE_OUTBOX`).

The event contains finalized-candle data and is not a tick-level execution channel.
It is not sufficient for stop-loss or auto-sell decisions. WebSocket ticks must not
be written to PostgreSQL or converted into five-minute outbox records.

## Internal Service Contracts

| Consumer | Contract |
| --- | --- |
| Trading | Validate `stockId`, active tradability, market session, indicative quote, SIP eligibility, and freshness; register/remove authenticated execution subscriptions for active stop-loss or auto-sell rules. |
| Portfolio | Read valuation prices for holdings/P&L with freshness and valuation timestamp. |
| Market AI | Read approved market context only; no mutation endpoint is exposed to AI. |

## Events

| Event Type | Producer | Consumer | Payload Minimum |
| --- | --- | --- | --- |
| `market-data.price.updated` | Market Data | Browser clients through the Gateway | `stockId`, price fields, timestamps, freshness, sequence; display only |
| `market-data.realtime-price.updated` | Market Data | Trading through an authenticated internal stream | `eventId`, `stockId`, normalized price, timestamps, freshness, sequence |
| `MARKET_5M_CANDLE_CLOSED` | Market Data transactional outbox | Approved candle consumers | finalized candle identity, OHLCV, interval, timestamps |
| `market-data.scanner.snapshot-created` | Market Data | Frontend via REST, Market AI | snapshot ID, created timestamp, candidate IDs, verdicts |

## Verification

- Bounded search/filter/sort pagination tests.
- Exact chart-range validation and provider-mapping contract tests.
- Redis TTL, cache-miss, rebuild, request-coordination, and PostgreSQL-source-of-truth tests.
- Provider normalization and stale/unavailable data tests.
- Shared provider connection tests verify separate display/execution counts and
  execution continuity without browser viewers.
- Authenticated Trading stream tests verify initial Redis snapshot synchronization,
  reconnect/recovery, stale-feed behavior, and separation from the browser stream.
- Finalized-candle outbox tests verify PostgreSQL persistence precedes
  `MARKET_5M_CANDLE_CLOSED` and that ticks do not create PostgreSQL writes.
- RSI/MACD deterministic fixture tests.
- Strong Buy ranking and max-five tests.
- WebSocket no-mutation and duplicate-subscription tests.
- Contract tests for Trading and Market AI read models.
