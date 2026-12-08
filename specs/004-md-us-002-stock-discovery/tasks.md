# Tasks: MD-US-002 — Active Stock Discovery

**Input**: Design documents from `specs/004-md-us-002-stock-discovery/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/market-stock-discovery-v1.md`, and `quickstart.md`

**Tests**: Included because MD-US-002 explicitly requires unit, repository, contract, integration, security, accessibility, and regression evidence.

**Organization**: Tasks are grouped by user story. User Story 1 is the MVP foundation; User Stories 2–4 extend it with independently testable increments.

## Phase 1: Setup

**Purpose**: Establish the approved contract/configuration inputs and fixture baseline without changing runtime behavior.

- [X] T001 [P] Record the MD-US-002 contract decisions, approved query names, public access classification, and exclusions in `specs/004-md-us-002-stock-discovery/contracts/market-stock-discovery-v1.md`
- [X] T002 [P] Add deterministic active/inactive and search/filter fixture expectations to `services/market-data-service/src/test/resources/fixtures/md-us-002-stock-discovery.json`
- [X] T003 [P] Add deterministic Gateway response/error fixture expectations to `frontend/tests/fixtures/marketStockDiscoveryFixtures.js`
- [X] T004 Confirm the shared page default, maximum page size, approved sort allow-list, and final response property names in `contracts/consolidated-api-contracts-v1.md`, `contracts/services/market-data-service.md`, and `specs/004-md-us-002-stock-discovery/contracts/market-stock-discovery-v1.md`; document any approved values in `services/market-data-service/src/main/resources/application.yml`

---

## Phase 2: Foundational

**Purpose**: Create shared bounded-query, response, validation, and error foundations required by all user stories.

**Checkpoint**: Foundational contract and model boundaries are ready; story work can proceed in dependency order.

- [X] T005 [P] Define the validated discovery request DTO for `q`, `exchange`, `market`, `sector`, `sort`, `page`, and `pageSize` in `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/request/StockDiscoveryRequest.java`
- [X] T006 [P] Define the paginated discovery response DTO and page metadata in `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/response/StockDiscoveryResponse.java`
- [X] T007 [P] Add feature-scoped backend query, sort, pagination, error-code, and message constants in `services/market-data-service/src/main/java/com/stockastic/marketdata/constants/StockDiscoveryConstants.java`
- [X] T008 [P] Add feature-scoped frontend query keys, approved values, state labels, and safe user-facing messages in `frontend/src/features/market/discoveryConstants.js`
- [X] T009 Extend the central safe error mapping for discovery validation and unavailable outcomes in `services/market-data-service/src/main/java/com/stockastic/marketdata/exception/GlobalExceptionHandler.java`
- [X] T010 Extend the Market Data service interface with the bounded discovery operation while preserving the existing identifier lookup in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/StockService.java`
- [X] T011 Extend the frontend market API adapter signature to accept an approved discovery query and serialize only Gateway query parameters in `frontend/src/features/market/api.js`
- [ ] T012 [P] Add the MD-US-002 capability/route contract assertion for public Gateway access in `frontend/tests/contract/marketStockDiscoveryCapability.test.js`

---

## Phase 3: User Story 1 — Find Active Stocks (Priority: P1) — MVP

**Goal**: Investors can request and search the active supported catalogue by symbol or name and receive only approved discovery fields.

**Independent Test**: With active and inactive fixtures, submit initial and normalized symbol/name searches and confirm active-only bounded result items, empty results, and safe malformed-input handling.

### Tests for User Story 1

- [ ] T013 [P] [US1] Add service unit tests for trimming, blank-as-absent behavior, safe case normalization, symbol/name matching, and active-only filtering in `services/market-data-service/src/test/java/com/stockastic/marketdata/StockDiscoveryServiceTest.java`
- [ ] T014 [P] [US1] Add repository integration tests for active-only symbol/name matching and bounded projection results in `services/market-data-service/src/test/java/com/stockastic/marketdata/repository/StockDiscoveryRepositoryIntegrationTest.java`
- [ ] T015 [P] [US1] Add public route contract tests for discovery fields, empty results, correlation IDs, and safe malformed-search errors in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/StockDiscoveryContractTest.java`
- [ ] T016 [P] [US1] Add Gateway-to-Market-Data integration coverage for the canonical stock-list route and seeded active/inactive records in `services/market-data-service/src/test/java/com/stockastic/marketdata/integration/StockDiscoveryIntegrationTest.java`
- [ ] T017 [P] [US1] Add frontend API mapping tests for the canonical Gateway path, search serialization, response field mapping, and exclusion of quote/detail fields in `frontend/tests/unit/features/market/discoveryApi.test.js`

