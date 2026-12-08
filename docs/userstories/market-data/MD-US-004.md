# MD-US-004 - Display Current Quote and Data Timestamp

## User Story

As a visitor,
I want to view the latest available quote for a selected stock, including its price details, source timestamp and freshness state,
so that I can understand the current market value without being misled by missing, delayed or stale data.

## Scope

Repository: `stockastic`
Module: Market Data Service and existing Market frontend
Frontend: The existing Market Discovery flow displays searchable stock records. Selecting a record navigates to `/market/stocks/{symbol}` and loads the initial quote for the stock-detail view.
Backend: Public, read-only quote retrieval through the API Gateway; Redis-first cache lookup, canonical stock resolution, Yahoo Finance provider fallback, normalization, freshness classification and safe error mapping.
Database: Read-only access to the Market Data-owned `market_data.stock_master`. No new durable quote table or migration is required.
External Services: Yahoo Finance Chart API through a replaceable provider adapter; Redis for rebuildable latest-quote cache; API Gateway for the public browser boundary.

## User Journey

1. A visitor opens Market Discovery.
2. The visitor searches or filters the available stock records in the existing discovery UI.
3. The visitor selects a stock record.
4. The frontend navigates to `/market/stocks/{symbol}`.
5. The stock-detail screen requests the initial quote through the API Gateway.
6. Market Data resolves the symbol in `stock_master` and checks Redis.
7. If the most recent provider refresh attempt for the symbol was within the last 60 seconds, Market Data returns the cached snapshot without calling Yahoo Finance.
8. If Redis has no quote or the provider-refresh cooldown has elapsed, Market Data joins or starts one bounded refresh for that symbol, validates and normalizes the response, stores it in Redis, and returns it. A quote may be labelled `DELAYED` by its provider timestamp while still being refreshed after the 60-second cooldown.
9. The frontend displays the quote, source timestamp and freshness state.

MD-US-004 provides the initial quote snapshot only. Remaining on the stock-detail page does not automatically refresh the quote through polling or WebSocket as part of this story.

## Functional Flow

```text
Visitor
    |
    v
Market Discovery search/filter
    |
    v
Select stock record
    |
    v
/market/stocks/{symbol}
    |
    v
GET /api/v1/market/quotes/{symbol}
    |
    v
API Gateway
    |
    v
Market Data QuoteController
    |
    v
QuoteService
    |
    +--> Resolve symbol in market_data.stock_master
    |
    +--> Read Redis quote:latest:{stock_id}
    |       |
    |       +--> Refresh attempted within 60s: return cached quote with timestamp-derived freshness
    |       +--> Missing/cooldown elapsed: join or start one provider refresh
    |
    +--> Acquire shared provider rate/concurrency permit
    |
    +--> Call Yahoo Finance Chart API with timeout and bounded retry
    |
    +--> Validate and normalize provider response
    |
    +--> Calculate change and changePercent
    |
    +--> Write valid quote to Redis
    |
    v
Return quote with sourceTime and freshness
```

## API Contract

### Endpoint

`GET /api/v1/market/quotes/{symbol}`

The endpoint is a public read exposed through the API Gateway. The browser must not call Yahoo Finance or the Market Data service directly.

### Request

```http
GET /api/v1/market/quotes/RELIANCE.NS
X-Correlation-Id: <correlation-id>
```

No request body is required. The symbol must be URL-encoded by the frontend client.

### Success Response

```json
{
  "stockId": "47a8e1c7-4e52-4ff1-bd60-31c5d2f1bb19",
  "symbol": "RELIANCE.NS",
  "name": "Reliance Industries",
  "price": 1224.70,
  "previousClose": 1219.20,
  "change": 5.50,
  "changePercent": 0.4511,
  "open": 1220.00,
  "dayHigh": 1228.40,
  "dayLow": 1217.80,
  "volume": 12904144,
  "currency": "INR",
  "market": "NSE",
  "sourceTime": "2026-09-07T09:20:00+05:30",
  "freshness": "LIVE"
}
```

Required response fields are `stockId`, `symbol`, `name`, `price`, `change`, `changePercent`, `volume`, `currency`, `market`, `sourceTime` and `freshness`. `previousClose`, `open`, `dayHigh` and `dayLow` are supported display fields and are nullable when the provider does not supply them.

Response field rules:

- `stockId` comes from the canonical `stock_master` record.
- `price` uses the provider current price and may fall back to the latest valid chart close.
- `previousClose` uses the provider previous close and may fall back to the provider chart previous close.
- `change` is calculated as `price - previousClose`.
- `changePercent` is calculated as `(change / previousClose) * 100`.
- If `previousClose` is missing or zero, `change` and `changePercent` are `null`.
- `sourceTime` is the provider timestamp and must not be replaced with the application request time.
- Missing price data is represented by `price: null`, never by zero.
- The frontend formats and displays these values; it does not independently recalculate them.

