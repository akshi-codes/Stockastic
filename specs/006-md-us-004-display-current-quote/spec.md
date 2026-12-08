# Feature Specification: MD-US-004 — Display Current Quote and Data Timestamp

**Feature ID**: `MD-US-004`

**Feature Directory**: `006-md-us-004-display-current-quote`

**Feature Branch**: `feature/MD-US-004-display-current-quote`

**Created**: 2026-09-28

**Status**: Draft — clarified and ready for planning

**Primary Requirements Source**:
`docs/userstories/market-data/MD-US-004.md`

**Input**:
`MD-US-004 — Display Current Quote and Data Timestamp`

## Problem Statement and User Journey

Visitors need a trustworthy selected-stock quote without signing in or being led to believe that missing, delayed, or stale market data is current or live. Market Discovery already identifies the supported instrument universe. This feature adds one initial, read-only quote snapshot for the selected stock and preserves its provider timestamp and freshness meaning.

1. A visitor opens Market Discovery and searches or filters stocks through the existing discovery flow.
2. The visitor selects one stock record and the frontend navigates to `/market/stocks/{symbol}`, where `symbol` is the canonical public Yahoo listing code (for example, `RELIANCE.NS` or `500228.BO`).
3. The detail screen requests the initial snapshot at `GET /api/v1/market/quotes/{symbol}` through the API Gateway only.
4. Market Data resolves the request against canonical active/supported `market_data.stock_master`, reads `quote:latest:{stock_id}`, and returns a fresh cached snapshot without calling Yahoo Finance.
5. When the cache is missing or stale, Market Data coalesces same-symbol demand, performs at most one bounded provider refresh, validates and normalizes it, caches a valid result, and returns it.
6. The screen presents the returned quote, source timestamp, and freshness state. It does not poll or open a browser WebSocket in this story.

## Goals and Non-Goals

### Goals

- Deliver a public, Gateway-only, initial quote snapshot for a selected canonical stock.
- Make price availability, source time, and `LIVE`, `DELAYED`, `STALE`, or `UNAVAILABLE` meaning explicit.
- Protect the shared Yahoo dependency from bursts, retries, repeated failures, and same-symbol cache stampedes.
- Preserve a usable stale snapshot during a provider failure when one exists.

### Non-Goals

- Authentication, authorization, or any investment, order, portfolio, wallet, watchlist, alert, or other financial action. Those remain protected under their owning contracts.
- Polling, browser live WebSocket updates, provider-WebSocket ingestion, event delivery, charts/history, indicators, rankings, or active-candle work; these belong to later Market Data stories.
- Durable quote persistence, a quote table, or a database migration. This feature reads `market_data.stock_master` only.
- Browser access to Yahoo Finance, Redis, direct service URLs, or databases.

## Clarifications

### Session 2026-09-29

- Q: Should implementation mechanics remain in the specification? â†’ A: Keep observable behavior in the specification; move implementation mechanics to the plan.

### Session 2026-09-28