### Implementation for User Story 1

- [X] T018 [US1] Implement the active-stock projection and symbol/name predicate in `services/market-data-service/src/main/java/com/stockastic/marketdata/repository/StockRepository.java`
- [X] T019 [US1] Implement search normalization, active-supported enforcement, bounded request defaults, and response mapping in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/StockServiceImpl.java`
- [X] T020 [US1] Map active-stock projection values to the approved discovery item shape in `services/market-data-service/src/main/java/com/stockastic/marketdata/mapper/StockMapper.java`
- [X] T021 [US1] Add the canonical collection GET handler while preserving `GET /api/v1/market/stocks/{id}` in `services/market-data-service/src/main/java/com/stockastic/marketdata/controller/StockController.java`
- [X] T022 [US1] Replace fixture-only discovery rows with Gateway-backed active-stock result presentation in `frontend/src/features/market/screens/DiscoveryScreen.jsx`
- [X] T023 [US1] Add local discovery query/result state helpers for initial, loading, success, and empty states in `frontend/src/features/market/state.js`

**Checkpoint**: US1 independently supports active catalogue search, active-only results, approved discovery fields, and valid empty results without detail or quote behavior.

---

## Phase 4: User Story 2 — Narrow and Order Results (Priority: P1)

**Goal**: Investors can apply approved exchange, market, and sector filters and allow-listed sorting with deterministic ordering.

**Independent Test**: Apply each approved filter and sort direction, repeat tied-sort requests, and submit unsupported values; confirm matching active results, stable order, and safe validation outcomes.

### Tests for User Story 2

- [ ] T024 [P] [US2] Add service unit tests for approved exchange, market, and sector allow-lists and unsupported-value rejection in `services/market-data-service/src/test/java/com/stockastic/marketdata/StockDiscoveryServiceTest.java`
- [ ] T025 [P] [US2] Add service unit tests for allow-listed sort fields/directions and stable stock-ID tie-breaking in `services/market-data-service/src/test/java/com/stockastic/marketdata/StockDiscoveryServiceTest.java`
- [ ] T026 [P] [US2] Add repository integration tests for combined filters, controlled ordering, and tied primary sort values in `services/market-data-service/src/test/java/com/stockastic/marketdata/repository/StockDiscoveryRepositoryIntegrationTest.java`
- [ ] T027 [P] [US2] Add contract tests for unsupported filters, `marketCap`/`priceRange`, invalid sort values, and safe field errors in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/StockDiscoveryContractTest.java`
- [ ] T028 [P] [US2] Add frontend query-state tests for filter/sort serialization and first-page reset after search/filter/sort changes in `frontend/tests/unit/features/market/discoveryState.test.js`

### Implementation for User Story 2

