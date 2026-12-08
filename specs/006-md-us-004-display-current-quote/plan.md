# Implementation Plan: MD-US-004 — Display Current Quote and Data Timestamp

**Branch**: `feature/MD-US-004-display-current-quote` | **Date**: 2026-09-29 | **Spec**: [spec.md](./spec.md)

## Summary

Deliver one public, read-only selected-stock quote snapshot through `GET /api/v1/market/quotes/{symbol}`. Market Data resolves the URL-encoded public Yahoo listing code (such as `RELIANCE.NS`) against active/supported `market_data.stock_master`, maps it internally to its namespaced provider code, returns a Redis snapshot while its per-symbol 60-second provider-refresh cooldown is active, and otherwise coordinates one bounded Yahoo Chart API refresh per stock. The cooldown is independent from timestamp-derived freshness, applies after failed attempts, and is shared across instances through Redis. The backend validates and normalizes provider data, calculates change values centrally, preserves the provider timestamp, applies configurable shared rate/concurrency/retry/circuit controls, and safely returns stale or unavailable outcomes. The existing Market discovery flow will receive and navigate with the public listing code; the detail screen will render the single Gateway result with explicit accessible loading, success, stale, unavailable, and retryable-error states—without polling or WebSockets.

## Technical Context

**Language/Version**: Java 21 LTS with Spring Boot 4.x; JavaScript/JSX with React 18 and Vite 5.

**Primary Dependencies**: Spring MVC, Spring Data JPA, Spring Security, Bean Validation, Actuator/Micrometer, Spring Data Redis/Lettuce for approved Redis cache and coordination, JDK `HttpClient` or the approved Spring HTTP client for Yahoo, React Router, Axios Gateway client, Vitest.

**Storage**: Read-only PostgreSQL `market_data.stock_master`; Redis rebuildable `quote:latest:{stock_id}` snapshots and bounded distributed coordination. Redis is required for deployed quote retrieval; an intentionally Redis-free local profile fails closed with retryable `503 MARKET_DATA_UNAVAILABLE` and no Yahoo call. No quote table, migration, or durable quote write.

**Testing**: JUnit/Spring Boot test/MockMvc/Rest Assured plus deterministic provider and Redis fixtures; Vitest frontend unit/integration/accessibility tests; Maven wrapper and `npm run lint`, `npm test`, `npm run build`.

**Target Platform**: Existing Market Data JVM deployment behind Spring Cloud Gateway; modern browsers supported by the React application.

**Project Type**: Multi-service web application: Market Data service plus Market frontend feature.

**Performance Goals**: Fresh cache reads make no provider request; 2–50 same-symbol cache-miss/stale callers start at most one refresh; every caller completes with the shared result, configured wait expiry, or one safe failure.

**Constraints**: Gateway-only browser traffic; public read only; provider timestamps are never fabricated; cache/coordination loss cannot create an unbounded burst; initial policy defaults are a 60-second per-symbol provider-refresh cooldown, 60-second fresh TTL/LIVE threshold, five-minute DELAYED threshold, 15-minute stale retention, three-second provider timeout, one retry, two requests/second, four concurrent requests, and five-failure/30-second circuit behavior; bounded timeout/retry/backoff with jitter and `Retry-After`; no direct Yahoo/Redis/browser-service access, polling, WebSocket, migration, durable quote state, financial action, or secret/raw-payload logging. Defaults are tunable Stockastic policy, not Yahoo quotas.

**Scale/Scope**: One Market capability (MD-005), one existing detail route, one initial REST request per route entry, canonical active/supported stock-master records only, and global provider controls shared across all Market Data instances.

## Constitution Check

**Pre-design: PASS.**

- Traceability: MD-US-004, its clarified feature specification, Market Data/Gateway/Frontend contracts, UX-state contract, and this plan identify every behavior.
- Ownership: Market Data owns canonical resolution, provider adaptation, normalization, required Redis state, freshness, provider-policy denial, and the bounded metric contract; Market Data Operations owns production alert response. PostgreSQL stock master remains its only durable read. Gateway owns public routing, correlation, and edge rate limiting; frontend owns presentation.
- Boundary/security: the Gateway-only public MD-005 route remains read-only; correlation is propagated; provider/Redis credentials and raw payloads stay server-side; no financial/state-change audit event applies.
- Recovery: provider and Redis paths are bounded; Redis absence fails closed without a provider fallback; stale snapshots have explicit fallback semantics; no migration or financial/idempotent workflow is introduced.
- Quality: backend unit/integration/contract/security/concurrency/failure evidence, Gateway edge-policy evidence, alert-contract evidence, and frontend state/accessibility/responsive evidence are planned.
- Platform: backend additions target Java 21 LTS and existing Spring Boot 4.x conventions.

**Post-design: PASS.** The design uses only approved Market Data Redis cache/coordination responsibilities, versioned `v1` Gateway capability, Gateway-owned edge limiting, service-owned provider-policy error/freshness semantics, and no cross-service/database ownership violation. Adding the Redis client support is an implementation dependency necessary to realize the already approved Redis contract; it does not introduce a new service, broker, or durable store.