- Q: Which public quote schema is canonical? → A: Use the approved v1 quote field names, include canonical stock `name` and stock-master `market`, and keep `market` distinct from session `marketStatus`.
- Q: Which identifier appears in the public stock-detail and quote routes? → A: The canonical public Yahoo listing code, such as `RELIANCE.NS` or `500228.BO`.
- Q: When does no quote become `UNAVAILABLE` versus an error? → A: `UNAVAILABLE` is a reachable provider with no usable price; malformed provider data is `502`; timeout, policy/circuit, Redis, or Market Data failures are `503`.
- Q: What is the successful `UNAVAILABLE` representation? → A: Preserve all success fields; `lastPrice`, `changeAmount`, `changePercent`, and unavailable provider numerics are null; `providerTimestampUtc` is null; `marketStatus` is `UNKNOWN` unless approved exchange-calendar logic independently determines `OPEN` or `CLOSED`; freshness is `UNAVAILABLE`; no missing price is zero.
- Q: Which initial quote policy defaults apply? → A: Deployment-configurable Stockastic defaults are fresh-cache TTL 60 seconds, LIVE threshold 60 seconds, DELAYED threshold 5 minutes, stale-fallback retention 15 minutes, provider timeout 3 seconds, one transient retry, two provider requests per second, four concurrent provider requests, circuit open after five failures, and circuit-open duration 30 seconds. These are tunable operational policy, not Yahoo quotas.
- Q: What happens when same-symbol callers wait on a refresh? → A: The first caller starts one refresh; all later callers join it; all receive its same quote result on completion; on the refresh hard timeout all waiting callers receive retryable `503 QUOTE_REFRESH_TIMEOUT`; no waiter starts a duplicate refresh.
- Q: How can a 60-second fresh-cache TTL support a 15-minute stale fallback? → A: Retain the Redis snapshot for 15 minutes; classify it as fresh only for its first 60 seconds, delayed through five minutes, and stale only from five through 15 minutes when a refresh fails.
- Q: Is the full internal provider instrument code public? → A: No. Public quote routes use the canonical Yahoo listing code only, such as `RELIANCE.NS` or `500228.BO`; the internal `YAHOO:NSE:` or `YAHOO:BSE:` prefix remains within Market Data.
- Q: Which stock-master records are eligible for public quotes? → A: Only records with `status = ACTIVE`, exchange `NSE` or `BSE`, and an internal provider code that maps exactly to a valid public listing code are eligible.
- Q: Which numeric precision policy applies to public quotes? → A: Price, OHLC, previous-close, change amount, and change percent use at most two decimal places, with provider values exceeding that scale normalized using `HALF_UP`; price/OHLC/previous-close are positive when present, change values may be signed, and volume is a non-negative whole number.
- Q: What happens when a cached quote deserializes but fails current validation? → A: Treat it as a cache miss, remove it best-effort, and join or start the normal bounded refresh; it is never returned as stale or otherwise usable.
- Q: When does a no-price provider response qualify as `UNAVAILABLE` rather than invalid provider data? → A: Only when the response is structurally valid, matches the requested public listing, and explicitly has no usable last price; malformed data, identity mismatch, or invalid supplied values return safe `502`. A provider timestamp may be absent for this `UNAVAILABLE` result.
- Q: How are provider identity and timestamp validated for a priced quote? → A: Trim and uppercase the returned provider listing code, then require exact equality with the requested public listing code. A priced quote requires a parseable epoch timestamp that converts to a valid UTC instant.
- Q: What must remain usable at 320 CSS pixels and 200% zoom? → A: Stack quote fields vertically; keep last price, freshness/status, source timestamp, and retry action visible and operable. Optional OHLC and volume may move below or into an expandable “More details” section. The page must not horizontally scroll.
- Q: Which time determines a quote's freshness when a provider response arrives late? → A: At response completion, calculate freshness from `now − providerTimestampUtc`; cache-write and request-start time never make a quote fresher. A result already older than 60 seconds is `DELAYED`, even immediately after a successful refresh.
- Q: What happens when cached quote identity no longer matches the current stock-master record? → A: Before use, require cache `stockId`, public listing code, internal provider code, and currency to match the current eligible stock-master record. On mismatch, remove it best-effort and refresh; never return it as fresh, delayed, or stale.
- Q: How does the provider circuit behave across Market Data instances? → A: Use one Redis-backed circuit. Five transient failures open it for 30 seconds; while open, refreshes fail fast with retryable `503`. After 30 seconds, exactly one distributed half-open probe is allowed; success closes and resets it, failure reopens it for 30 seconds.
- Q: How are contradictory supplied provider values handled? → A: If supplied volume is negative, supplied high is below low, or supplied last price is outside a supplied day range, reject the whole priced snapshot as safe `502` and do not cache it. Apply cross-field checks only when the compared optional fields are present.
- Q: How are retry delays bounded when `Retry-After` is absent, malformed, or too long? → A: The default retry-backoff cap is one second. With absent or malformed `Retry-After`, make the one allowed retry after jittered exponential backoff capped at one second. With valid `Retry-After`, retry only if its delay is at most one second and fits the remaining refresh timeout; otherwise do not retry.
- Q: What happens when callers cancel or a service instance stops during a refresh? → A: A cancelled caller detaches only; the shared refresh continues for remaining callers and may populate cache. Graceful shutdown cancels active provider work and releases flight/permit in `finally`. On crash/restart, Redis leases expire automatically; waiting callers receive retryable `503`, and a later request may start a new flight only after the lost lease expires.
- Q: Which stable `503` code applies to each failure source? → A: Use `PROVIDER_UNAVAILABLE` for Yahoo timeout, transient exhaustion, rate/concurrency-policy denial, and circuit-open; `MARKET_DATA_UNAVAILABLE` for Redis cache/coordination or internal Market Data dependency failure; and `QUOTE_REFRESH_TIMEOUT` only for the shared-flight hard timeout. All are retryable when no stale quote exists.
- Q: How do Gateway edge rate limits differ from Market Data provider-protection limits? → A: Gateway edge rate limiting returns retryable `429 TOO_MANY_REQUESTS`, with `Retry-After` when known, and does not call Market Data. Market Data shared Yahoo rate/concurrency denial returns retryable `503 PROVIDER_UNAVAILABLE` when no usable cache exists. Their safe messages are distinct.
- Q: What initial values bound refresh coordination? → A: Require explicit deployment values. Initial defaults are provider timeout 3 seconds, retries 1, backoff cap 1 second, refresh/join hard timeout 8 seconds, flight/permit lease 10 seconds, rate 2 requests/second, concurrency 4, and circuit 5 failures/30 seconds. Validate at startup that the lease exceeds hard timeout and that durations and limits are positive.
- Q: How is “at most one refresh” preserved during Redis uncertainty? → A: It applies while Redis ownership is healthy. The leader verifies ownership before each provider attempt; losing ownership or Redis availability aborts work and returns retryable `503`. Waiters do not take over. Only after the lost 10-second lease expires may a new request start a new flight.
- Q: What observability is required for quote retrieval? → A: Define bounded metrics for cache outcome, refresh outcome, provider request outcome/latency, retry count, circuit state, and unavailable results. Labels may use only fixed enums such as outcome, freshness, reason, and attempt. Retain metrics 30 days. Market Data operations owns alerts for provider failure rate above 20% for five minutes, circuit open over one minute, or Redis coordination failures for five minutes.
- Q: Which identifiers may appear in quote structured logs? → A: Per event, logs may include `correlationId` and the canonical public `listingCode`, plus outcome/reason/attempt/freshness. They must not include internal provider codes, stock IDs, raw Yahoo payloads, URLs, credentials, or be used as metric labels.
- Q: Which boundary returns the public quote error envelope and correlation ID? → A: The Gateway creates or preserves the correlation ID and returns every public success/error envelope with it. Direct external service access is blocked by deployment/network policy, not treated as a public Market Data API response, and promises neither a direct-service envelope nor correlation ID.
- Q: How are quote state changes announced to screen readers? → A: Use one atomic polite live region. Announce once per request/state change: “Loading quote”; then “Quote loaded”, “Quote delayed. As of {timestamp}”, “Quote unavailable. No current price”, or “Quote temporarily unavailable. Retry available.” Do not repeat on rerender or unchanged state.
- Q: How is the latest valid chart close selected? → A: Pair each chart `close[i]` with `timestamp[i]`; select the valid positive finite close with the greatest timestamp. If timestamps tie, select the greatest array index (the rightmost value).
- Q: When is manual retry available and what does it do? → A: Show Retry only for retryable `429`/`503` error envelopes; disable it while a request is in flight. A click starts one new Gateway request after the prior request ends; if a server refresh is already active, it joins that flight rather than creating a duplicate.
- Q: What happens when Redis is intentionally absent locally? → A: Redis cache/coordination is a required deployment prerequisite. In an intentionally Redis-free local profile, the quote endpoint returns retryable `503 MARKET_DATA_UNAVAILABLE` without calling Yahoo; deterministic fixtures or a Redis test container are used for quote tests.
- Q: What Yahoo dependency checks are required before release? → A: Confirm organizational permission to use Yahoo data. Treat the Chart API as unofficial with no SLA or stable-version guarantee; validate every response and protect mapping with deterministic fixtures. Market Data operations owns provider incidents and escalation to an approved replacement-provider decision.

