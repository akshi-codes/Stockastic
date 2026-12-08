# Quickstart Validation: MD-US-004

## Prerequisites

- Market Data database profile with the existing `market_data.stock_master` data from MD-US-001.
- Redis configured for rebuildable cache/coordination and deterministic Yahoo adapter fixtures; do not run acceptance checks against live Yahoo. Redis is required for deployed quote retrieval; an intentionally Redis-free local profile must return retryable `503 MARKET_DATA_UNAVAILABLE` without calling Yahoo. Before release, confirm organizational permission for Yahoo data use; Market Data operations owns provider incidents and replacement-provider escalation.
- API Gateway routes `/api/v1/market/**` to Market Data and frontend uses its configured Gateway origin.
- Externalized quote timeout/TTL/freshness/60-second provider-refresh cooldown/rate/concurrency/circuit configuration; no provider or Redis secret is printed or committed.

## Commands

From `services/market-data-service`:

```powershell
.\mvnw.cmd test
```

From `frontend`:

```powershell
npm run lint
npm test
npm run build
```

Use the application/Gateway integration profile with deterministic provider and Redis fixtures for the following scenarios. Contract payload details are in [quote-api-v1.md](./contracts/quote-api-v1.md); cache/state rules are in [data-model.md](./data-model.md).

## End-to-end scenarios

1. Select an active discovery record. Confirm its server-derived public listing code (for example, `RELIANCE.NS`) is used at `/market/stocks/{symbol}`, the internal `YAHOO:NSE:`/`YAHOO:BSE:` namespace is not exposed, and the screen makes one request to the Gateway quote route only.
2. Seed a valid `quote:latest:{stock_id}` entry whose last provider attempt was less than 60 seconds ago. Request its quote, assert 200 canonical payload/original timestamp, and assert zero provider invocations.
3. Seed a valid `DELAYED` quote whose last provider attempt was more than 60 seconds ago. Request its quote, assert one provider refresh, then repeat same-symbol calls during the 60-second cooldown and assert no extra provider attempt. Repeat with a failing provider and assert failed attempts are also cooled down; eligible cached data remains a stale fallback.
4. Seed a miss or a quote whose cooldown elapsed. Issue concurrent requests for the same symbol (including 2 and 50 callers); assert exactly one provider invocation and bounded shared caller outcomes. Issue several distinct-symbol requests and assert global rate/concurrency policy remains bounded.
5. Supply valid provider fields and validate price/previous-close fallback, decimal change calculation, null semantics, and provider-age classification of LIVE through 60 seconds and DELAYED through five minutes. Confirm valid normalized results alone enter Redis and remain retained no longer than the 15-minute stale-fallback window.
6. Supply a stale cached result followed by timeout/circuit/rate/Redis/provider failures; assert 200 `STALE` only for an eligible cached price, otherwise the documented retryable 503. Supply valid no-price provider data with and without a usable cached quote; assert preserved cached price and source timestamp with `STALE` in the first case, and 200 `UNAVAILABLE` with null `lastPrice`/timestamp and `marketStatus: UNKNOWN` in the second. Supply malformed/mismatched/non-finite/timestamp-less priced payload for safe 502 and no cache write.
6a. Confirm the quote response exposes canonical `market` from stock master separately from `marketStatus`. Format an identical UTC timestamp under different host/viewer timezones and assert it is always displayed in `Asia/Kolkata` (IST).
7. Run joined same-symbol callers through a completed shared refresh and through its hard timeout; assert all receive the same quote result or all receive retryable `503 QUOTE_REFRESH_TIMEOUT`, and no waiter starts a duplicate refresh.
8. Assert invalid input returns `400 INVALID_SYMBOL`, missing/inactive/unsupported stock returns `404 STOCK_NOT_FOUND`, and correlation IDs appear in safe envelope/metrics/log context without sensitive payload leakage.
9. Verify UI loading, success, delayed/stale, unavailable, and retryable-error text/status treatments with keyboard navigation, visible focus, asynchronous announcement, non-color indicators, 320 CSS-pixel reflow, and 200% zoom. Confirm retry is manual, no zero values are shown for absent data, and no poller or WebSocket opens.

10. Run the Redis-free local-profile scenario with Redis disabled or unavailable. Request a known quote through the Gateway and assert `503 MARKET_DATA_UNAVAILABLE`, zero provider-mock invocations, and no direct provider fallback. This behavior is intentionally fail-closed and is covered by `RedisRequiredProfileIntegrationTest`.
11. Exercise the configured Gateway client rate-limit window with two quote requests. Assert the first request is allowed and the next is rejected at the Gateway with `429 TOO_MANY_REQUESTS`, `Retry-After`, the standard error envelope, and zero downstream Market Data invocations.

## Guardrails to inspect

- No migration or quote table appears; only existing `stock_master` is queried.
- No browser request targets Yahoo, Redis, a direct Market Data URL, or `/internal/v1`.
- No raw provider response, credentials, provider URL secrets, Redis topology, stack trace, or correlation/stock identifier appears as an unbounded metric label.
- Alert evidence uses only the fixed labels and metric names in [market-data-alerts.md](./contracts/market-data-alerts.md); production notification wiring remains deployment-owned.