### Error Response

```json
{
  "timestamp": "2026-09-28T00:00:00Z",
  "status": 503,
  "code": "PROVIDER_UNAVAILABLE",
  "message": "The market-data provider is temporarily unavailable.",
  "fieldErrors": [],
  "correlationId": "correlation-id",
  "retryable": true,
  "details": {}
}
```

Error response requirements:

- `timestamp`: UTC time when the error was generated.
- `status`: HTTP status code.
- `code`: Stable, machine-readable error code.
- `message`: Safe human-readable message with no provider secrets or internal details.
- `fieldErrors`: Optional field-level validation errors.
- `correlationId`: Identifier for support and diagnostics.
- `retryable`: Whether the client may safely offer a retry.
- `details`: Optional non-sensitive contract-approved context.

### Error Cases

- `400 Bad Request`: Symbol is missing, malformed or fails the approved input validation rules; `INVALID_SYMBOL`, retryable `false`.
- `401 Unauthorized`: Not applicable to the public quote capability. Authentication is required for investment and portfolio actions, not quote viewing.
- `403 Forbidden`: Not applicable to a valid public quote read; direct service-bypass or disallowed boundary access is rejected by the Gateway/service boundary.
- `404 Not Found`: The symbol does not resolve to an active supported stock; `STOCK_NOT_FOUND`, retryable `false`.
- `502 Bad Gateway`: Provider returned an invalid or unusable response, or the provider dependency failed at the Gateway boundary; retryability follows the standard error convention.
- `503 Service Unavailable`: Provider, Redis and/or required Market Data dependency is unavailable and no usable quote can be returned; `PROVIDER_UNAVAILABLE` or `MARKET_DATA_UNAVAILABLE`, retryable `true`.

When a valid stale cached quote exists and the provider is unavailable, return the stale quote as a successful response with `freshness: "STALE"` and preserve its original `sourceTime`.

When no valid quote exists, return a successful structured unavailable quote where `price`, `change`, `changePercent`, `volume` and unavailable provider fields are `null`, and `freshness` is `"UNAVAILABLE"`, unless the failure is a dependency outage that must use the standard `502`/`503` error contract.

## Provider Contract

Yahoo Finance is the current external provider. The provider adapter may use:

```http
GET https://query1.finance.yahoo.com/v8/finance/chart/{SYMBOL}?range=1d&interval=1m&events=history
```

The adapter must be isolated behind an application interface such as:

```java
public interface MarketQuoteProvider {
    ProviderQuote fetchQuote(String providerSymbol);
}
```

Provider mapping:

| Yahoo value | Application field |
|---|---|
| `meta.regularMarketPrice` | `price` |
| Latest valid chart close | Fallback `price` |
| `meta.previousClose` | `previousClose` |
| `meta.chartPreviousClose` | Fallback `previousClose` |
| `meta.regularMarketOpen`, falling back to the earliest non-null value in `indicators.quote[0].open` | `open` |
| `meta.regularMarketDayHigh` | `dayHigh` |
| `meta.regularMarketDayLow` | `dayLow` |
| `meta.regularMarketVolume` | `volume` |
| `meta.regularMarketTime` | `sourceTime` |
| `meta.currency` | `currency` |
| Provider exchange or stock-master market | `market` |
| `meta.exchangeTimezoneName` | Timestamp-display metadata |

The adapter must validate the provider response before returning or caching it. Invalid, incomplete or symbol-mismatched data must not be cached.

## Redis Contract

### Key

```text
quote:latest:{stock_id}
```

### Cached Value

```json
{
  "stockId": "47a8e1c7-4e52-4ff1-bd60-31c5d2f1bb19",
  "symbol": "RELIANCE.NS",
  "price": 1224.70,
  "previousClose": 1219.20,
  "change": 5.50,
  "changePercent": 0.4511,
  "open": 1220.00,
  "dayHigh": 1228.40,
  "dayLow": 1217.80,
  "volume": 12904144,
  "currency": "INR",
  "market": "NSE",
  "sourceTime": "2026-09-07T09:20:00+05:30",
  "expiresAt": "2026-09-07T09:21:00+05:30"
}
```

Redis is a rebuildable cache and is not the durable Market Data source of truth. Cache TTL and freshness thresholds must be configuration-driven.

## Rate Limiting and Concurrent Requests

Yahoo requests are subject to one shared provider policy across all public users and Market Data service instances. The policy must:

- limit total provider request rate;
- limit provider concurrency;
- use a bounded timeout;
- retry only transient failures;
- use exponential backoff with jitter;
- respect `Retry-After` when provided;
- open a circuit after repeated provider failures;
- expose rate-limit, timeout and provider-failure metrics;
- avoid treating any example rate as a guaranteed Yahoo quota.