## User Scenarios & Testing *(mandatory)*

### Session 2026-10-05

- Q: When does a cached quote trigger another Yahoo attempt? → A: A per-symbol 60-second cooldown starts before each provider attempt and is shared through Redis. After it expires, the next request joins or starts one refresh even if the cached quote is `DELAYED`; this fetch policy does not change timestamp-derived `LIVE`/`DELAYED`/`STALE` classification. The cooldown remains active after provider failure, and concurrent requests still join the active flight.

### User Story 1 - View an initial selected-stock quote (Priority: P1)

As a visitor, I want to open a selected stock from Market Discovery and see the latest available initial quote with its source time and freshness, so that I can interpret its market value safely.

**Why this priority**: This is the core visitor value and establishes the public detail-read boundary.

**Independent Test**: Select a known active stock in discovery and verify navigation, one Gateway request, the full returned snapshot, and clearly labelled timestamp/freshness.

**Acceptance Scenarios**:

1. **Given** an active supported discovery result, **When** a visitor selects it, **Then** the browser navigates to `/market/stocks/{symbol}`, using the selected provider listing code as `symbol`, and uses the public Gateway quote route only.
2. **Given** a fresh valid cached snapshot exists, **When** the quote is requested, **Then** it is returned with its original source time and no Yahoo request occurs.
3. **Given** a valid provider response after a cache miss or stale entry, **When** the refresh completes, **Then** the normalized snapshot is cached and rendered with its freshness label.

---

### User Story 2 - Understand degraded or unavailable data (Priority: P1)

As a visitor, I want stale, unavailable, and recoverable provider problems to be distinct from a current quote, so that I do not mistake absent or old data for a live value.

**Why this priority**: Transparent degradation is required for trustworthy market-data presentation.

**Independent Test**: Exercise stale-cache/provider-failure, no-quote, and provider-error fixtures and verify their distinct response and accessible display states.

**Acceptance Scenarios**:

1. **Given** a valid stale cached snapshot and provider refresh failure, **When** the request completes, **Then** the stale snapshot succeeds with `STALE` and unchanged `providerTimestampUtc`.
2. **Given** no usable quote and a non-dependency provider outcome that permits an unavailable representation, **When** the request completes, **Then** the structured result has `freshness: UNAVAILABLE` and no invented zero values.
3. **Given** no usable quote and an unavailable required dependency, **When** the request completes, **Then** the common safe retryable error envelope is returned and the screen offers retry.

---

### User Story 3 - Protect the shared provider fairly (Priority: P1)

As a service owner, I want concurrent public reads to share one bounded refresh per symbol and one global provider policy, so that public traffic cannot stampede or overwhelm the provider.

