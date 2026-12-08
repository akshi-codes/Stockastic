# Tasks: MD-US-004 — Display Current Quote and Data Timestamp

**Input**: Design documents from `/specs/006-md-us-004-display-current-quote/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [quote-api-v1.md](./contracts/quote-api-v1.md), [quickstart.md](./quickstart.md)

**Tests**: Required by the feature specification. Use deterministic provider/Redis fixtures only; do not call live Yahoo Finance.

**Organization**: Tasks are grouped by user story. Provider-protection work is scheduled first because public quote delivery cannot safely operate without its bounded global policy and same-symbol coalescing.

## Phase 1: Setup and Existing-Contract Alignment

**Purpose**: Confirm existing seams and prepare only the dependencies/configuration needed by the approved Redis cache and Yahoo adapter boundaries.

- [X] T001 Inspect the existing `StockMaster` status/support fields and add the required canonical active/supported internal-provider-code lookup signature only in `services/market-data-service/src/main/java/com/stockastic/marketdata/repository/StockRepository.java`.
- [X] T002 Add the approved Redis client dependency and test support in `services/market-data-service/pom.xml`; do not add a broker, a new database, or an unapproved resilience library.
- [X] T003 Extend the existing `MarketDataProperties` with a nested quote section for fresh-cache TTL, stale retention, LIVE/DELAYED thresholds, refresh hard timeout, provider timeout/retry/backoff, flight wait/lease, global rate/concurrency, and circuit controls in `services/market-data-service/src/main/java/com/stockastic/marketdata/config/MarketDataProperties.java`.
- [X] T004 Add externalized non-secret initial policy defaults—60-second fresh/LIVE, five-minute DELAYED, 15-minute retention, three-second provider timeout, one retry, one-second backoff cap, eight-second refresh/join hard timeout, 10-second flight/permit lease, two requests/second, four concurrency, and five-failure/30-second circuit—and a Redis-free local profile that fails closed without a Yahoo call in `services/market-data-service/src/main/resources/application.yml` and `services/market-data-service/src/main/resources/application-local.yml`.
- [X] T005 [P] Add narrowly scoped cache-key/freshness/error constants in `services/market-data-service/src/main/java/com/stockastic/marketdata/constants/QuoteCacheConstants.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/constants/QuoteErrorConstants.java`.
- [X] T006 [P] Add Yahoo Chart field/path constants in `services/market-data-service/src/main/java/com/stockastic/marketdata/constants/YahooChartConstants.java`.
- [X] T007 [P] Add deterministic quote, malformed-provider, unavailable-provider, stale-cache, and concurrency fixtures under `services/market-data-service/src/test/resources/fixtures/md-us-004/` and `frontend/tests/fixtures/marketQuoteFixtures.js`.
- [X] T008 Verify property binding and every initial policy default without secrets in `services/market-data-service/src/test/java/com/stockastic/marketdata/ConfigurationPropertiesTest.java`.

**Checkpoint**: Existing configuration ownership is preserved (`MarketDataProperties` only); no migration, quote table, or direct-browser dependency is introduced.

---

## Phase 2: Foundational Quote Boundaries

**Purpose**: Establish reusable internal boundaries before any public quote endpoint is assembled.

- [X] T009 [P] Create the internal normalized snapshot/cache-value model and public-listing-code validation/translation boundary, with canonical identity, NSE and BSE ticker validation (including alphabetic BSE tickers such as `AXISBANK.BO`), internal-provider-code translation, nullable decimal provider fields, original provider timestamp, cache metadata, and freshness enum, in `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/response/NormalizedQuoteSnapshot.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/response/QuoteFreshness.java`, and `services/market-data-service/src/main/java/com/stockastic/marketdata/provider/ProviderListingCode.java`.
- [X] T010 [P] Create the public v1 response DTO with exactly the contract fields in `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/response/QuoteResponse.java`.
- [X] T011 [P] Create the cache boundary interface and Redis adapter seam in `services/market-data-service/src/main/java/com/stockastic/marketdata/cache/LatestQuoteCache.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/cache/RedisLatestQuoteCache.java`; confine Redis keys, serialization, TTL, and cache failures to this package. T029 owns the concrete quote serialization/read/write semantics built on this boundary.
- [X] T012 [P] Create the replaceable provider boundary and internal provider read model in `services/market-data-service/src/main/java/com/stockastic/marketdata/provider/MarketQuoteProvider.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/provider/ProviderQuote.java`.
- [X] T013 Create quote-specific safe exceptions and add their stable error-envelope mappings, including `INVALID_SYMBOL`, `STOCK_NOT_FOUND`, malformed-provider 502, and retryable dependency 503 handling, in `services/market-data-service/src/main/java/com/stockastic/marketdata/exception/` and `services/market-data-service/src/main/java/com/stockastic/marketdata/exception/GlobalExceptionHandler.java`.
- [X] T014 Add author/version Javadoc and safety-focused comments to every new Java class created in T009–T013, using the files in `services/market-data-service/src/main/java/com/stockastic/marketdata/{cache,constants,dto,exception,provider}/`.
- [X] T015 Create MockMvc response-envelope and public-route boundary fixtures in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/QuoteApiContractTest.java`. These are contract-test fixtures and may be prepared before the controller exists; execute the request assertions after T033.

