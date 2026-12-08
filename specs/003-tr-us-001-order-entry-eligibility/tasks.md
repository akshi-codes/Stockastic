# Tasks: TR-US-001 Order-Entry Eligibility Guard

**Input**: Design documents from `/specs/003-tr-us-001-order-entry-eligibility/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/tr-001-eligibility-boundaries.md](./contracts/tr-001-eligibility-boundaries.md), and [quickstart.md](./quickstart.md)

**Organization**: Tasks are grouped by user story. Tests are included because the specification explicitly requires unit, integration, contract, security, accessibility, end-to-end, and no-side-effect evidence.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel with other tasks in the same phase when they touch different files and have no incomplete dependency.
- **[Story]**: Maps a task to a user story in [spec.md](./spec.md).
- Every task includes an exact repository path.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Establish the feature contract gate and confirm the existing scaffold locations before implementation.

- [X] T001 Review the TR-US-001 specification, plan, research decisions, data model, quickstart, and dependency boundary contract in `specs/003-tr-us-001-order-entry-eligibility/` and record the implementation baseline in `specs/003-tr-us-001-order-entry-eligibility/plan.md`.
- [X] T002 [P] Verify the existing Trading, Gateway, Identity, Market Data, and frontend entry points and test locations listed in `specs/003-tr-us-001-order-entry-eligibility/plan.md` against the current repository tree in `services/trading-service/`, `services/api-gateway/`, `services/identity-service/`, `services/market-data-service/`, and `frontend/`.
- [X] T003 [P] Record the approved Identity/Market Data routes, response fields, values, internal authentication, correlation, freshness, timeout, retry, and error mappings in `specs/003-tr-us-001-order-entry-eligibility/contracts/tr-001-eligibility-boundaries.md`; the dependency approval gate is complete for production integration, subject to implementation verification.
- [X] T004 [P] Add named contract-faithful eligibility fixtures and mock behavior for eligible/ineligible Identity subjects and active/inactive/unsupported/non-tradable/missing Market Data stocks in `services/trading-service/src/test/resources/tr-us-001/` without adding production seed data.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Implement shared boundary, transient model, configuration, correlation, and error foundations required by all user stories.

**⚠️ CRITICAL**: User-story implementation tasks depend on this phase.

- [X] T005 [P] Define the canonical OR-001 preview request DTO with `stockId`, `side`, `orderType`, `quantity`, `limitPrice`, unknown-field rejection, and Bean Validation rules in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/dto/request/OrderPreviewRequest.java`.
- [X] T006 [P] Define safe preview response and eligibility error DTOs that remain distinct from JPA entities and preserve the approved OR-001/shared error envelope in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/dto/response/OrderPreviewResponse.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/dto/response/ApiErrorResponse.java`.
- [X] T007 [P] Define transient subject, Identity decision, Market Data decision, and eligibility decision types with the invariants from `specs/003-tr-us-001-order-entry-eligibility/data-model.md` in `../../services/trading-service/src/main/java/com/stockastic/tradingservice`.
- [X] T008 [P] Add validated dependency endpoint, timeout, bounded-retry, and mock-mode configuration properties without secrets in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/EligibilityClientProperties.java`, `services/trading-service/src/main/resources/application.yml`, `services/trading-service/src/main/resources/application-local.yml`, and `services/trading-service/.env.example`.
- [X] T009 [P] Define the authenticated subject resolver contract and implementation that reads only verified security context data and rejects missing/invalid user identity in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/security/AuthenticatedSubjectResolver.java`.
- [X] T010 [P] Define typed Identity and Market Data client ports, safe dependency failure types, and correlation-aware request metadata in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/identity/IdentityEligibilityClient.java`, `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/marketdata/MarketStockEligibilityClient.java`, and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/DependencyUnavailableException.java`.
- [X] T011 [P] Define internal service-token acquisition/transport configuration and ensure `X-Internal-Service-Token`, credentials, bearer tokens, and dependency payloads are excluded from logs in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/InternalServiceTokenProvider.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/StructuredLoggingConfig.java`.
- [X] T012 Extend central error mapping for validation, unauthorized, account rejection, stock rejection, not-found, state conflict, dependency unavailable, and internal error outcomes with correlation IDs in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/exception/GlobalExceptionHandler.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/TradingSecurityErrorHandler.java`.
- [X] T013 [P] Add foundational tests for subject authority, unknown-field rejection, correlation propagation, safe dependency failures, internal-token redaction, and shared error mapping in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/security/AuthenticatedSubjectResolverTest.java`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice/config/EligibilityClientPropertiesTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice/exception/EligibilityErrorMappingTest.java`.

**Checkpoint**: Shared request, security, correlation, configuration, transient models, error mapping, and dependency-port foundations are ready. No user story should bypass this boundary.

---

## Phase 3: User Story 1 - Preview an Eligible Order (Priority: P1) 🎯 MVP

**Goal**: Validate the verified investor and canonical stock, then pass an authoritative eligible result into the side-effect-free OR-001 preview flow.

**Independent Test**: With contract-faithful Identity and Market Data doubles, submit a valid Gateway-routed preview request for an eligible investor and active/supported/tradable stock. Assert the approved preview response, Identity-before-Market-Data ordering, correlation propagation, and zero order/reservation/Portfolio/outbox side effects.

### Tests for User Story 1

- [X] T014 [P] [US1] Add failing OR-001 preview controller contract tests for the canonical request, approved preview response, unknown fields, and Gateway-only route in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/controller/TradeOrderPreviewControllerContractTest.java`.
- [X] T015 [P] [US1] Add failing Identity eligibility client contract tests for the approved response shape, subject matching, service authentication, correlation propagation, and safe decoding in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/identity/IdentityEligibilityClientContractTest.java`.
- [X] T016 [P] [US1] Add failing Market Data stock-eligibility client contract tests for canonical `stockId`, active/support/tradability fields, service authentication, correlation propagation, and safe decoding in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/marketdata/MarketStockEligibilityClientContractTest.java`.
- [X] T017 [P] [US1] Add failing eligible-path service tests proving Identity is evaluated before Market Data and the authoritative decision reaches preview processing in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/eligibility/EligibilityGuardEligiblePathTest.java`.
- [X] T018 [P] [US1] Add a failing integration test proving the eligible preview creates no order, reservation, Portfolio call, outbox event, or durable eligibility-cache entry in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/OrderPreviewNoSideEffectIntegrationTest.java`.