**Why this priority**: Provider availability and predictable degradation are prerequisites for a safe public quote feature.

**Independent Test**: Submit concurrent cache-miss requests for one and several symbols using deterministic provider fixtures, then inspect provider invocation counts and callers' bounded outcomes.

**Acceptance Scenarios**:

1. **Given** concurrent requests for the same missing or stale symbol, **When** refresh begins, **Then** exactly one provider refresh is allowed and other callers join, wait only for the configured bound, or receive its same safe failure outcome.
2. **Given** requests for different symbols, **When** they require refreshes, **Then** all refreshes remain subject to one shared configurable rate and concurrency policy across Market Data instances.

### Edge Cases

- A malformed or blank path symbol returns `400 INVALID_SYMBOL`; an unknown, inactive, or unsupported canonical record returns `404 STOCK_NOT_FOUND`.
- A valid cached quote with missing price is never treated as usable; zero is never a substitute for absent price data.
- Missing or zero previous close leaves both calculated change fields null.
- A malformed, incomplete, non-finite, mismatched-symbol, or timestamp-less priced provider response is neither returned as a valid quote nor cached.
- A supplied negative volume, supplied high below low, or supplied last price outside a supplied day range invalidates the whole priced snapshot; it returns safe `502` and is not cached. Cross-field validation applies only when both compared optional fields are present.
- Redis loss must not turn into an unbounded provider burst; its rebuild/coordination failure yields the bounded safe outcome defined below.
- A caller cancellation detaches only and does not cancel the shared refresh for other callers. Graceful shutdown cancels active provider work and releases owned flight/permit state in `finally`; crash/restart relies on bounded Redis lease expiry, returns retryable `503` to stranded waiters, and permits a new flight only after the lost lease expires.
- “At most one refresh” applies only while Redis flight ownership is healthy. The leader verifies ownership before each provider attempt; loss of ownership or Redis availability aborts work with retryable `503`, does not permit waiter takeover, and permits a new flight only after the lost 10-second lease expires.
- The display remains meaningful at 320 CSS pixels, at 200% zoom, and without color-only freshness cues.

## Requirements *(mandatory)*

### Public API Contract

- **FR-001**: The system MUST expose `GET /api/v1/market/quotes/{symbol}` as public, read-only Market Data capability MD-005 through the API Gateway. The Gateway creates or preserves the correlation ID and returns it in every public success/error envelope. It requires no visitor authentication; protected financial and account capabilities remain outside this route and protected.
- **FR-002**: The request has no body, accepts a URL-encoded uppercase canonical Yahoo listing code, and preserves or receives an `X-Correlation-Id` through the Gateway. The code is 1–128 characters and matches an NSE listing `[A-Z0-9&-]+.NS` or BSE listing `[A-Z0-9&-]+.BO`; `&` is URL-encoded by the client. The internal `YAHOO:NSE:`/`YAHOO:BSE:` provider namespace is not public. This route identifier uniquely distinguishes the selected NSE/BSE listing; the readable canonical listing code remains a response field.
- **FR-003**: A successful quote response MUST contain `stockId`, `symbol`, `name`, `currency`, `market`, `lastPrice`, `changeAmount`, `changePercent`, `open`, `high`, `low`, `previousClose`, `volume`, `marketStatus`, `providerTimestampUtc`, and `freshness`. `market` MUST be the canonical `NSE` or `BSE` value from the resolved stock-master record and is distinct from session `marketStatus`. `previousClose`, `open`, `high`, `low`, and any provider-absent numeric field are nullable; `stockId`, canonical identity values, and freshness retain their defined meanings. Present `lastPrice`, open, high, low, and previous close are positive decimals; change amount and percent may be signed decimals; all these public decimals have at most two fractional digits and values requiring normalization use `HALF_UP`. Volume is a non-negative whole number. A successful `UNAVAILABLE` response has null `lastPrice`, `changeAmount`, `changePercent`, `providerTimestampUtc`, and unavailable provider numerics; `marketStatus` is `UNKNOWN` unless approved exchange-calendar logic independently determines `OPEN` or `CLOSED`.
- **FR-004**: `stockId`, public `symbol` (the canonical listing code), name, and currency MUST be derived from the resolved canonical stock record or approved normalization rule, not client input. `providerTimestampUtc` MUST be the provider timestamp; it MUST never be replaced with application request time.
- **FR-005**: The common safe error envelope MUST contain generated UTC timestamp, HTTP status, stable error code, safe message, field errors, correlation ID, retryability, and only contract-approved non-sensitive details. It MUST not disclose provider payloads, credentials, Redis topology, service URLs, stack traces, SQL, or implementation names.
- **FR-006**: Invalid symbol is `400 INVALID_SYMBOL` and non-retryable. `STOCK_NOT_FOUND` is non-retryable when no stock-master record has `status = ACTIVE`, exchange `NSE` or `BSE`, and an internal provider code that maps exactly to the requested public listing code. A valid public read does not issue `401` or `403`. Direct external service access is blocked by deployment/network policy; it is not a public Market Data API response and promises neither a direct-service envelope nor correlation ID.
- **FR-007**: A known stock with a structurally valid provider response whose identity matches the requested public listing and which explicitly contains no usable last price returns a usable cached quote within stale retention as `STALE`, preserving its original `providerTimestampUtc`; if no usable cached quote exists it returns a successful `UNAVAILABLE` snapshot, whose provider timestamp may be absent. Malformed data, identity mismatch, or invalid supplied values map to safe `502` behavior. With no usable cached quote, Yahoo timeout, transient exhaustion, shared rate/concurrency-policy denial, and circuit-open map to retryable `503 PROVIDER_UNAVAILABLE`; Redis cache/coordination failure and required internal Market Data dependency failure map to retryable `503 MARKET_DATA_UNAVAILABLE`; and only a shared refresh hard timeout maps to retryable `503 QUOTE_REFRESH_TIMEOUT` for every waiting caller.