- [X] T029 [US2] Implement approved exchange, market, sector, sort-field, and sort-direction validation in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/StockServiceImpl.java`
- [X] T030 [US2] Implement controlled filter predicates, allow-listed ordering, and stock-ID tie-breaking without client-provided query expressions in `services/market-data-service/src/main/java/com/stockastic/marketdata/repository/StockRepository.java`
- [X] T031 [US2] Add accessible filter and sort controls using existing shared UI primitives and feature constants in `frontend/src/features/market/screens/DiscoveryScreen.jsx`
- [X] T032 [US2] Render only contract-approved discovery fields and expose current filter/sort state through accessible labels/status announcements in `frontend/src/features/market/screens/DiscoveryScreen.jsx`

**Checkpoint**: US1 and US2 independently support active search plus approved filters and deterministic sorting; unsupported values are rejected safely.

---

## Phase 5: User Story 3 — Move Through Bounded Result Pages (Priority: P1)

**Goal**: Investors can move through bounded 1-based pages with truthful metadata and safe invalid-page handling.

**Independent Test**: Request first, middle, last, and out-of-range pages with valid, invalid, and excessive page sizes; confirm bounded items and accurate metadata.

### Tests for User Story 3

- [ ] T033 [P] [US3] Add service unit tests for 1-based page validation, contract-owned defaults, maximum page size, page metadata, and out-of-range empty pages in `services/market-data-service/src/test/java/com/stockastic/marketdata/StockDiscoveryServiceTest.java`
- [ ] T034 [P] [US3] Add repository integration tests for page boundaries, total counts, no unbounded retrieval, and deterministic cross-page ordering in `services/market-data-service/src/test/java/com/stockastic/marketdata/repository/StockDiscoveryRepositoryIntegrationTest.java`
- [ ] T035 [P] [US3] Add contract tests for page/pageSize query names, metadata, zero/negative/malformed values, and excessive page size errors in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/StockDiscoveryContractTest.java`
- [ ] T036 [P] [US3] Add frontend pagination-state tests for page transitions, previous/next availability, metadata mapping, and page reset after criteria changes in `frontend/tests/unit/features/market/discoveryPagination.test.js`

### Implementation for User Story 3

- [X] T037 [US3] Implement bounded page query, total count, total page calculation, and previous/next metadata in `services/market-data-service/src/main/java/com/stockastic/marketdata/repository/StockRepository.java`
- [X] T038 [US3] Enforce contract-owned page defaults and maximums and map valid out-of-range results to empty pages in `services/market-data-service/src/main/java/com/stockastic/marketdata/service/impl/StockServiceImpl.java`
- [X] T039 [US3] Add semantic pagination controls using existing pagination primitives and local page state in `frontend/src/features/market/screens/DiscoveryScreen.jsx`
- [X] T040 [US3] Add page metadata and previous/next state mapping to the discovery state helpers in `frontend/src/features/market/state.js`
- [ ] T041 [US3] Evaluate representative stock-discovery query plans and add an owner-local migration only if evidence requires an index in `services/market-data-service/src/main/resources/db/migration/V5__support_stock_discovery_pagination.sql`

**Checkpoint**: US1–US3 provide active search, approved filtering/sorting, and bounded deterministic pagination without loading an unbounded collection.

---

## Phase 6: User Story 4 — Understand Request State and Recover Safely (Priority: P2)

**Goal**: Investors receive distinct accessible request states and safe recovery actions across the complete discovery journey.

**Independent Test**: Exercise loading, success, empty, validation, denied, unavailable, and unexpected-failure scenarios at supported responsive sizes and verify distinct accessible content and recovery paths.

### Tests for User Story 4