### Implementation for User Story 1

- [X] T019 [P] [US1] Implement and verify the typed Identity HTTP adapter using only the approved minimum response fields, owner-approved internal read path, service token, subject ID, correlation ID, bounded timeout, and safe response validation in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/identity/IdentityEligibilityHttpClient.java`.
- [X] T020 [P] [US1] Implement and verify the typed Market Data HTTP adapter using only the approved minimum response fields, owner-approved internal read path, service token, canonical `stockId`, correlation ID, bounded timeout, accepted `LIVE`/`DELAYED` freshness values, and safe response validation in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/marketdata/MarketStockEligibilityHttpClient.java`.
- [X] T021 [US1] Implement the reusable eligibility guard that resolves the verified subject, evaluates Identity first, validates Market Data only after approval, and returns explicit transient decisions in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/eligibility/EligibilityGuard.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/eligibility/EligibilityGuardImpl.java`.
- [X] T022 [US1] Confirm the approved OR-001 preview input/output contract and add side-effect-free preview orchestration that accepts the eligible guard result and delegates only to the approved preview/rules flow; use a contract-faithful preview-policy double for isolated tests if the policy is not yet implemented, without inventing an alternative production schema, in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/service/OrderPreviewService.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/service/impl/OrderPreviewServiceImpl.java`.
- [X] T023 [US1] Add `POST /api/v1/trading/orders/preview` to the existing Trading controller with `@Valid` request handling, canonical `stockId`, approved OR-001 response mapping, and no call to submit/persistence code; prove preview success is not submission, execution, reservation, or persistence in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/controller/TradeOrderController.java`.
- [X] T024 [US1] Make the eligible-path controller, adapter, and service tests pass and preserve existing submit behavior in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/controller/TradeOrderPreviewControllerContractTest.java`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/identity/IdentityEligibilityClientContractTest.java`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/marketdata/MarketStockEligibilityClientContractTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice/eligibility/EligibilityGuardEligiblePathTest.java`.

**Checkpoint**: A valid eligible preview is independently demonstrable and does not submit, persist, reserve, or emit an order side effect.

---