### Redis/Cache Contract

- **FR-008**: The service MUST resolve every accepted public listing code to its canonical `market_data.stock_master` record and internal provider instrument code before cache or provider work. The backend flow is Controller → Service → repository/provider/cache boundary: controllers stay thin; business, cache, freshness, retry, and fallback rules stay in the service layer.
- **FR-009**: The latest-quote cache key is exactly `quote:latest:{stock_id}`. A cached snapshot contains canonical identity, normalized quote fields, provider `providerTimestampUtc`, and cache-expiry/freshness metadata required to classify it. Before use, its `stockId`, public listing code, internal provider code, and currency MUST match the currently resolved eligible stock-master record; a mismatch is removed best-effort, triggers normal bounded refresh, and is never returned as fresh, delayed, or stale. The default fresh-cache TTL and LIVE threshold are 60 seconds; snapshots remain retained for stale fallback through the default 15-minute maximum stale age. TTL, retention, and freshness thresholds are configuration-driven. Freshness is calculated at response completion from `now − providerTimestampUtc`; cache-write and request-start time never make a quote fresher. A cache entry that cannot pass current validation is not usable.
- **FR-010**: Redis is rebuildable cache and bounded coordination state, never durable Market Data truth. No durable quote table, quote migration, or migration change is permitted by this feature; stock-master remains the only database read in scope.
- **FR-010a**: Redis cache/coordination is a required deployment prerequisite for quote retrieval. In an intentionally Redis-free local profile, the endpoint MUST fail closed with retryable `503 MARKET_DATA_UNAVAILABLE` and MUST NOT call Yahoo. Quote tests use deterministic fixtures with Redis test support rather than bypassing cache/coordination.
- **FR-011**: A cache hit returns without calling Yahoo while the per-symbol provider-refresh cooldown remains active. By default, once 60 seconds have elapsed since the last provider attempt, a request MUST join or start at most one bounded refresh for that symbol, including when its cached snapshot is `DELAYED`; a cache miss also refreshes immediately. The cooldown applies to failed attempts as well as successful attempts. It MUST be shared across Market Data instances and MUST NOT prevent concurrent callers from joining an active flight. Refresh timing is independent of response freshness classification. The service validates provider data before cache/return and caches only a valid normalized priced snapshot. A validation-failed cache value is removed best-effort and is never returned.

### Provider Adapter and Fallback Behavior
- **FR-012**: The replaceable provider adapter MUST use Yahoo Finance Chart API for this feature. It trims and uppercases the returned provider listing code, then requires exact equality with the requested public listing code derived from the internally resolved instrument before interpreting quote fields. It prefers `meta.regularMarketPrice`, falling back only to the latest valid chart close: pair each `close[i]` with `timestamp[i]`, select the positive finite close with the greatest timestamp, and use the greatest array index when timestamps tie. It prefers `meta.previousClose`, then `meta.chartPreviousClose`; maps available open/day-high/day-low/volume/currency and preserves the provider timestamp. A priced quote requires a parseable provider epoch timestamp that converts to a valid UTC instant. A supplied numeric field must be valid. If supplied volume is negative, supplied high is below low, or supplied last price falls outside a supplied day range, the entire priced snapshot is invalid, returns safe `502`, and is not cached; these cross-field checks apply only when their compared optional fields are present. A timestamp is optional only for a structurally valid, identity-matched no-price `UNAVAILABLE` result.
- **FR-013**: The service MUST calculate `changeAmount = lastPrice - previousClose` and `changePercent = (changeAmount / previousClose) * 100`, then normalize public change fields to two decimal places using `HALF_UP`. If previous close is absent or zero, both are null. A missing or invalid last price is null, never zero.