**Checkpoint**: The data, cache, provider, and error boundaries exist without a controller calling Redis, Yahoo, or a repository directly.

---

## Phase 3: User Story 3 — Protect the Shared Provider Fairly (Priority: P1)

**Goal**: Same-symbol cache-miss/stale requests share one bounded refresh, while different symbols remain constrained by a shared configurable provider policy across service instances.

**Independent Test**: Run deterministic concurrent requests for one and several symbols, confirm at most one same-symbol provider invocation, bounded waiter results, and global rate/concurrency rejection without a provider burst.

### Tests for User Story 3

- [X] T016 [P] [US3] Add unit tests for atomic per-symbol flight acquisition, join, lease expiry, bounded wait, and safe coordination failure in `services/market-data-service/src/test/java/com/stockastic/marketdata/service/QuoteRefreshCoordinatorTest.java`.
- [X] T017 [P] [US3] Add unit tests for configured global permit defaults, `Retry-After`, transient-only retry, exponential jitter, and five-failure/30-second circuit-open classification in `services/market-data-service/src/test/java/com/stockastic/marketdata/provider/YahooChartQuoteProviderTest.java`.
- [X] T018 [P] [US3] Add Redis-backed concurrent integration tests for 2–50 same-symbol callers, healthy-ownership single refresh, ownership-loss/Redis fail-closed behavior with no waiter takeover, cancelled-waiter detachment, graceful-shutdown release, crash-lease expiry recovery, shared completed result, hard-timeout `QUOTE_REFRESH_TIMEOUT`, and multiple-symbol global limits in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/QuoteRefreshCoordinationIntegrationTest.java`.

### Implementation for User Story 3

- [X] T019 [US3] Implement the bounded quote-refresh coordinator contract in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/QuoteRefreshCoordinator.java`.
- [X] T020 [US3] Implement Redis-backed per-symbol single-flight state, bounded waiter joins, shared global rate/concurrency permits, and circuit state in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/RedisQuoteRefreshCoordinator.java`.
- [X] T021 [US3] Implement the Yahoo Chart HTTP adapter with configured endpoint/timeout, one-second-capped `Retry-After` handling, transient-only bounded retry/backoff/jitter, circuit outcomes, and safe metrics/log context in `services/market-data-service/src/main/java/com/stockastic/marketdata/provider/YahooChartQuoteProvider.java`.
- [X] T022 [US3] Add bounded Micrometer metrics and the A1 production alert contract in `specs/006-md-us-004-display-current-quote/contracts/market-data-alerts.md`: name Market Data Operations as alert-response owner; specify deployment-owned wiring; map provider failures above 20% for five minutes, circuit-open over one minute, and Redis coordination failures for five minutes to the documented metric names, fixed-enum labels, severity/recovery conditions, and 30-day retention. Keep safe structured logs limited to approved per-event correlation ID, public listing code, outcome/reason/attempt/freshness context in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/RedisQuoteRefreshCoordinator.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/provider/YahooChartQuoteProvider.java`.
- [X] T022a [US3] Verify the A1 alert contract in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/MarketDataAlertContractTest.java`: each of `MarketDataProviderFailureRateHigh`, `MarketDataCircuitOpenTooLong`, and `MarketDataRedisCoordinationFailures` maps to emitted metrics; metric names, fixed-enum labels, and 30-day retention match `specs/006-md-us-004-display-current-quote/contracts/market-data-alerts.md`; and no symbol, stock ID, correlation ID, provider payload, URL, credentials, or exception text is emitted as a metric label.
- [X] T023 [US3] Add author/version Javadoc and comments explaining cross-instance safety, provider limits, and sensitive-data redaction to the new coordinator/provider classes in `services/market-data-service/src/main/java/com/stockastic/marketdata/{service,provider}/`.

**Checkpoint**: Provider refreshes are globally bounded and coalesced before any quote endpoint can invoke Yahoo.

---

## Phase 4: User Story 1 — View an Initial Selected-Stock Quote (Priority: P1) 🎯 MVP

**Goal**: A visitor selects a canonical discovery record, reaches the detail route, and sees exactly one timestamped initial Gateway quote snapshot.

**Independent Test**: Select a known active record, verify route navigation uses its provider listing code, assert one Gateway request, full canonical v1 response, and no Yahoo call on a fresh cache hit.

### Tests for User Story 1

- [X] T024 [P] [US1] Add unit tests for public `RELIANCE.NS`/`500228.BO` listing-code validation and internal translation, trim/uppercase exact provider-listing match, priced-quote epoch timestamp validation, active/supported canonical stock resolution, cache-hit selection, timestamp-paired rightmost-tie Yahoo chart-close fallback, two-decimal `HALF_UP` normalization, contradictory-value rejection (negative volume, high below low, or last price outside supplied range), decimal change calculations, and source-time-at-response-completion LIVE/DELAYED classification in `services/market-data-service/src/test/java/com/stockastic/marketdata/service/QuoteServiceTest.java`.
- [X] T025 [P] [US1] Add Redis/PostgreSQL/provider integration tests for fresh hit, miss, validation-failed or stock-master-identity-mismatched cache eviction and refresh, 15-minute retained stale refresh success, validated-cache write, provider timestamp preservation, and no quote migration in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/QuoteRetrievalIntegrationTest.java`.
- [X] T026 [P] [US1] Add public `GET /api/v1/market/quotes/{symbol}` contract, invalid-symbol, not-found, correlation, and Gateway-only security tests in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/QuoteApiContractTest.java`.
- [X] T026a [P] [US1] Add the A3 API Gateway quote-route edge-rate-limit contract test in `services/api-gateway/src/test/java/com/stockastic/gateway/EdgePolicyContractTest.java`: for `/api/v1/market/quotes/{symbol}`, prove the first configured-window request is allowed and the next returns the standard Gateway error envelope with `429 TOO_MANY_REQUESTS` and `Retry-After`, while recording zero downstream Market Data invocations. Keep this as Gateway-owned behavior; Market Data provider-policy denial remains separately `503 PROVIDER_UNAVAILABLE`.
- [X] T027 [P] [US1] Add Market discovery `listingCode` exposure, selection, and URL-encoded canonical listing-code navigation tests in `frontend/tests/integration/marketQuoteNavigation.test.jsx`.
- [X] T028 [P] [US1] Add initial detail request, canonical snapshot render, optional-fields, timestamp/freshness, no-poll/no-WebSocket tests in `frontend/tests/integration/stockDetailQuote.test.jsx`.
- [X] T008a [US1] Add and execute the Redis-free fail-closed integration test after T029–T033 in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/RedisRequiredProfileIntegrationTest.java`. With Redis disabled or unavailable, prove the implemented quote endpoint returns retryable `503 MARKET_DATA_UNAVAILABLE`, the Yahoo/provider mock has zero invocations, and quote retrieval does not bypass the required cache or coordination boundaries.