## Phase 4: User Story 2 - Explain Account or Stock Ineligibility Safely (Priority: P1)

**Goal**: Map current negative Identity and Market Data decisions to safe business outcomes before any order side effect.

**Independent Test**: Exercise all specified account and stock rejection fixtures and assert status/code/retryability, safe reason handling, correlation, Identity-first short-circuiting, and zero side effects.

### Tests for User Story 2

- [X] T025 [P] [US2] Add the complete account/KYC/role/trading-eligibility decision matrix for blocked, inactive, deleted, pending, non-investor, non-approved-KYC, and `tradingEligible=false` outcomes in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/eligibility/EligibilityGuardAccountRejectionTest.java`.
- [X] T026 [P] [US2] Add the complete stock decision matrix for missing, inactive, unsupported, and non-tradable stock outcomes in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/eligibility/EligibilityGuardStockRejectionTest.java`.
- [X] T027 [P] [US2] Add controller/error contract tests for `403 TRADING_ACCOUNT_INELIGIBLE`, `403 STOCK_NOT_TRADABLE`, contract-required `404 STOCK_NOT_FOUND`, and contract-defined `409 ELIGIBILITY_STATE_CONFLICT` behavior, with `retryable=false`, allow-listed reason codes, non-disclosing messages, and a negative assertion that Trading does not invent a 409 mapping when no approved producer contract defines the conflict, in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/controller/EligibilityBusinessRejectionContractTest.java`.
- [X] T028 [P] [US2] Add integration assertions that account rejection prevents the Market Data call and that stock rejection prevents order, reservation, Portfolio, outbox, and cache effects in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/EligibilityRejectionNoSideEffectIntegrationTest.java`.

### Implementation for User Story 2

- [X] T029 [US2] Implement explicit account-rejection classification, Identity-first short-circuiting, safe allow-listed reason handling, and no stock-data disclosure in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/eligibility/EligibilityGuardImpl.java`.
- [X] T030 [US2] Implement explicit stock-rejection and approved non-disclosing not-found classification in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/eligibility/EligibilityGuardImpl.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/exception/EligibilityBusinessException.java`.
- [X] T031 [US2] Integrate business rejection mapping into the preview controller while keeping rejected requests outside order persistence and submit/audit-success paths in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/controller/TradeOrderController.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/exception/GlobalExceptionHandler.java`.
- [X] T032 [US2] Make the account/stock matrix, safe error contract, short-circuit, and no-side-effect tests pass in `../../services/trading-service/src/test/java/com/stockastic/tradingservice`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice`.

**Checkpoint**: Account and stock business rejection is safe, distinguishable from outage, correlation-aware, and side-effect-free.

---

## Phase 5: User Story 3 - Fail Closed When Eligibility Cannot Be Trusted (Priority: P1)

**Goal**: Convert dependency uncertainty into retryable `503` without approving, misclassifying, or replaying an order mutation.

**Independent Test**: Exercise timeout, unavailable, `5xx`, malformed, null, stale, contradictory, mismatched-ID, and invalid-contract responses from both dependency doubles. Assert retryable `503`, correlation preservation, bounded retry behavior, and zero side effects.

### Tests for User Story 3

- [X] T033 [P] [US3] Add Identity dependency failure tests for timeout, connection failure, unavailable service, `5xx`, malformed body, missing fields, stale result, contradictory fields, and subject mismatch in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/identity/IdentityEligibilityFailureTest.java`.
- [X] T034 [P] [US3] Add Market Data dependency failure tests for timeout, connection failure, unavailable service, `5xx`, malformed body, missing fields, stale result, contradictory fields, and returned `stockId` mismatch in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/marketdata/MarketStockEligibilityFailureTest.java`.
- [X] T035 [P] [US3] Add bounded-retry and failure-classification tests proving at most one safe read retry, no retry for business rejection/malformed contracts, and no mutation replay in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/EligibilityDependencyFailurePolicyTest.java`.
- [X] T036 [P] [US3] Add end-to-end/dependency-degraded tests proving `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE`, `retryable=true`, correlation preservation, and no preview/order/reservation side effect in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/EligibilityUnavailableNoSideEffectIntegrationTest.java`.

### Implementation for User Story 3