### Freshness and Unavailable-Data Semantics
- **FR-014**: At response completion, a valid quote is `LIVE` through the default 60-second provider-age threshold and `DELAYED` after that through the default five-minute threshold. A successfully refreshed quote that is already older than 60 seconds is therefore `DELAYED`. A valid retained cached quote older than five minutes and no more than the default 15-minute maximum stale age is `STALE` when refresh failed. A valid no-price provider response also causes an eligible cached quote to be returned as `STALE`, because the refresh did not provide a replacement price; this fallback preserves the cached quote's original `providerTimestampUtc`. A snapshot older than the maximum stale age is not returned as stale. `UNAVAILABLE` means no valid last price can be represented; it is not zero, not delayed, and not stale.
- **FR-015**: The system MUST distinguish: unknown stock (`404`); reachable provider with no valid price and a usable retained cached quote (`200` snapshot with `STALE`, preserving the cached price and source timestamp); reachable provider with no valid price and no usable cached quote (`200` snapshot with `UNAVAILABLE`); stale cached quote during provider failure (`200` snapshot with `STALE`); Yahoo timeout/transient exhaustion/policy/circuit failure with no usable cached quote (`503 PROVIDER_UNAVAILABLE`); Redis/Market Data dependency failure with no usable cached quote (`503 MARKET_DATA_UNAVAILABLE`); shared refresh hard timeout (`503 QUOTE_REFRESH_TIMEOUT`); and invalid/malformed provider response (`502`) in its stable result/error semantics, observability, and frontend states.

### Rate Limiting and Concurrent-Request Behavior

- **FR-016**: All public users and all Market Data instances MUST share one configurable Yahoo request-rate and concurrency policy. Initial Stockastic defaults are two provider requests per second and four concurrent provider requests. When this Market Data provider-protection policy denies a refresh and no usable cache exists, it returns retryable `503 PROVIDER_UNAVAILABLE` with a provider-unavailable safe message. This differs from Gateway edge rate limiting, which returns retryable `429 TOO_MANY_REQUESTS`, includes `Retry-After` when known, and does not invoke Market Data. Configuration values are operational controls, not claims of Yahoo quota; example rates MUST NOT be represented as guaranteed provider limits.
- **FR-017**: Provider calls MUST use a default three-second timeout, retry only transient failures once by default, apply exponential backoff with jitter, and support one Redis-backed circuit shared across Market Data instances. The default retry-backoff cap is one second: absent or malformed `Retry-After` uses jittered exponential backoff capped at one second; valid `Retry-After` is honored only when its delay is at most one second and fits the remaining refresh timeout, otherwise no retry occurs. Five transient failures open the circuit by default and remain open for 30 seconds; while open, refreshes fail fast with retryable `503` and make no provider call. After the open duration, exactly one distributed half-open probe is permitted; a successful probe closes and resets the circuit, while a failed probe reopens it for the configured duration. Non-transient validation, symbol, or malformed-response failures are not retried and do not count toward circuit opening. All defaults are deployment-configurable and may be tuned from runtime evidence.
- **FR-018**: Same-symbol uncached/stale requests MUST use bounded single-flight coordination. The first caller starts one refresh and all later callers join it; no waiter initiates a duplicate provider refresh while Redis flight ownership is healthy. The default shared refresh/join hard timeout is eight seconds and the default flight/global-permit lease is 10 seconds. The leader MUST verify ownership before each provider attempt; ownership loss or Redis unavailability aborts work with retryable `503`, and waiters do not take over. A new request may start a new flight only after the lost lease expires. A cancelled caller detaches only; the shared refresh continues for remaining callers and may populate cache. All joined callers receive the same quote result when the refresh completes. If the shared refresh reaches its configured hard timeout, all waiting callers receive retryable `503 QUOTE_REFRESH_TIMEOUT`. Graceful shutdown cancels active provider work and releases owned flight/permit state in `finally`. On crash/restart, bounded Redis lease expiry releases lost flight/permit state; stranded waiters receive retryable `503`. Different-symbol refreshes remain constrained by the shared global policy. Startup validation requires explicit positive durations/limits and a flight/permit lease greater than the hard timeout.

### Frontend States and Accessibility Expectations

- **FR-019**: The frontend MUST reuse the existing `features/market` API adapter and shared Gateway client. Discovery data MUST expose the canonical public listing code; the frontend MUST route selection to `/market/stocks/{symbol}` using that value (for example, `RELIANCE.NS`), call only the Gateway endpoint, normalize the common error envelope, preserve correlation conventions, and never use a direct Yahoo/service/database fallback. It must not construct listing codes or expose the internal provider namespace.
- **FR-020**: The stock-detail view MUST provide distinct loading, successful initial snapshot, stale/degraded, unavailable, and recoverable provider-error states; show `providerTimestampUtc` and freshness; show previous close/open/high/low only when present; and never render missing values as zero or call a one-time REST result a live stream. Retry is shown only for retryable `429`/`503` error envelopes and disabled while any quote request is in flight. A retry starts one new Gateway request only after the prior request ends; if a server refresh is already active, it joins that flight rather than creating a duplicate.
- **FR-021**: The frontend MUST remain responsive and accessible: semantic quote structure, keyboard operation, visible focus, accessible names, non-color freshness/status cues, meaningful asynchronous announcements, contrast, and a safe retry action where applicable. It MUST use one atomic polite live region and announce once per request/state change: “Loading quote”; then “Quote loaded”, “Quote delayed. As of {timestamp}”, “Quote unavailable. No current price”, or “Quote temporarily unavailable. Retry available.” It MUST not repeat an announcement on rerender or unchanged state. The frontend MUST format UTC `providerTimestampUtc` in fixed `Asia/Kolkata` (IST), regardless of viewer timezone. At 320 CSS pixels and 200% zoom, it MUST stack quote fields vertically with no horizontal page scrolling; last price, freshness/status, source timestamp, and retry action remain visible and operable. Optional OHLC and volume may appear below these essentials or in an expandable “More details” section.