### Implementation for User Story 1

- [X] T029 [US1] Implement cache serialization/read/write semantics and valid-entry-only storage at `quote:latest:{stock_id}` in `services/market-data-service/src/main/java/com/stockastic/marketdata/cache/RedisLatestQuoteCache.java`.
- [X] T030 [US1] Implement Yahoo Chart payload decoding and validation of identity, finite values, price/previous-close fallbacks, optional fields, currency, and provider timestamp in `services/market-data-service/src/main/java/com/stockastic/marketdata/provider/YahooChartQuoteProvider.java`.
- [X] T031 [US1] Create the quote service contract in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/QuoteService.java`.
- [X] T032 [US1] Implement canonical stock resolution before cache/provider work, cache-hit bypass, bounded refresh orchestration, normalized v1 mapping, decimal change calculation, and LIVE/DELAYED classification in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/QuoteServiceImpl.java`.
- [X] T033 [US1] Add the thin public GET quote controller using `@Validated` path validation and `QuoteService` only in `services/market-data-service/src/main/java/com/stockastic/marketdata/controller/QuoteController.java`.
- [X] T034 [US1] Add server-derived public `listingCode` to `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/response/StockDiscoveryResponse.java` and its mapper, then use it for stock-detail route selection in `frontend/src/features/market/screens/DiscoveryScreen.jsx`; preserve the existing `marketApi.quote` Gateway adapter in `frontend/src/features/market/api.js`.
- [X] T035 [US1] Add quote-state derivation, field formatting/null-display helpers, and user-visible quote text constants in `frontend/src/features/market/state.js` and `frontend/src/features/market/quoteConstants.js`.
- [X] T036 [US1] Replace placeholder quote values with a semantic, one-request initial snapshot presentation in `frontend/src/features/market/screens/StockDetailScreen.jsx`; do not add chart/history/indicator/profile, polling, or WebSocket behavior.
- [X] T037 [US1] Add author/version Javadoc and boundary/safety comments to every new Java class created for US1 in `services/market-data-service/src/main/java/com/stockastic/marketdata/{cache,controller,dto,provider,service}/`.