## Project Structure

```text
specs/006-md-us-004-display-current-quote/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── quote-api-v1.md
│   └── market-data-alerts.md
└── tasks.md                         # created later by speckit-tasks

services/market-data-service/
├── src/main/java/com/stockastic/marketdata/
│   ├── controller/QuoteController.java
│   ├── dto/response/QuoteResponse.java
│   ├── service/QuoteService.java
│   ├── service/QuoteRefreshCoordinator.java
│   ├── service/impl/QuoteServiceImpl.java
│   ├── service/impl/RedisQuoteRefreshCoordinator.java
│   ├── provider/MarketQuoteProvider.java
│   ├── provider/YahooChartQuoteProvider.java
│   ├── cache/LatestQuoteCache.java
│   ├── cache/RedisLatestQuoteCache.java
│   ├── config/MarketDataProperties.java             # extend existing quote settings
│   ├── constants/QuoteCacheConstants.java
│   ├── constants/YahooChartFieldConstants.java
│   ├── exception/...
│   └── repository/StockRepository.java              # extend read lookup only
└── src/test/java/com/stockastic/marketdata/{contract,integration,service,provider,...}

frontend/
├── src/features/market/
│   ├── api.js                                       # existing Gateway adapter
│   ├── state.js                                     # quote-state/error helpers
│   ├── quoteConstants.js
│   ├── screens/DiscoveryScreen.jsx
│   └── screens/StockDetailScreen.jsx
└── tests/{unit,integration,accessibility}/features/market/
```

**Structure Decision**: Extend the Market Data service and `frontend/src/features/market` only. Keep the controller thin; use `cache/` as the dedicated Redis snapshot/cache boundary because cache storage concerns are expected to grow. Keep quote-refresh coordination with the quote service because it governs one quote-refresh workflow rather than cache data; move it later only if it becomes reusable across features. Keep the one Yahoo implementation directly under `provider/`; a nested vendor folder is not warranted. Extend existing `MarketDataProperties` rather than creating a parallel configuration-properties class. Keep one-screen request state local to `StockDetailScreen.jsx`; quote presentation does not require separate planned `QuoteSnapshot` or `QuoteStatus` files. Reuse the existing Gateway client, `marketApi.quote`, `AsyncState`, design tokens, and route registry rather than creating a gateway proxy, global Redux state, or a new service.

## Design Approach

1. Validate and normalize the decoded public listing code, then resolve an active/supported `StockMaster` and its internal `providerInstrumentCode` before any cache or provider operation. Invalid input is `400 INVALID_SYMBOL`; unknown/inactive/unsupported is `404 STOCK_NOT_FOUND`.
2. Read `quote:latest:{stock_id}` via `LatestQuoteCache`. A valid snapshot returns directly while the Redis-backed per-symbol provider-refresh cooldown is active. After 60 seconds, the next request joins or starts a refresh, even when source-age classification is `DELAYED`. The cooldown marker is set before attempting Yahoo, including attempts that fail; active same-symbol flights still coalesce. The quote entry remains retained for up to 15 minutes for stale fallback. A cached entry is a normalized internal value with its original provider UTC time and cache/freshness metadata—not a durable record.
3. Redis is mandatory for all quote retrieval: cache reads and bounded per-stock distributed flights use Redis. In the explicit Redis-free local profile, or after a Redis cache/coordination failure with no usable snapshot, return retryable `503 MARKET_DATA_UNAVAILABLE`; make no Yahoo/provider call and do not bypass cache or coordination. Otherwise every waiter joins the same flight and receives its completed result, or retryable `503 QUOTE_REFRESH_TIMEOUT` only when the shared refresh reaches its hard timeout.
4. The flight acquires a shared Redis-backed global rate/concurrency permit, checks circuit state, then calls `MarketQuoteProvider`. The Yahoo adapter uses a configured base URL and bounded request timeout, accepts `Retry-After`, retries transient transport/5xx/429 outcomes only with capped exponential jitter, and records circuit failures. Market Data provider rate/concurrency/circuit denial maps to retryable `503 PROVIDER_UNAVAILABLE` when no usable quote exists; Gateway edge limiting is separate and returns `429 TOO_MANY_REQUESTS` before Market Data is invoked.
5. Validate provider identity, finite numerics, price fallback (`regularMarketPrice`, then latest valid close), previous-close fallback, timestamp, and optional fields. A reachable valid identity with no usable price returns a usable cached quote within stale retention as `STALE`, preserving its cached price and original provider timestamp; without a usable cached quote it produces the successful `UNAVAILABLE` snapshot with null `lastPrice`/timestamp and `marketStatus: UNKNOWN` unless approved calendar logic determines its state. Malformed/incomplete/mismatched data produces safe `502` and is not cached. Calculate change in the service using decimal-safe values; absent/zero previous close yields null change fields.
6. Cache a valid normalized snapshot with configured TTL and release/complete the flight. If refresh fails and the prior cached snapshot is usable, return it with `STALE` and its unchanged `providerTimestampUtc`. Emit the fixed-enum metrics in `contracts/market-data-alerts.md`, retain them for 30 days, and use safe structured logs with correlation context. Market Data Operations owns the documented production alert response; deployment owns alert-rule wiring and notification routing.
7. Extend discovery data with a server-derived public `listingCode`; on selection navigate to `/market/stocks/{encodeURIComponent(listingCode)}`. Return canonical stock-master `market` (`NSE`/`BSE`) separately from session `marketStatus`. The detail screen makes exactly one initial `marketApi.quote(symbol)` request per route-symbol change, aborts/ignores obsolete request completion, renders returned data, formats UTC provider timestamps in fixed `Asia/Kolkata` (IST), and offers manual retry only for retryable failures. It opens neither a WebSocket nor a poller.