### Security and Gateway Boundary

- **FR-021a**: Quote viewing remains public and browser traffic uses the API Gateway only. The browser never calls Yahoo Finance directly. The Gateway alone returns the public success/error envelope and correlation ID; direct external Market Data service access is deployment/network-blocked, not a public fallback. Investment, order, portfolio, wallet, and other financial actions remain protected by their owning service contracts and do not inherit this public access classification.

### Key Entities

- **Canonical Stock Record**: The Market Data-owned stock-master identity eligible for public quotes only when `status = ACTIVE`, exchange is `NSE` or `BSE`, and its internal provider instrument code maps exactly to the derived public listing code used in the route and cache key.
- **Normalized Quote Snapshot**: The validated public quote shape with canonical identity, optional provider numeric values, provider timestamp, and freshness.
- **Cache Entry**: Rebuildable latest-quote snapshot plus expiration/freshness metadata at `quote:latest:{stock_id}`, retained for the configured stale-fallback window.
- **Refresh Flight**: Bounded, per-symbol shared provider refresh work that callers may join.
- **Provider Protection Policy**: Shared rate, concurrency, timeout, retry, backoff, `Retry-After`, circuit-breaker, and refresh-hard-timeout controls.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In deterministic acceptance fixtures, 100% of selected known stocks display either a clearly timestamped snapshot, a clearly labelled stale/unavailable state, or a safe recoverable error; no result is presented as an unqualified current quote.
- **SC-002**: In cache-hit verification, 100% of fresh snapshot reads avoid a provider call.
- **SC-003**: In same-symbol bursts of 2–50 concurrent uncached/stale requests, each burst produces no more than one provider refresh and every caller completes with the shared result, an explicitly bounded wait result, or the same safe failure.
- **SC-004**: In response-contract tests, 100% of missing last-price/previous-close cases preserve null semantics and never expose zero as a substitute for unavailable data.
- **SC-005**: In frontend, keyboard, and responsive verification, 100% of loading, success, stale, unavailable, and recoverable-error fixtures have distinct text status and, at 320 CSS pixels and 200% zoom, retain visible and operable last price, freshness/status, source timestamp, and applicable retry action without horizontal page scrolling.

## Observability and Safe Logging

- Propagate the Gateway correlation ID across the request, stock resolution, cache coordination, provider call, and response/error mapping.
- Record bounded metrics for cache outcome, refresh outcome, provider request outcome and latency, retry count, circuit state, and unavailable results. Metric labels may use only fixed enumerations such as outcome, freshness, reason, state, and attempt; never use stock symbol, stock ID, correlation ID, or provider payload as a metric label. Retain metrics for 30 days. The required alert names, metric expressions, fixed labels, severity, owner, and recovery conditions are defined in [market-data-alerts.md](./contracts/market-data-alerts.md). Production alert-rule wiring is deployment-owned; the feature must emit the documented metrics and preserve their bounded label set.
- The alert contract MUST cover provider failure rate above 20% for five minutes, circuit open for more than one minute, and sustained Redis coordination failures for five minutes. The owning team is Market Data Operations. Alert evaluation and notification must not require symbol, stock ID, correlation ID, or provider-payload labels.
- Structured logs may include only the per-event `correlationId`, canonical public `listingCode`, safe outcome/reason, bounded attempt count, and freshness as quote identifiers/context. These fields are never metric labels. Do not log stock IDs, internal provider codes, raw Yahoo payloads, request URLs, credentials, Redis credentials/topology, or internal exception details.
- Quote reads are public and read-only, so this story creates no financial/state-change audit record; operational evidence must still be safe and actionable.

## Acceptance Criteria