**Checkpoint**: A fresh cache hit and successful refresh render a canonical, timestamped initial snapshot through the Gateway only.

---

## Phase 5: User Story 2 — Understand Degraded or Unavailable Data (Priority: P1)

**Goal**: Stale, unavailable, malformed-provider, and retryable dependency outcomes are distinct in service behavior and accessible frontend presentation.

**Independent Test**: Exercise stale cache plus refresh failure, reachable no-price response, malformed response, and no-cache dependency failure; verify exact safe status/response state and an accessible retry only where retryable.

### Tests for User Story 2

- [X] T038 [P] [US2] Add unit tests for 5–15 minute STALE fallback, structurally-valid identity-matched no-price UNAVAILABLE null-field/UNKNOWN-status construction, malformed-or-mismatched 502, and no-cache 503 mappings in `services/market-data-service/src/test/java/com/stockastic/marketdata/service/QuoteServiceTest.java`.
- [X] T039 [P] [US2] Add stale-cache/provider-failure, identity-matched reachable-no-price, malformed-or-mismatched-data/no-cache-write, Redis-outage, and shared-circuit open/one-half-open-probe/reset integration tests in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/QuoteDegradationIntegrationTest.java`.
- [X] T040 [P] [US2] Add Market Data response-envelope contract tests for 200 STALE, 200 UNAVAILABLE, safe 502, and deterministic retryable `PROVIDER_UNAVAILABLE`, `MARKET_DATA_UNAVAILABLE`, and `QUOTE_REFRESH_TIMEOUT` 503 mappings in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/QuoteApiContractTest.java`.
- [X] T041 [P] [US2] Add frontend tests for stale/unavailable/retryable-error state mapping and zero-null safety in `frontend/tests/unit/features/market/quoteState.test.js` and `frontend/tests/integration/stockDetailQuote.test.jsx`.
- [X] T042 [P] [US2] Add keyboard, one atomic polite deduplicated live-region announcement checks for loading/success/stale/unavailable/retryable error, non-color-status, 320 CSS-pixel, and 200% zoom checks for degraded quote states, including stacked no-horizontal-scroll reflow with visible/operable price, status, source timestamp, and applicable retry action, in `frontend/tests/accessibility/stockDetailQuote.a11y.test.jsx` and `frontend/tests/accessibility/stockDetailQuoteResponsive.test.jsx`.

### Implementation for User Story 2