- [X] T037 [US3] Implement centralized dependency status/transport/contract/freshness classification and safe exception mapping in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/DependencyFailureClassifier.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/DependencyUnavailableException.java`.
- [X] T038 [US3] Add bounded retry behavior for retryable read transport failures and prevent retries for malformed contracts, business rejection, and any order mutation in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/integration/BoundedReadRetryPolicy.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/EligibilityClientProperties.java`.
- [X] T039 [US3] Integrate fail-closed dependency mapping into the eligibility guard and preview flow so `503` stops before OR-001 preview processing and before all persistence/Portfolio/outbox paths in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/eligibility/EligibilityGuardImpl.java` and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/service/impl/OrderPreviewServiceImpl.java`.
- [X] T040 [US3] Make all dependency-failure, bounded-retry, correlation, and no-side-effect tests pass and verify that existing OR-002 submit code is not automatically replayed in `../../services/trading-service/src/test/java/com/stockastic/tradingservice`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice`.

**Checkpoint**: Every untrustworthy dependency decision fails closed as retryable `503`; no uncertain preview is treated as approval or order submission.

---

## Phase 6: User Story 4 - Receive Clear Boundary-Aware Client Feedback (Priority: P2)

**Goal**: Expose the server-owned preview outcomes through accessible, responsive, correlation-aware frontend states without duplicating eligibility rules.

**Independent Test**: Drive the Gateway preview client through loading, success, validation, unauthorized, account-denied, stock-denied, not-found, unavailable, and failure fixtures. Assert state rendering, safe copy, focus/announcement behavior, keyboard operation, responsive layout, and retry-only-preview behavior.

### Tests for User Story 4

- [X] T041 [P] [US4] Add frontend API contract tests for `POST /api/v1/trading/orders/preview`, canonical `stockId`, shared error normalization, and correlation handling in `frontend/tests/contract/tradingOrderPreview.test.js`.
- [X] T042 [P] [US4] Add frontend state tests proving preview lifecycle is separate from submit mutation state and retry never invokes `submitOrder` in `frontend/tests/unit/tradingPreviewState.test.js`.
- [X] T043 [P] [US4] Add frontend integration tests for Gateway-only preview success, validation, unauthorized, account denial, stock denial, unavailable, and unexpected failure states in `frontend/tests/integration/tradingOrderPreview.test.js`.
- [X] T044 [P] [US4] Add accessibility tests for associated field errors, focus management, status announcements, visible keyboard focus, semantic controls, and non-color state cues in `frontend/tests/accessibility/tradingOrderPreview.a11y.test.js`.
- [X] T045 [P] [US4] Add responsive tests for preview state layout, primary action reachability at 320 CSS pixels, and 200% zoom in `frontend/tests/responsive/tradingOrderPreview.responsive.test.js`.

### Implementation for User Story 4

- [X] T046 [US4] Add the read-only preview API method using the existing Gateway client and shared error normalization in `frontend/src/features/trading/api.js`.
- [X] T047 [US4] Add a preview lifecycle and server-error mapping separate from submit mutation state in `frontend/src/features/trading/state.js`.
- [X] T048 [US4] Update the order-entry screen to call preview, render the complete normalized UX-state set, preserve safe correlation guidance, and keep explicit submit behavior separate in `frontend/src/features/trading/OrderScreen.jsx`.
- [X] T049 [US4] Integrate existing `AsyncState`, `FormError`, `FocusManager`, `StatusAnnouncement`, `StateMessage`, and responsive design tokens without adding client-side account/KYC/stock rules in `frontend/src/components/ux/` and `frontend/src/features/trading/OrderScreen.jsx`.
- [X] T050 [US4] Preserve the existing `/trading/orders` route and Gateway capability mapping while documenting that no browser or frontend route is added in `frontend/src/routes/routeRegistry.js`, `frontend/src/routes/AppRouter.jsx`, and `frontend/src/api/capabilityRegistry.js`.
- [X] T051 [US4] Make frontend contract, state, integration, accessibility, responsive, and no-automatic-replay tests pass in `frontend/tests/contract/`, `frontend/tests/unit/`, `frontend/tests/integration/`, `frontend/tests/accessibility/`, and `frontend/tests/responsive/`.

**Checkpoint**: The frontend clearly communicates all server outcomes, offers an explicit retry only for retryable preview failure, and never reimplements eligibility or submits an order automatically.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Complete compatibility, documentation, operational evidence, and final quality gates.

- [X] T052 [P] Add or update mandatory Gateway route compatibility and correlation propagation tests for `/api/v1/trading/orders/preview`, including direct-service rejection and generic-route compatibility evidence, in `services/api-gateway/src/test/java/com/stockastic/gateway/GatewayTradingPreviewRouteTest.java` and `services/api-gateway/src/main/java/com/stockastic/gateway/config/GatewayRoutes.java` only when a route/configuration change is required.
- [X] T053 [P] Update Trading service local configuration, mock-mode instructions, safe dependency failure behavior, and no-migration statement in `services/trading-service/README.md`.
- [X] T054 [P] Update the Trading frontend handoff with preview route, state ownership, fixtures, accessibility evidence, responsive evidence, and no-automatic-replay limitations in `docs/frontend/handoffs/trading.md`.
- [X] T055 [P] Update feature contract/index traceability only for approved interface changes in `specs/003-tr-us-001-order-entry-eligibility/contracts/tr-001-eligibility-boundaries.md` and `contracts/index.md`.
- [X] T056 Run every scenario in `specs/003-tr-us-001-order-entry-eligibility/quickstart.md` and record expected status/code/correlation/no-side-effect evidence in `specs/003-tr-us-001-order-entry-eligibility/quickstart.md`.
- [X] T057 Run backend tests and verification for `services/trading-service/`, frontend lint/tests/build for `frontend/`, and applicable Gateway contract tests in `specs/003-tr-us-001-order-entry-eligibility/quickstart.md`.
- [X] T058 Run `git diff --check`, confirm no migration or production seed was added, scan logs/fixtures/docs for secrets or sensitive payloads, and record the result in `specs/003-tr-us-001-order-entry-eligibility/quickstart.md`.
- [X] T059 [P] Reconcile the Identity and Market Data transient decision models, adapters, fixtures, and contract tests with the approved minimum wire fields; make Market Data accept `LIVE` and `DELAYED` while rejecting `STALE` and `UNAVAILABLE`, without requiring non-approved `reasonCode` or `evaluatedAtUtc` fields, in `../../services/trading-service/src/main/java/com/stockastic/tradingservice`, `../../services/trading-service/src/main/java/com/stockastic/tradingservice`, `../../services/trading-service/src/main/java/com/stockastic/tradingservice`, and `services/trading-service/src/test/`.
- [X] T060 [P] Add a repository-supported in-memory HTTP test transport or document the supported loopback prerequisite, then make Identity and Market Data adapter contract tests execute successfully without changing public contracts in `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/identity/IdentityEligibilityClientContractTest.java`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice/integration/marketdata/MarketStockEligibilityClientContractTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice`.
- [X] T061 [P] Add safe preview outcome counters and structured diagnostics for decision category, dependency outcome, duration, retry count, and final result, with redaction-focused tests and no raw dependency payloads or secrets, in `../../services/trading-service/src/main/java/com/stockastic/tradingservice`, `../../services/trading-service/src/main/java/com/stockastic/tradingservice`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice`.
- [X] T062 Run the read-only Spec Kit consistency analysis across `specs/003-tr-us-001-order-entry-eligibility/spec.md`, `specs/003-tr-us-001-order-entry-eligibility/plan.md`, and `specs/003-tr-us-001-order-entry-eligibility/tasks.md`; resolve any remaining traceability, scope, or contract drift before implementation completion in `specs/003-tr-us-001-order-entry-eligibility/`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No implementation dependency; confirms scope, paths, fixtures, and the completed owner-approval gate.
- **Foundational (Phase 2)**: Depends on Setup; blocks all user-story phases.
- **User Story 1 (Phase 3)**: Depends on Foundational; provides the MVP eligible preview path.
- **User Story 2 (Phase 4)**: Depends on the guard and preview boundary from US1; adds business rejection branches.
- **User Story 3 (Phase 5)**: Depends on the dependency adapters and guard from US1; hardens all uncertain outcomes.
- **User Story 4 (Phase 6)**: Depends on the public preview contract and error mapping from US1–US3; can begin frontend fixture work in parallel once the response contract is stable.
- **Polish (Phase 7)**: Depends on all desired user stories and their tests.

### User Story Dependencies

```text
Setup
  |
  v