- [ ] A visitor selects an existing discovery stock, reaches `/market/stocks/{symbol}` using its provider listing code, and receives exactly one initial snapshot through the public Gateway route.
- [ ] A fresh `quote:latest:{stock_id}` hit returns canonical quote data without invoking Yahoo.
- [ ] A miss/stale entry starts or joins one bounded refresh, validates/maps the provider result, caches a valid snapshot, and returns it.
- [ ] Price/previous-close fallback, calculated change fields, null behavior, and provider timestamp preservation follow FR-012 through FR-014.
- [ ] Invalid provider data is neither cached nor represented as a valid quote.
- [ ] Stale cache plus refresh failure returns `STALE` with original timestamp; no usable value produces either approved `UNAVAILABLE` snapshot or the safe `502`/`503` failure according to FR-015.
- [X] A valid no-price provider result returns a usable retained cached quote as `STALE` with its original provider timestamp; with no usable cached quote it returns `UNAVAILABLE`.
- [X] The response includes canonical stock-master `market` separately from `marketStatus`, and the frontend formats source timestamps in fixed `Asia/Kolkata` (IST).
- [ ] A successful `UNAVAILABLE` snapshot returns null `lastPrice`, null `providerTimestampUtc`, `marketStatus: UNKNOWN` unless approved exchange-calendar logic determines otherwise, and never zero as a substitute price.
- [ ] Same-symbol concurrency creates at most one provider refresh; distinct symbols never exceed global provider controls.
- [ ] A Redis-free local-profile integration test proves `503 MARKET_DATA_UNAVAILABLE`, zero Yahoo/provider invocations, and no direct fallback path.
- [ ] A Gateway edge-rate-limit contract test proves the first quote request is allowed and the next request in the configured client window returns `429 TOO_MANY_REQUESTS` with `Retry-After`, the standard Gateway envelope, and zero downstream Market Data invocations.
- [ ] The required production alert contract is documented, maps each alert to emitted bounded metrics, uses fixed-enum labels only, names Market Data Operations as owner, and defines severity and recovery conditions; deployment-owned wiring is not implemented in this story.
- [ ] All callers joined to a refresh receive the same completed result, or retryable `503 QUOTE_REFRESH_TIMEOUT` only when the shared refresh reaches its hard timeout.
- [ ] The screen exposes all required visual/accessible states, avoids zero substitution and live-stream claims, and is usable at the required responsive sizes.
- [ ] No application code, migration, durable quote storage, polling, browser live WebSocket, financial action, or direct browser dependency is included in this story's implementation scope.

## Verification Scenarios

- **Unit**: provider-listing-code validation/resolution; field mapping; price/previous-close fallback; null/zero calculations; timestamp preservation; freshness classification; cache serialization; invalid response rejection; transient/retry classification; rate/concurrency/circuit behavior; same-symbol join rules.
- **Integration**: canonical stock-master lookup; fresh-hit/miss/stale-cache paths; cache rebuild/degraded paths; provider timeout/retry/`Retry-After`; stale-cache recovery; Redis-free fail-closed behavior with zero provider calls; no quote table or migration; distributed coordination behavior across instances.
- **Contract**: Gateway path/access/correlation; required snapshot schema; null semantics; all error-envelope cases; unavailable/stale compatibility; Gateway edge `429` with `Retry-After` and zero downstream invocation; no direct browser provider/service access; frontend adapter compatibility.
- **Operational evidence**: emitted metric names and fixed-enum labels match [market-data-alerts.md](./contracts/market-data-alerts.md); alert thresholds, severity, owner, recovery conditions, and 30-day retention are documented without high-cardinality or sensitive labels.
- **Concurrency and failure**: 2–50 same-symbol callers; concurrent different symbols; wait timeout; circuit open; malformed/mismatched provider response; Redis outage; provider outage with and without stale cache; no retry of permanent failures.
- **Frontend**: selection/navigation; loading; success; optional fields; timestamp/freshness; stale/degraded; unavailable; recoverable retry; no automatic poll/stream assertion; missing fields never shown as zero.
- **Accessibility and responsive**: keyboard traversal, focus, labelled status, screen-reader asynchronous announcements, non-color cues, contrast, 320 CSS pixels, 200% zoom, and controlled overflow only where necessary.

## Assumptions and Unresolved Decisions

### Assumptions

- MD-US-001 provides canonical active/supported stock-master records and approved provider instrument codes; MD-US-002 remains the discovery entry point.
- Yahoo Finance Chart API is an unofficial external, best-effort dependency with no claimed SLA or stable-version guarantee. Before release, the organization must confirm permission to use Yahoo data. Every response is validated and deterministic fixtures/mocks protect mapping against response changes; live Yahoo is not used for verification. Market Data operations owns provider incidents and escalation to an approved replacement-provider decision.
- Numeric thresholds, provider limits, retry counts, timeouts, cache retention, and circuit thresholds remain externalized operational configuration. Their initial Stockastic defaults are specified by FR-009 and FR-014 through FR-017 and may be tuned without representing Yahoo quotas.

### Unresolved Clarifications

No material ambiguities remain within this story's approved scope. Deployment configuration must retain the documented startup invariants for the shared refresh hard timeout and flight lease.

## Traceability and Dependencies

- **Primary**: `docs/userstories/market-data/MD-US-004.md`.
- **Dependencies**: MD-US-001 stock-master seed/reconciliation; MD-US-002 discovery; approved Market Data, API Gateway, Frontend, project-level, and consolidated API contracts; Market Data frontend handoff; UX state and Gateway capability mappings.
- **Follow-on dependencies**: Live provider/browser streams, polling, Redis tick state, history, and freshness expansion remain later Market Data stories and are explicitly excluded here.
