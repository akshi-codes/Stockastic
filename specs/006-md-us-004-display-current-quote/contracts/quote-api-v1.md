# MD-US-004 Quote API Contract (v1)

**Owner**: Market Data Service via API Gateway (MD-005)  
**Access**: Public, read-only, Gateway-only

## Request

`GET /api/v1/market/quotes/{symbol}`

`symbol` is the URL-encoded canonical public Yahoo listing code selected from discovery (for example, `RELIANCE.NS`, `500228.BO`, or `AXISBANK.BO`). It is uppercase, 1–128 characters, and matches `[A-Z0-9&-]+.NS` for NSE or `[A-Z0-9&-]+.BO` for BSE; `&` is URL-encoded. It has no body. The full internal `YAHOO:NSE:`/`YAHOO:BSE:` provider instrument code is never exposed in the route or response. The Gateway creates or forwards `X-Correlation-Id`, which Market Data preserves in safe error responses and observability.

## Successful response: 200

```json
{
  "stockId": "47a8e1c7-4e52-4ff1-bd60-31c5d2f1bb19",
  "symbol": "RELIANCE.NS",
  "name": "Reliance Industries",
  "currency": "INR",
  "market": "NSE",
  "lastPrice": 1224.70,
  "changeAmount": 5.50,
  "changePercent": 0.4511,
  "open": 1220.00,
  "high": 1228.40,
  "low": 1217.80,
  "previousClose": 1219.20,
  "volume": 12904144,
  "marketStatus": "OPEN",
  "providerTimestampUtc": "2026-09-07T03:50:00Z",
  "freshness": "LIVE"
}
```

All listed keys are present. `market` is derived from the canonical stock-master record (`NSE` or `BSE`) and is distinct from `marketStatus`. Numeric provider values are nullable when absent. `lastPrice` is null only for a successful `UNAVAILABLE` representation; it is never represented as zero. If `previousClose` is missing or zero, both calculated change fields are null. `providerTimestampUtc` is the source timestamp. `freshness` is `LIVE`, `DELAYED`, `STALE`, or `UNAVAILABLE`; `STALE` preserves the cached source time.

Present price, OHLC, previous-close, change amount, and percentage fields use at most two decimal places; values requiring normalization use `HALF_UP`. Price/OHLC/previous-close values are positive; change values may be signed; volume is a non-negative whole number.

For `UNAVAILABLE`, `lastPrice`, `changeAmount`, `changePercent`, `providerTimestampUtc`, and unavailable provider numerics are null. `marketStatus` is `UNKNOWN` unless Market Data can independently determine `OPEN` or `CLOSED` through approved exchange-calendar logic. All successful fields remain present.

## Safe errors

The API Gateway alone creates or preserves the correlation ID and returns the public error envelope. Direct external Market Data service access is deployment/network-blocked and is not a public fallback endpoint.

All non-200 failures use the repository common error envelope with generated UTC timestamp, status, stable code, safe message, `fieldErrors`, `correlationId`, retryability, and approved non-sensitive details.

| Condition | Status / code | Retryable |
|---|---|---|
| Blank/malformed symbol | `400 INVALID_SYMBOL` | No |
| Gateway edge rate limit (Market Data is not invoked) | `429 TOO_MANY_REQUESTS`, with `Retry-After` when known | Yes |
| Unknown/inactive/unsupported canonical stock | `404 STOCK_NOT_FOUND` | No |
| Malformed, incomplete, non-finite, returned-listing mismatch after trim/uppercase, or timestamp-less provider price response | `502` safe provider-invalid code | No |
| Yahoo timeout, transient exhaustion, Market Data provider rate/concurrency-policy denial, or circuit open with no usable cache | `503 PROVIDER_UNAVAILABLE` | Yes |
| Redis cache/coordination or internal Market Data dependency failure with no usable cache | `503 MARKET_DATA_UNAVAILABLE` | Yes |
| Shared refresh reaches its hard timeout | `503 QUOTE_REFRESH_TIMEOUT` | Yes |

A structurally valid provider response whose identity matches the requested listing but has no valid last price returns the last-known cached quote as 200 `STALE` when a usable cached quote remains within stale retention, preserving its original `providerTimestampUtc`. If no usable cached quote exists, it returns 200 `UNAVAILABLE`; its provider timestamp may be absent. Malformed data, an identity mismatch, or invalid supplied values return safe 502. A usable stale snapshot plus refresh failure also returns 200 `STALE`; neither successful outcome is an error envelope.

The frontend formats `providerTimestampUtc` in `Asia/Kolkata` (IST), the single display timezone for the NSE/BSE quote detail experience, regardless of the viewer's local timezone. The API timestamp remains an absolute UTC instant.

## Initial operational policy defaults

Stockastic deployment defaults are: provider timeout 3 seconds, one transient retry, retry-backoff cap 1 second, shared refresh/join hard timeout 8 seconds, flight/global-permit lease 10 seconds, provider rate 2 requests per second, provider concurrency 4, and circuit opening after 5 failures for 30 seconds. Deployments must configure positive values, and the flight/permit lease must exceed the hard timeout. These are Stockastic operational policy, not Yahoo quotas.

The following deployment-configurable Stockastic defaults are operational safety policy, not claims of Yahoo Finance quota: fresh-cache TTL/LIVE threshold 60 seconds; DELAYED threshold five minutes; stale-fallback retention 15 minutes; provider timeout three seconds; one transient retry; two provider requests per second; four concurrent requests; circuit opens after five failures for 30 seconds. Snapshots remain retained through the stale-fallback window even though only the first 60 seconds are fresh. The first same-symbol caller starts one refresh; later callers join it, receive its same completed result, or receive `QUOTE_REFRESH_TIMEOUT` only when the shared refresh reaches its configured hard timeout.

## Compatibility and exclusions

The contract consumes Gateway capability `market.quotes` under v1. The clarified field names in this document are canonical; legacy aliases (`price`, `change`, `dayHigh`, `dayLow`, `sourceTime`, public `exchange`) are not emitted. No polling, browser WebSocket, history, indicator, chart, mutation, or direct-provider route is included.