When multiple users request the same uncached or stale symbol concurrently, only one provider refresh may be in progress for that symbol. Other requests must join the in-flight refresh, wait for its result within a bounded time, or receive the same safe failure outcome. Use request coalescing, a per-symbol lock, distributed coordination or an equivalent single-flight mechanism.

Requests for different symbols may run concurrently only within the configured global provider rate and concurrency limits.

## Database Changes

- Migration: None for quote retrieval.
- Tables: Read-only access to `market_data.stock_master`.
- Indexes: Use the existing approved symbol/provider-symbol indexes from MD-US-001. Do not add a quote table for this story.
- Seed data: No new production seed data.

## Security

- Token or session type: No user token is required for the public quote read. Provider credentials, if configured, remain server-side and externalized.
- Required permissions: None for viewing a valid public quote. Investment, order, portfolio and wallet capabilities remain separately protected.
- Ownership rules: Market Data owns stock identity resolution, quote normalization, Redis quote state and provider communication. The frontend owns presentation only.

### Authentication and Authorization

- Access classification: Public.
- Authentication behavior: The API Gateway exposes the approved public route. Direct browser access to Market Data service instances is not allowed.
- Authorization behavior: Gateway and service-boundary rules protect the route from bypass, while quote data remains publicly readable.
- Unauthorized behavior: Not applicable to a valid public request; invalid direct/bypass access is rejected by the boundary.
- Forbidden behavior: Do not expose provider credentials, Redis access, internal URLs or raw provider responses.

## Frontend Requirements

- Reuse the existing Market Discovery search/filter flow.
- Selecting a stock record navigates to `/market/stocks/{symbol}`.
- The stock-detail screen calls `marketApi.quote(symbol)` through the Gateway.
- Display loading, success, unavailable, stale/degraded and recoverable-error states.
- Display price, change, change percentage, volume, source timestamp and freshness.
- Display previous close, open, day high and day low when present.
- Do not display missing numeric fields as zero.
- Do not label every one-time REST response as a live stream.
- Format timestamps in the fixed `Asia/Kolkata` (IST) timezone for every viewer.
- Preserve responsive and accessible behavior.

Continuous polling and browser live WebSocket updates are deferred to the later live Market Data stories.

## Acceptance Criteria

- [ ] A visitor can select a stock from Market Discovery and the stock-detail screen requests its initial quote through the public Gateway route.
- [ ] Given an active stock exists in `stock_master`, the quote response contains stock identity, price, change, percentage change, volume, currency, market, source timestamp and freshness.
- [X] The quote response contains canonical `market` (`NSE` or `BSE`) from stock master independently of `marketStatus`; frontend timestamp display always uses `Asia/Kolkata` (IST), regardless of viewer timezone.
- [ ] When provider data is available, the response may also contain previous close, open, day high and day low.
- [ ] Given the provider was attempted for this symbol within the last 60 seconds, the cached quote is returned and Yahoo is not called.
- [ ] Given Redis is missing or the 60-second provider-refresh cooldown has elapsed, Market Data performs or joins a bounded provider request even when the cached quote is `DELAYED`, validates and normalizes the response, writes it to Redis and returns it.
- [ ] Given a provider attempt fails, a per-symbol cooldown prevents another provider attempt for 60 seconds; a retained usable snapshot follows the stale-fallback contract during that period.
- [ ] Given a valid stale quote exists and Yahoo is unavailable, the stale quote is returned with `STALE` freshness and its original source timestamp.
- [X] Given a usable cached quote exists within stale retention and a structurally valid provider response has no usable price, return the cached quote with `STALE` freshness and its original source timestamp; without a usable cached quote, return `UNAVAILABLE`.
- [ ] Given no valid quote exists, missing price data is represented as `UNAVAILABLE` with `lastPrice: null`, never as price zero.
- [ ] Given `previousClose` is missing or zero, `change` and `changePercent` are null.
- [ ] Invalid or incomplete provider responses are not cached or returned as valid quotes.
- [ ] All Yahoo requests respect the configured shared rate and concurrency policy.
- [ ] Multiple concurrent requests for the same uncached or stale symbol result in one bounded provider refresh, with waiting callers reusing the same validated result.
- [ ] Concurrent requests for different symbols remain bounded by the global provider policy.
- [ ] An unknown or inactive symbol returns `404 STOCK_NOT_FOUND`.
- [ ] Provider timestamps are preserved and are never replaced by the application request time.
- [ ] The frontend renders loading, success, stale, unavailable and recoverable-error states without presenting missing data as zero.
- [ ] Remaining on the stock-detail page does not change the quote unless a separate polling or live-stream capability is implemented.

## Tests