- [ ] T042 [P] [US4] Add frontend state-rendering tests for loading, success, empty, validation, denied, unavailable, and failure outcomes in `frontend/tests/unit/features/market/discoveryStates.test.jsx`
- [ ] T043 [P] [US4] Add frontend accessibility tests for labels, keyboard operation, focus visibility, semantic result structure, associated errors, announcements, and non-color cues in `frontend/tests/accessibility/marketDiscovery.a11y.test.jsx`
- [ ] T044 [P] [US4] Add responsive discovery acceptance coverage for 320 CSS pixels and 200% zoom requirements in `frontend/tests/accessibility/marketDiscoveryResponsive.test.jsx`
- [ ] T045 [P] [US4] Add backend safe-error and correlation/redaction tests for validation, denied, unavailable, and unexpected failures in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/StockDiscoveryErrorContractTest.java`

### Implementation for User Story 4

- [X] T046 [US4] Map normalized Gateway errors and retryability to discovery request states without exposing internal details in `frontend/src/features/market/state.js`
- [X] T047 [US4] Compose shared `AsyncState`, `EmptyState`, `ErrorState`, and status-announcement behavior for all discovery outcomes in `frontend/src/features/market/screens/DiscoveryScreen.jsx`
- [X] T048 [US4] Apply existing Stockastic brand tokens from `frontend/src/design/tokens.css`, approved assets, semantic table/control structure, visible focus, and responsive layout rules to the discovery surface in `frontend/src/features/market/screens/DiscoveryScreen.jsx`
- [X] T049 [US4] Preserve public Gateway access, safe correlation behavior, and redacted diagnostics for the collection route in `services/market-data-service/src/main/java/com/stockastic/marketdata/config/SecurityConfig.java` and `services/market-data-service/src/main/java/com/stockastic/marketdata/exception/GlobalExceptionHandler.java`

**Checkpoint**: All required request states are distinct, accessible, recoverable where appropriate, and remain display-only.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Validate the complete feature against the approved contract, quality gates, and scope boundaries.

- [ ] T050 [P] Add regression assertions that existing stock identity, Gateway capability, and unrelated Market Data routes remain compatible in `services/market-data-service/src/test/java/com/stockastic/marketdata/MarketDataIntegrationTest.java` and `frontend/tests/contract/gatewayCapabilityMapping.test.js`
- [ ] T051 [P] Add scope-guard tests that discovery never requests quote/history/indicator endpoints, opens a display stream, selects a stock, or creates a detail link in `frontend/tests/contract/marketDiscoveryScope.test.js`
- [ ] T052 [P] Add safe-query/logging assertions for bounded filter metadata, correlation IDs, no secrets, and no raw query expressions in `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/StockDiscoverySecurityTest.java`
- [ ] T053 Run the feature quickstart and record backend, Gateway, frontend, accessibility, and responsive evidence in `specs/004-md-us-002-stock-discovery/quickstart.md`
- [ ] T054 Run `./mvnw test` from `services/market-data-service` and `npm run lint`, `npm test`, and `npm run build` from `frontend`, recording existing failures rather than suppressing them in `specs/004-md-us-002-stock-discovery/quickstart.md`
- [ ] T055 Review the implementation against the MD-US-002 requirements checklist and requirements-quality checklist in `specs/004-md-us-002-stock-discovery/checklists/requirements.md` and `specs/004-md-us-002-stock-discovery/checklists/api-ux.md`
- [ ] T056 [P] Conduct a usability evaluation with 5 representative investor-persona participants completing 4 seeded-stock discovery workflows each—initial catalogue scan, symbol/name search, approved filter/sort use, and page navigation—recording 20 total attempts, task success without detail navigation or external search, and per-attempt completion time in `specs/004-md-us-002-stock-discovery/usability-evidence.md`; require at least 19/20 successful attempts (95%) for SC-004
- [ ] T057 [P] Execute a representative Gateway stock-search workload of at least 1,000 requests across initial, symbol/name search, exchange/market/sector filter, sort, first-page, middle-page, last-page, empty-result, and validation scenarios against the seeded catalogue; record request mix, environment, sample count, p95 latency, and pass/fail evidence in `specs/004-md-us-002-stock-discovery/performance-evidence.md`, requiring p95 under 1 second for SC-001

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 Setup**: No dependencies; establishes shared fixture and contract inputs.
- **Phase 2 Foundational**: Depends on Setup; blocks all story implementation.
- **Phase 3 US1**: Depends on Foundational; delivers the MVP active-search slice.
- **Phase 4 US2**: Depends on US1’s collection query and response foundation; adds filters and sorting.
- **Phase 5 US3**: Depends on US2’s controlled ordering; adds bounded pagination and metadata.
- **Phase 6 US4**: Depends on the response/error shapes from US1–US3; adds complete state and accessibility coverage.
- **Phase 7 Polish**: Depends on all desired stories.

### User Story Dependencies

- **US1 (P1)**: Depends only on Foundational; independently delivers active symbol/name discovery.
- **US2 (P1)**: Depends on US1’s discovery request/response path but remains independently testable with the same endpoint and filter fixtures.
- **US3 (P1)**: Depends on US2’s deterministic ordering so records cannot move unpredictably between pages.
- **US4 (P2)**: Depends on US1–US3 response/error shapes; it is independently testable using deterministic state fixtures.

### Parallel Opportunities

- T001–T003 can run in parallel; T004 depends on contract review.
- T005–T008 and T012 can run in parallel; T009–T011 depend on the agreed DTO/constant boundary.
- Within US1, T013–T017 are parallel test authoring tasks; T018–T020 are parallel only after the repository projection shape is agreed.
- Within US2, T024–T028 are parallel test authoring tasks; T031–T032 can proceed in parallel with backend T029–T030 after the query contract is fixed.
- Within US3, T033–T036 are parallel test authoring tasks; T039–T040 can proceed in parallel with backend T037–T038.
- Within US4, T042–T045 are parallel test authoring tasks; T046–T049 can be split between frontend and backend owners.
- T050–T052 can run in parallel after the story checkpoints; T053–T055 are final validation tasks; T056 and T057 can run in parallel as independent evidence activities after the implementation is stable.

## Implementation Strategy

### MVP First (User Story 1 only)

1. Complete Setup and Foundational phases.
2. Complete US1 active-only search and discovery response.
3. Run the US1 checkpoint and Gateway contract evidence.
4. Stop for review/demo before adding filters, sorting, pagination, or expanded state polish.

### Incremental Delivery

1. Setup + Foundational → shared contract boundary.
2. US1 → active catalogue search MVP.
3. US2 → approved filters and deterministic sorting.
4. US3 → bounded pagination and metadata.
5. US4 → complete recovery/accessibility states.
6. Polish → regression, security, quickstart, and quality-gate evidence.

### Parallel Team Strategy

After Foundational completion, one backend/frontend pair can deliver US1, a second pair can prepare US2 tests and controls, and a third pair can prepare US3 pagination tests. US2 and US3 implementation merge only after the shared collection contract and deterministic ordering rules are stable. US4 state/accessibility work can proceed against fixture contracts once response/error shapes are frozen.

## Notes

- Every task has a checkbox, sequential ID, required story label where applicable, and concrete file path.
- `[P]` is used only where tasks can be performed in different files without an incomplete-task dependency.
- No task adds stock selection, detail navigation, quotes, history, indicators, charts, graphs, mutations, provider calls, Redis, events, or WebSockets.
- If the query-plan gate finds no index need, T041 is closed as not applicable with evidence rather than creating a speculative migration.

## Phase 8: Convergence

The following tasks were identified by comparing the current implementation with the approved specification, plan, constitution, and completed implementation pass.

- [X] T058 Enforce the approved exchange, market, sector, sort-field, and sort-direction allow-lists in the backend and provide complete corresponding frontend controls per FR-004/FR-005 and US2/AC3 (partial)
- [X] T059 Add strict discovery request/query validation, reject unsupported query names and malformed values, and return safe field-level validation errors per FR-007/FR-015 and US3/AC3 (partial)
- [X] T060 Add explicit discovery criteria/status announcements, associated validation messaging, visible-focus assertions, and responsive keyboard accessibility coverage per FR-011/FR-013/FR-014 and US4/AC3 (partial)
- [ ] T061 Add and execute the planned backend unit, repository/integration, Gateway contract, security/error, frontend unit/contract, scope, accessibility, and responsive tests per Constitution VI and the plan Verification section (missing)
- [ ] T062 Execute the representative Gateway stock-search workload of at least 1,000 requests and record request mix, environment, sample count, p95 latency, and SC-001 pass/fail evidence in `specs/004-md-us-002-stock-discovery/performance-evidence.md` (missing)
- [ ] T063 Conduct the defined 5-participant, 20-workflow usability evaluation and record per-attempt success/completion time and the SC-004 result in `specs/004-md-us-002-stock-discovery/usability-evidence.md` (missing)
- [ ] T064 Evaluate representative stock-discovery query plans and record the owner-local migration decision, adding a versioned index migration only if evidence requires it, per T041 and the plan migration gate (missing)
- [X] T065 Restrict `marketApi.stocks` serialization to approved Gateway query keys and add contract coverage for normalized errors, retryability, correlation IDs, and direct-service-call exclusion per FR-012/FR-015 (partial)