Foundational boundary/models/configuration
  |
  v
US1 Eligible preview (MVP)
  |\
  | \
  v  v
US2 business rejection   US3 dependency unavailable
  \  /
   v
US4 frontend outcome UX
   |
   v
Polish, quickstart, analyze
```

- **US1**: Requires only Foundational; independently demonstrates the happy path.
- **US2**: Requires US1's guard and public error boundary; does not require US3 or US4 to validate backend rejection safety.
- **US3**: Requires US1's typed adapters and guard; does not require US4 to validate backend fail-closed behavior.
- **US4**: Requires the stable public response/error contract from US1–US3; it does not add server-side eligibility rules.

### Within Each User Story

- Write contract/unit/integration tests first where marked, confirm they fail for the missing behavior, then implement the smallest path that makes them pass.
- Keep models/ports before adapters and services, services before controllers, and backend contracts before frontend consumption.
- Do not merge a story until its independent test criteria and checkpoint pass.

## Parallel Opportunities

### Setup and Foundational

- T002, T003, and T004 can proceed in parallel after T001 review. T003 records the completed contract gate for T019, T020, T033, and T034; contract-faithful doubles remain useful for isolated tests.
- T005–T011 can proceed in parallel because they create distinct DTO, model, configuration, security, and client-port files; T012 and T013 follow the shared error/port definitions.

### User Story 1

- T014–T018 can be written in parallel as failing tests.
- T019 and T020 can be implemented in parallel after T010/T011 and the completed T003 contract gate; T021 follows both ports, and T022/T023 follow the guard/preview service design and confirmed OR-001 contract. T022 may use a contract-faithful preview-policy double when the approved OR-001 policy is unavailable.

### User Story 2

- T025–T028 can be written in parallel because they cover separate test concerns. The conditional 409 verification is part of T027 and depends on the approved producer contract decision recorded by T003.
- T029–T031 are sequential because the controller mapping depends on the guard classifications.

### User Story 3

- T033–T036 can be written in parallel against the shared failure fixture contract after T003 has resolved the production contract gate; named doubles may cover the matrix during verification.
- T037 and T038 can proceed in parallel; T039 integrates both into the guard and preview path.

### User Story 4

- T041–T045 can be written in parallel.
- T046 and T047 can proceed in parallel; T048 depends on both, T049/T050 can follow the screen integration, and T051 is final frontend verification.

### Polish and Cross-Cutting

- T052, T053, T054, and T055 can proceed in parallel after the relevant user-story contracts stabilize.
- T059, T060, and T061 can proceed in parallel after T019/T020 and the approved feature-local contract are stable; T056–T058 are final evidence tasks, and T062 is the final consistency gate after those results are available.

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Setup and Foundational phases.
2. Implement US1's eligible path and no-side-effect evidence.
3. Validate the Gateway-routed OR-001 preview independently.
4. Proceed with rejection and degraded-dependency branches using the completed approved boundary.

### Incremental Delivery

1. Add US2 business rejection and verify it never becomes dependency unavailability.
2. Add US3 fail-closed behavior, bounded read retry, and recovery evidence.
3. Add US4 frontend states and accessibility/responsive evidence.
4. Complete compatibility, quickstart, redaction, and analyze gates.

### Parallel Team Strategy

After Foundational completion and contract approval:

- Backend developer A: US1 adapters, guard, and preview endpoint.
- Backend developer B: US2 rejection matrix and error/no-side-effect tests.
- Backend developer C: US3 failure classification, retry policy, and degraded tests.
- Frontend developer: US4 API/state/screen and frontend evidence, using the stable contract fixtures.

Do not parallelize edits to the shared `TradeOrderController.java`, `GlobalExceptionHandler.java`, or `OrderScreen.jsx` without an explicit integration owner because those files are shared touch points.

## Notes

- `[P]` means parallelizable only when the listed dependency is complete and the files do not overlap with another active task.
- All story tasks carry a `[US#]` label for traceability to [spec.md](./spec.md).
- No task creates a database migration, production seed, Portfolio call, order persistence, outbox event, or durable eligibility cache.
- Contract-faithful mocks are temporary integration substitutes and must remain behind named adapters.
- The Identity/Market Data owner-approval gate is resolved; production calls remain subject to implementation verification, while isolated implementation and tests may use approved mocks.