- [X] T043 [US2] Extend quote orchestration to return stale cached snapshots with unchanged provider timestamp on refresh failure, valid no-price snapshots as UNAVAILABLE, malformed provider responses as 502, and no-cache dependency failures as retryable 503 in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/QuoteServiceImpl.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/exception/GlobalExceptionHandler.java`.
- [X] T044 [US2] Add explicit degraded-state text, timestamp/freshness formatting, missing-number presentation, and retryability-aware error state helpers in `frontend/src/features/market/state.js` and `frontend/src/features/market/quoteConstants.js`.
- [X] T045 [US2] Render distinguishable stale, unavailable, and recoverable provider-error treatments with semantic status announcements, visible focus, and manual retry only for retryable 429/503 envelopes, disabled during in-flight requests, in `frontend/src/features/market/screens/StockDetailScreen.jsx` and `frontend/src/features/market/market.css`.

**Checkpoint**: No missing value is displayed as zero or implied to be live; retryable failures have a safe recovery action.

---

## Phase 6: Polish and Cross-Cutting Verification

**Purpose**: Verify the completed feature against contracts, safety boundaries, and runnable validation guidance.

- [X] T046 [P] Verify all new Java classes have author/version Javadoc, no vague type names, comments explain non-obvious safety behavior, and reusable literals are in narrow constants modules across `services/market-data-service/src/main/java/com/stockastic/marketdata/`.
- [X] T047 [P] Verify no migration, durable quote table, cross-service schema access, direct browser provider/service/Redis request, polling, or browser WebSocket was added using `services/market-data-service/src/main/resources/db/migration/`, `frontend/src/features/market/`, and `services/market-data-service/src/main/java/com/stockastic/marketdata/`.
- [X] T048 [P] Verify bounded metrics/logging preserve correlation while excluding raw provider payloads, credentials, Redis topology, stack traces, stock IDs/symbols/correlation IDs as metric labels in `services/market-data-service/src/main/java/com/stockastic/marketdata/{cache,provider,service}/`.
- [X] T049 Run backend unit, contract, integration, security, concurrency, and configuration tests with `services/market-data-service/mvnw.cmd test`.
- [X] T050 Run frontend lint, unit/integration/accessibility tests, and production build with `frontend/package.json` commands: `npm run lint`, `npm test`, and `npm run build`.
- [X] T051 Execute every deterministic scenario and guardrail in `specs/006-md-us-004-display-current-quote/quickstart.md`, recording pre-existing failures separately.

## Phase 7: Convergence

- [X] T052 CRITICAL Complete the Yahoo adapter's valid no-price `UNAVAILABLE` mapping and `Retry-After`/remaining-refresh-timeout policy so an over-cap valid delay does not retry; add deterministic boundary tests in `services/market-data-service/src/main/java/com/stockastic/marketdata/provider/YahooChartQuoteProvider.java` and `services/market-data-service/src/test/java/com/stockastic/marketdata/provider/YahooChartQuoteProviderTest.java` per FR-007, FR-012, and FR-017 (missing).
- [X] T053 CRITICAL Complete Redis cross-instance single-flight delivery by materializing a leader result for remote waiters, rechecking flight ownership before each provider attempt, and enforcing exactly one distributed half-open circuit probe; add concurrent ownership-loss, completion, timeout, and probe tests in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/RedisQuoteRefreshCoordinator.java` and `services/market-data-service/src/test/java/com/stockastic/marketdata/{service,integration}/QuoteRefreshCoordinationIntegrationTest.java` per FR-017, FR-018, and SC-003 (partial).
- [X] T054 Enforce complete canonical cache identity validation, including resolved-stock currency, and best-effort eviction before refresh whenever the cached identity mismatches in `services/market-data-service/src/main/java/com/stockastic/marketdata/{cache,service/impl}/` with regression coverage in `services/market-data-service/src/test/java/com/stockastic/marketdata/{service,integration}/QuoteRetrievalIntegrationTest.java` per FR-009 and FR-011 (partial).
- [X] T055 Implement the exact atomic, deduplicated loaded and delayed quote announcements and preserve a valid labelled semantic heading during loading in `frontend/src/features/market/screens/StockDetailScreen.jsx`, with state/a11y tests in `frontend/tests/{integration,accessibility}/stockDetailQuote*.test.jsx` per FR-021 and SC-005 (partial).

---

## Dependencies and Execution Order

### Phase Dependencies

- **Phase 1**: Starts immediately.
- **Phase 2**: Depends on T001–T008; blocks all story implementation.
- **US3 (Phase 3)**: Depends on Phase 2; establishes the safety prerequisite for refreshes.
- **US1 (Phase 4)**: Depends on Phase 2 and T019–T022; it can render safe cache/provider outcomes only after provider protection exists. Execute T008a after T029–T033 establish the quote endpoint, Redis boundary, provider seam, and coordination behavior. T026a is Gateway-owned evidence and does not change Gateway policy implementation.
- **US2 (Phase 5)**: Depends on the quote flow in T032–T036 and adds degradation semantics without changing the public route shape.
- **Phase 6**: Depends on all selected story phases.

### User Story Dependencies