- Unit tests: Symbol normalization; stock resolution; provider field mapping; fallback price/previous-close mapping; change and percentage calculations; missing/zero previous close; freshness classification; invalid provider data; timeout/retry classification; cache serialization; rate/concurrency policy; same-symbol request coalescing.
- Integration tests: Redis fresh-hit/miss/stale behavior; provider fallback; stale-cache fallback; Redis failure; circuit-breaker behavior; bounded concurrent requests; `stock_master` lookup; no quote-table migration; Gateway routing and correlation propagation.
- Contract tests: Public `/api/v1/market/quotes/{symbol}` response/error envelope; `STOCK_NOT_FOUND`; unavailable quote; stale quote; provider-unavailable behavior; no direct browser-to-provider access; compatibility with the frontend capability registry.
- Frontend tests: Discovery selection to stock-detail navigation; quote API loading; initial snapshot rendering; optional OHLC fields; timestamp/freshness labels; unavailable/stale/error states; no automatic refresh assumption; accessibility and responsive behavior.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

- The Market Discovery stock list/search is the entry point; MD-US-004 does not implement a second search mechanism.
- MD-US-001 provides the canonical active stock record and provider symbol.
- The quote capability is public, consistent with the existing Market capability registry. Authentication begins at investment and other protected workflows.
- MD-US-004 loads one initial quote snapshot. Live updates are separate stories.
- Yahoo Finance endpoints are unofficial/best-effort provider dependencies and may be rate-limited or changed.

### Dependencies

- MD-SPEC-001 and MD-US-001 stock-master/provider decisions.
- PLAT-006 common DTO, error and correlation conventions.
- Existing API Gateway public Market Data route.
- Redis deployment/configuration for rebuildable cache state.
- Yahoo Finance provider adapter and approved provider configuration.

### Environment Configuration

- Variable or setting: Provider base URL, provider enabled flag, quote cache TTL, provider-refresh cooldown, live/delayed/stale thresholds, provider timeout, maximum retries, request rate, maximum concurrency, circuit-breaker thresholds and Redis connection settings.
- Required value/source: Local ignored configuration or approved deployment configuration; provider secrets must remain server-side.
- Local development behavior: Use the documented local Market Data profile and provider configuration. Tests must use deterministic provider fixtures/mocks and must not depend on live Yahoo availability.
- Secret handling: Never expose or commit provider credentials, Redis credentials, raw provider payloads containing secrets, or internal service URLs.

## Out of Scope

- Authentication for quote viewing; quote viewing is public.
- Investment/order/portfolio/wallet authorization and mutations.
- Historical chart retrieval and chart rendering.
- Yahoo WebSocket ingestion, browser WebSocket delivery, shared provider subscriptions and continuous live updates.
- Five-minute active display candles, finalized candle persistence, indicators, rankings and outbox events.
- Direct provider access from React or per-user provider credentials.
- A separate Node.js gateway or POC runtime in the production path.

## Implementation Notes

- Reuse the POC Yahoo chart parsing and normalization concepts, but place them behind the Spring Market Data provider adapter.
- Replace the POC in-memory `StockCatalog` with the Market Data-owned `stock_master` lookup.
- Replace the POC route `/api/stocks/{symbol}/quote` with `/api/v1/market/quotes/{symbol}`.
- The current frontend `marketApi.quote(symbol)` already represents the intended Gateway client shape; the stock-detail screen must replace placeholder quote values with the API response.
- The controller must not directly call Yahoo or Redis. Keep orchestration in `QuoteService` and isolate cache/provider behavior behind interfaces.
- A valid Redis read avoids a provider request only while the per-symbol 60-second provider-refresh cooldown remains active. Once it expires, even a `DELAYED` snapshot may trigger one shared, bounded provider refresh; display freshness continues to derive from the preserved provider timestamp.
- The Yahoo WebSocket may update the same Redis key in a later story, but MD-US-004 must remain independently testable with REST fallback and deterministic fixtures.
- Do not edit applied migrations or create durable quote storage for this story.

## Repository References

- `docs/planning/backlog.md` — MD-US-004, MD-US-006, MD-US-011, MD-US-016, MD-US-018 and MD-US-019
- `docs/templates/userstory-template.md` — story structure
- `frontend/src/features/market/api.js` — existing Gateway quote client and display-stream capability
- `frontend/src/features/market/screens/DiscoveryScreen.jsx` — existing Market Discovery search/filter entry point
- `frontend/src/features/market/screens/StockDetailScreen.jsx` — current stock-detail presentation to connect to the quote API
- `frontend/src/api/capabilityRegistry.js` — public `market.quotes` capability registration
- `services/market-data-service` — Market Data service implementation boundary
- `C:/Users/abaliga/Stock Trading Application/Market Data Service/POC-2/backend/src/main/java/com/stockastic/marketdata/provider/YahooMarketDataProvider.java` — POC provider-mapping reference only; not a production runtime dependency