## Planned Work and Verification Scope

- Add narrowly named backend DTOs, service/provider/cache interfaces and implementations, quote-refresh coordinator types under `service/`, additions to existing `MarketDataProperties`, exception-to-safe-envelope mappings, and constants modules. Every new Java class has Javadoc with `@author Stockastic Team` and `@version 1.0`; comments explain cache fallback, provider validation, or coordination safety rather than restating statements.
- Extend repository querying only for canonical active/supported stock resolution; controllers do not access repositories, Redis, or Yahoo directly. No SQL string is expected; if one becomes necessary it belongs only in repository `SqlConstants`.
- Add configuration for quote cache TTL, the 60-second per-symbol provider-refresh cooldown, live/delayed/stale thresholds, join wait, distributed-flight TTL, provider timeout/retries/backoff, shared rate/concurrency, and circuit thresholds. The refresh cooldown is not a Yahoo quota; it limits repeat attempts after success or failure. Defaults are operational controls, not assertions of Yahoo quota; secrets remain externalized.
- Keep the production alert contract at `specs/006-md-us-004-display-current-quote/contracts/market-data-alerts.md`. Market Data emits the documented bounded metrics; Market Data Operations owns production alert response, while deployment owns evaluator syntax, wiring, notification routing, and dashboards. The contract requires: provider failures above 20% of provider attempts for five continuous minutes (`MarketDataProviderFailureRateHigh`); `stockastic_market_quote_circuit_state{state="open"}` for more than one minute (`MarketDataCircuitOpenTooLong`); and non-zero Redis coordination-failure rate for five continuous minutes (`MarketDataRedisCoordinationFailures`). It fixes metric names, finite labels (`outcome`, `reason`, `attempt`, `freshness`, and `state` only where documented), severity/recovery conditions, 30-day retention, and prohibits identifier/sensitive labels. Verification maps every alert to emitted metrics, checks the fixed-label vocabulary and retention configuration, and proves no high-cardinality or sensitive labels are emitted.
- Redis is a required quote-retrieval dependency, not an optional cache. Add `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/RedisRequiredProfileIntegrationTest.java` to prove the Redis-free local profile returns `503 MARKET_DATA_UNAVAILABLE`, records zero Yahoo/provider invocations, and has no direct cache/coordination bypass.
- The API Gateway owns edge rate limiting and `429 TOO_MANY_REQUESTS` behavior. Market Data owns Yahoo provider-policy denial and returns `503 PROVIDER_UNAVAILABLE` when no usable cache exists. This feature adds, but does not implement Gateway policy changes for, `services/api-gateway/src/test/java/com/stockastic/gateway/EdgePolicyContractTest.java`: for `/api/v1/market/quotes/{symbol}`, prove the first configured-window request is allowed and the next is rejected with the standard Gateway envelope, `429 TOO_MANY_REQUESTS`, `Retry-After`, and zero downstream Market Data invocations.
- Reconcile the legacy story example (`price`, `change`, `dayHigh`, `sourceTime`, `market`) to the clarified v1 schema (`lastPrice`, `changeAmount`, `high`, `providerTimestampUtc`, `marketStatus`) and use canonical stock `name` instead of the older public `exchange` field. Do not expose aliases in the endpoint.
- Replace only the quote-related placeholder detail content. Defer history/chart, indicators, profile enrichment, market-cap fields, automatic updates, and stream UI to their owning stories.
- Required evidence: service unit tests for validation, normalization, null/decimal calculations, thresholds, cache selection, retry classification, rate/concurrency/circuit behavior, and coalescing; Redis/PostgreSQL/provider integration tests for hit/miss/stale/failure/Redis loss and concurrent callers; `RedisRequiredProfileIntegrationTest` for the Redis-free fail-closed case; MockMvc/Gateway contract and correlation/security tests; `EdgePolicyContractTest` for Gateway edge `429`/`Retry-After` and zero downstream calls; frontend navigation/API/state/a11y/responsive tests; alert-contract verification for all three alert conditions, metric names, fixed enums, 30-day retention, and redaction; and no-migration verification.

## Complexity Tracking

No constitution violations or approved exceptions. A1--A3 add verification and ownership detail only: they do not expand the feature, relax the Redis prerequisite, introduce a Gateway implementation change, migration, polling, or WebSocket behavior.