- **US3 (P1)**: Independent provider-protection increment after foundational boundaries.
- **US1 (P1)**: Requires US3’s bounded refresh policy; otherwise quote delivery would violate FR-016–FR-018.
- **US2 (P1)**: Requires US1’s endpoint/screen and extends its safe outcome branches.

### Parallel Opportunities

- T005–T007 may run in parallel after T001–T004 decisions are known.
- T009–T012 and their focused test tasks can run in parallel because they use different files.
- Within US3, T016–T018 can run in parallel; within US1, T024–T028 can run in parallel; within US2, T038–T042 can run in parallel.
- Frontend work T034–T036 can proceed alongside backend endpoint implementation after the response contract is fixed, using deterministic fixtures.

## Parallel Example: User Story 1

```text
T024 — Quote-service unit tests
T025 — Quote retrieval integration tests
T026 — Quote API contract/security tests
T026a — Gateway edge rate-limit contract test
T027 — Discovery navigation tests
T028 — Detail-screen integration tests
```

## Implementation Strategy

### MVP

Complete Phase 1, Phase 2, US3, and US1. Validate the public Gateway-only initial snapshot, canonical identity, fresh-cache bypass, and single bounded refresh before starting degraded-state polish.

### Incremental Delivery

1. Establish configuration, cache/provider boundaries, and safe error model.
2. Deliver provider protection, then the initial quote route and detail view.
3. Add explicit stale/unavailable/recoverable-error behavior and accessibility evidence.
4. Run the full quickstart and quality gates before implementation is considered complete.

## Format Validation

Every implementation task above follows `- [ ] T### [P?] [US#?] Description with file path`. Story labels appear only in user-story phases; `[P]` marks different-file work with no incomplete-task dependency.

## Phase 8: Convergence

- [X] T056 Normalize every successful no-price result to the complete `UNAVAILABLE` shape (including null timestamp/numerics and `UNKNOWN` status), and accept structurally valid no-price payloads with optional market fields; add deterministic adapter/service regression coverage in `services/market-data-service/src/main/java/com/stockastic/marketdata/{provider/YahooChartQuoteProvider.java,service/impl/QuoteServiceImpl.java}` and `services/market-data-service/src/test/java/com/stockastic/marketdata/{provider/YahooChartQuoteProviderTest.java,service/QuoteServiceTest.java}` per FR-003, FR-007, and FR-012 (partial)
- [X] T057 Derive response/cache currency from the resolved canonical stock record and reject or evict cached snapshots that fail complete identity, numeric, and cross-field validation before they can be returned; add cache/service regression coverage in `services/market-data-service/src/main/java/com/stockastic/marketdata/{cache/RedisLatestQuoteCache.java,service/impl/QuoteServiceImpl.java}` and `services/market-data-service/src/test/java/com/stockastic/marketdata/{service/QuoteServiceTest.java,integration/QuoteRetrievalIntegrationTest.java}` per FR-004, FR-009, and FR-011 (partial)
- [X] T058 Materialize and distribute every cross-instance refresh completion, including `UNAVAILABLE` and safe failures, to remote waiters; use the configured shared hard timeout consistently for local and remote joins, and add multi-instance result/failure/timeout tests in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/RedisQuoteRefreshCoordinator.java` and `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/QuoteRefreshCoordinationIntegrationTest.java` per FR-018 and SC-003 (partial)
- [X] T059 Complete the Gateway and Market Data safe error envelopes with generated UTC timestamp and HTTP status while preserving safe fields, correlation, and retryability; add public-route contract coverage in `services/{api-gateway,market-data-service}/src/main/java/**` and `services/{api-gateway,market-data-service}/src/test/java/**` per FR-001 and FR-005 (partial)
- [X] T060 Reset the prior quote on a route-symbol request, retain exactly one atomic polite live region with the specified deduplicated state-change text, and verify retry focus/reflow behavior in `frontend/src/features/market/{screens/StockDetailScreen.jsx,market.css}` and `frontend/tests/{integration,accessibility}/stockDetailQuote*.test.jsx` per FR-020, FR-021, and SC-005 (partial)
- [X] T061 Track active refresh/provider work so graceful shutdown cancels it and releases owned flight/permit state in `finally`, with deterministic shutdown and stranded-waiter coverage in `services/market-data-service/src/main/java/com/stockastic/marketdata/{service/impl/RedisQuoteRefreshCoordinator.java,provider/YahooChartQuoteProvider.java}` and `services/market-data-service/src/test/java/com/stockastic/marketdata/{service,integration}/QuoteRefreshCoordinationIntegrationTest.java` per FR-018 and plan: recovery decision (partial)

## Phase 9: Convergence

- [X] T062 Emit bounded cache-operation and unavailable-result counters with only the documented `outcome`/`freshness` and `reason`/`freshness` labels, respectively; add deterministic metric coverage in `services/market-data-service/src/main/java/com/stockastic/marketdata/{cache/RedisLatestQuoteCache.java,service/impl/QuoteServiceImpl.java}` and `services/market-data-service/src/test/java/com/stockastic/marketdata/{service,integration}/QuoteRetrievalIntegrationTest.java` per FR-007, FR-009, and plan: bounded metric contract (missing)

## Phase 10: Convergence

- [X] T063 Complete the bounded metrics state model: emit the documented cache `stale` outcome, derive refresh freshness from the completed snapshot rather than a fixed `LIVE` value, and represent circuit `closed`, `open`, and `half_open` as state transitions without retaining a false active `open` gauge; centralize fixed metric enum values and add deterministic registry coverage in `services/market-data-service/src/main/java/com/stockastic/marketdata/{cache/RedisLatestQuoteCache.java,service/impl/RedisQuoteRefreshCoordinator.java,constants/QuoteMetricConstants.java}` and `services/market-data-service/src/test/java/com/stockastic/marketdata/{service,integration}/QuoteRefreshCoordinationIntegrationTest.java` per FR-017, FR-018, and plan: bounded metric contract (partial)
- [X] T064 Strengthen alert-metric verification to exercise emitted quote metric names and exact finite label keys/values against the alert contract, including the documented 30-day retention expectation and sensitive-label prohibition, in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/MarketDataAlertContractTest.java` and focused metric tests per T022a and plan: alert verification decision (partial)

## Phase 11: Convergence

- [X] T065 HIGH Replace the source-text-only MD-US-004 frontend navigation, quote-state, accessibility, and responsive checks with executable Vitest coverage for navigation, loading/success/degraded states, retry behavior, atomic announcements, keyboard/focus behavior, and responsive essentials in `frontend/tests/integration/marketQuoteNavigation.test.jsx`, `frontend/tests/integration/stockDetailQuote.test.jsx`, `frontend/tests/accessibility/stockDetailQuote.a11y.test.jsx`, and `frontend/tests/accessibility/stockDetailQuoteResponsive.test.jsx` per FR-019–FR-021 and SC-005 (partial)
- [X] T066 Centralize provider metric outcome/reason values, record provider latency for both successful and failed attempts, and add deterministic registry assertions for provider request, latency, and retry metric names with exact finite labels in `services/market-data-service/src/main/java/com/stockastic/marketdata/constants/QuoteMetricConstants.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/provider/YahooChartQuoteProvider.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/provider/YahooChartQuoteProviderTest.java`, and `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/MarketDataAlertContractTest.java` per T064, FR-017, and plan: bounded metric contract (partial)

## Phase 12: 60-Second Refresh Cooldown

- [X] T067 [US1] Separate provider-refresh eligibility from timestamp freshness; trigger a bounded same-symbol Yahoo attempt after the configurable 60-second cooldown, persist the cooldown in Redis before the attempt so failures are also throttled, preserve active-flight joins, and add deterministic service/coordinator/configuration coverage in `services/market-data-service/src/main/java/com/stockastic/marketdata/{config/MarketDataProperties.java,constants/QuoteCacheConstants.java,service/impl/QuoteServiceImpl.java,service/impl/RedisQuoteRefreshCoordinator.java}` and corresponding tests per FR-011 and FR-014.
- [X] T068 Update the MD-US-004 user story, specification, implementation plan, and quickstart so the 60-second refresh cooldown remains distinct from the 60-second LIVE and five-minute DELAYED display thresholds.

## Phase 13: Review Findings

- [X] T069 Add canonical stock-master `market` to the quote API response, display it from the response, and document the field separately from `marketStatus` in the v1 contract; cover service mapping, response schema, and frontend rendering.
- [X] T070 Fix quote timestamp display to `Asia/Kolkata` (IST) independent of viewer timezone and document/test that policy.
- [X] T071 When a valid no-price provider result arrives, return an eligible cached quote as `STALE` with its unchanged provider timestamp; retain `UNAVAILABLE` when no usable cached quote exists, and cover both paths in service/contract tests.
