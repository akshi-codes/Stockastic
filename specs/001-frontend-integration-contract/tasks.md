---

description: "Dependency-ordered implementation tasks for FE-SPEC-001"

---

# Tasks: Shared Frontend Integration and UX Normalization Contract

**Input**: Design documents from `/specs/001-frontend-integration-contract/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`, and `quickstart.md`

**Tests**: Included because FE-SPEC-001 explicitly requires automated contract, route/session/state, accessibility, responsive, and end-to-end evidence.

**Organization**: Tasks are grouped by user story; each story has an independent test criterion.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Initialize the currently empty frontend application boundary and shared test/documentation structure.

- [X] T001 Create the frontend application manifest and scripts in `frontend/package.json` using the approved React 18/Vite stack.
- [X] T002 [P] Create the planned frontend source and test directories in `frontend/src/` and `frontend/tests/`.
- [X] T003 [P] Create the Vite entry files in `frontend/index.html`, `frontend/vite.config.js`, and `frontend/src/main.jsx`.
- [X] T004 [P] Configure linting and formatting conventions in `frontend/eslint.config.js` and `frontend/.editorconfig`.
- [X] T005 [P] Document frontend setup, demo prerequisites, Gateway environment variables, and local run commands in `frontend/README.md`.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Establish shared contracts and infrastructure required by every user story.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete.

- [X] T006 Create the typed environment/configuration boundary for Gateway base URL, contract namespace, and non-secret runtime settings in `frontend/src/api/config.js`.
- [X] T007 Create the centralized Gateway request client with cookie credentials, correlation headers, safe error normalization, and no direct-service fallback in `frontend/src/api/gatewayClient.js`.
- [X] T008 Create shared error categories and redaction helpers for denied, unavailable, validation, and failure outcomes in `frontend/src/api/errorHandling.js`.
- [X] T009 Create the versioned capability registry from `contracts/gateway-capability-mapping.md` in `frontend/src/api/capabilityRegistry.js`.
- [X] T010 Create the canonical route registry with owner, visibility, authorization gate, deep-link outcome, and temporary-alias metadata in `frontend/src/routes/routeRegistry.js`.
- [X] T011 Create the application router bootstrap and route metadata provider in `frontend/src/routes/AppRouter.jsx`.
- [X] T012 Create Redux store configuration and a persistence allowlist that permits only non-sensitive session status and preferences in `frontend/src/store/store.js`.
- [X] T013 Create the session slice and selectors for bootstrapping, anonymous, authenticated, expired, revoked, and signed-out states in `frontend/src/store/sessionSlice.js`.
- [X] T014 Create the shared design token roles and responsive breakpoints in `frontend/src/design/tokens.css` and `frontend/src/design/theme.js`.
- [X] T015 Create reusable loading, success, empty, validation, denied, unavailable, and failure state primitives in `frontend/src/components/ux/AsyncState.jsx` and `frontend/src/components/ux/StateMessage.jsx`.
- [X] T016 Create shared accessible form-error, focus, status-announcement, confirmation, and responsive layout primitives in `frontend/src/components/ux/`.
- [X] T017 [P] Create deterministic fixture contracts and test-account metadata shape in `frontend/tests/fixtures/fixtureManifest.js`.
- [X] T018 [P] Create shared test helpers for Gateway mocking, cookie-session transitions, route access, redaction, and viewport scenarios in `frontend/tests/helpers/`.

**Checkpoint**: Foundation ready; route, session, API, state, design, and evidence work can proceed by story.

---

## Phase 3: User Story 1 - Accept Service-Demo Handoffs (Priority: P1) 🎯 MVP

**Goal**: Make the four service-demo handoffs reviewable and consumable through one explicit contract.

**Independent Test**: A reviewer can inspect four handoff manifests, resolve each capability through the Gateway registry, identify fixtures and run instructions, and identify missing evidence as a gate failure.

### Implementation for User Story 1

- [X] T019 [US1] Create the handoff package schema and required-field validator in `frontend/src/integration/handoffSchema.js`.
- [X] T020 [P] [US1] Create the Identity handoff manifest template in `docs/frontend/handoffs/identity.md`.
- [X] T021 [P] [US1] Create the Market Data handoff manifest template in `docs/frontend/handoffs/market-data.md`.
- [X] T022 [P] [US1] Create the Trading handoff manifest template in `docs/frontend/handoffs/trading.md`.
- [X] T023 [P] [US1] Create the Portfolio handoff manifest template in `docs/frontend/handoffs/portfolio.md`.
- [X] T024 [US1] Create the handoff acceptance matrix linking owner, journeys, Gateway mapping, fixtures, UX states, evidence, limitations, and contact in `docs/frontend/handoffs/acceptance-matrix.md`.
- [X] T025 [US1] Add handoff completeness and missing-demo gate tests in `frontend/tests/integration/handoffAcceptance.test.js`.
- [X] T026 [US1] Add capability ownership and Gateway-only path contract tests in `frontend/tests/contract/gatewayCapabilityMapping.test.js`.

**Checkpoint**: User Story 1 is independently reviewable as the consolidation MVP gate.

---

## Phase 4: User Story 2 - Navigate a Unified Application (Priority: P1)

**Goal**: Provide stable domain-oriented routes, safe protected-route behavior, deep-link handling, and temporary demo aliases.

**Independent Test**: From anonymous and authenticated fixture sessions, direct navigation and refresh produce the declared public, sign-in, denied, unavailable, not-found, or successful route outcome without private-data leakage.

### Implementation for User Story 2

- [X] T027 [US2] Implement session bootstrap, cookie-session recovery, sign-in redirect, sign-out clearing, expiry, and revocation handling in `frontend/src/app/SessionBootstrap.jsx` and `frontend/src/store/sessionEffects.js`.
- [X] T028 [US2] Implement public route shells for identity sign-in, market discovery, and permitted public market content in `frontend/src/features/identity/publicRoutes.jsx` and `frontend/src/features/market/publicRoutes.jsx`.
- [X] T029 [US2] Implement protected route guards for profile/KYC, trading, and portfolio routes in `frontend/src/routes/ProtectedRoute.jsx`.
- [X] T030 [US2] Implement canonical domain route shells in `frontend/src/features/identity/routes.jsx`, `frontend/src/features/market/routes.jsx`, `frontend/src/features/trading/routes.jsx`, and `frontend/src/features/portfolio/routes.jsx`, separate from public route modules.
- [X] T031 [US2] Implement safe return-destination handling and temporary demo-alias redirects in `frontend/src/routes/redirectPolicy.js`.
- [X] T032 [US2] Implement route-level denied, unavailable, not-found, and session-recovery pages in `frontend/src/routes/fallbackPages.jsx`.
- [X] T033 [US2] Add route ownership, deep-link refresh, authorization, sign-out, rejected-refresh, and cross-tab privacy tests in `frontend/tests/integration/routeAndSession.test.js`.

**Checkpoint**: User Story 2 is independently navigable and safe from anonymous, authenticated, expired, and revoked sessions.

---

## Phase 5: User Story 3 - Complete Normalized Domain Flows (Priority: P1)

**Goal**: Integrate the four domain demos through shared request, state, design, responsive, and accessibility conventions.

**Independent Test**: Each domain has one read journey and one form/mutation journey whose success, empty, validation, denied, unavailable, and failure outcomes are represented consistently.

### Implementation for User Story 3

- [X] T034 [P] [US3] Create Identity Gateway adapters and presentation state models in `frontend/src/features/identity/api.js` and `frontend/src/features/identity/state.js`.
- [X] T035 [P] [US3] Create Market Data Gateway adapters, freshness model, and display-stream boundary in `frontend/src/features/market/api.js` and `frontend/src/features/market/state.js`.
- [X] T036 [P] [US3] Create Trading Gateway adapters and mutation-safety state model in `frontend/src/features/trading/api.js` and `frontend/src/features/trading/state.js`.
- [X] T037 [P] [US3] Create Portfolio Gateway adapters and zero/unavailable/stale-value state model in `frontend/src/features/portfolio/api.js` and `frontend/src/features/portfolio/state.js`.
- [X] T038 [P] [US3] Create Identity profile/KYC screens using shared forms, validation, denied, and unavailable states in `frontend/src/features/identity/`.
- [X] T039 [P] [US3] Create Market discovery/stock-detail screens with freshness labels and text alternatives in `frontend/src/features/market/`.
- [X] T040 [P] [US3] Create Trading order/activity screens with review, confirmation, pending, authoritative-result, and failure states in `frontend/src/features/trading/`.
- [X] T041 [P] [US3] Create Portfolio holdings/wallet screens distinguishing zero, stale, delayed, and unavailable values in `frontend/src/features/portfolio/`.
- [X] T042 [US3] Add normalized UX-state coverage tests for all four domains in `frontend/tests/integration/domainUxStates.test.js`.
- [X] T043 [US3] Add Redux/local-state boundary tests and persistence-redaction tests in `frontend/tests/unit/stateBoundaries.test.js`.
- [X] T044 [US3] Add mutation duplicate-submission and no-automatic-replay tests in `frontend/tests/integration/mutationSafety.test.js`.

**Checkpoint**: User Story 3 is independently usable across all four domain lanes with shared state semantics.

---

## Phase 6: User Story 4 - Verify the Shared Contract (Priority: P2)

**Goal**: Make integration, compatibility, accessibility, responsive, privacy, and failure evidence repeatable for reviewers.

**Independent Test**: A clean-environment reviewer can follow `quickstart.md`, inspect the evidence matrix, and reproduce the required contract and quality checks.

### Implementation for User Story 4

- [X] T045 [US4] Create the evidence matrix mapping every FR and SC to an automated, manual, contract, accessibility, responsive, or handoff artifact in `docs/frontend/evidence-matrix.md`.
- [X] T046 [P] [US4] Add compatible-version fixture and replacement-path contract tests in `frontend/tests/contract/versionCompatibility.test.js`.
- [X] T047 [P] [US4] Add WCAG 2.1 AA semantic, focus, form-error, status, contrast, zoom, and text-alternative requirement checks in `frontend/tests/accessibility/coreFlows.a11y.test.js`.
- [X] T048 [P] [US4] Add 320 CSS pixel, 200% zoom, wrapping, table, chart, and primary-action responsive evidence scenarios in `frontend/tests/responsive/coreFlows.responsive.test.js`.
- [X] T049 [P] [US4] Add safe-error, correlation, redaction, and no-direct-service-access evidence checks in `frontend/tests/integration/safetyEvidence.test.js`.
- [X] T050 [US4] Link the evidence matrix, handoff acceptance matrix, contracts, and quickstart from `frontend/README.md`.

**Checkpoint**: User Story 4 is reviewable as a repeatable quality gate.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Close documentation, quality, and release-readiness gaps across all stories.

- [X] T051 [P] Document route ownership, state ownership, persistence allowlist, and contract-version change policy in `docs/frontend/README.md`.
- [X] T052 [P] Add a frontend security review record covering cookie attributes, redaction, cross-tab invalidation, and no-sensitive-persistence in `docs/frontend/security-review.md`.
- [X] T053 [P] Add a responsive and accessibility review record with known limitations and owners in `docs/frontend/accessibility-review.md`.
- [X] T054 Run the complete `specs/001-frontend-integration-contract/quickstart.md` validation and record any limitations in `docs/frontend/evidence-matrix.md`.
- [X] T055 Reconcile final service-owned resource names and versions against `specs/001-frontend-integration-contract/contracts/gateway-capability-mapping.md` without changing frontend ownership boundaries. Completed against the approved v1 service contracts; implementation adapters remain follow-up work.
- [X] T056 Update `frontend/README.md` with the final local run command, fixture accounts, Gateway prerequisites, and handoff links.
- [X] T057 [P] Document that the frontend creates no audit records and define required service-owner audit evidence, correlation, redaction, and authoritative-outcome expectations in `docs/frontend/audit-boundary.md`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 (Setup)**: No dependencies; initializes the frontend boundary.
- **Phase 2 (Foundational)**: Depends on Phase 1 and blocks all user stories.
- **Phase 3 (US1)**: Depends on Phase 2; establishes the handoff/consolidation gate and is the MVP.
- **Phase 4 (US2)**: Depends on Phase 2 and the route/capability metadata from US1; can begin in parallel with US3 after shared foundations.
- **Phase 5 (US3)**: Depends on Phase 2 and accepted or fixture-backed mappings from US1; domain lanes can proceed in parallel.
- **Phase 6 (US4)**: Depends on the relevant outputs from US1–US3 so evidence can cover the integrated shell and domain flows.
- **Phase 7 (Polish)**: Depends on all desired user stories and closes release-readiness evidence.

### User Story Dependencies

- **US1 (P1)**: Starts after Phase 2; no dependency on other stories. MVP.
- **US2 (P1)**: Starts after Phase 2; consumes US1 capability and route metadata.
- **US3 (P1)**: Starts after Phase 2; consumes US1 mappings and shared UX primitives. Identity, Market Data, Trading, and Portfolio work can proceed in parallel.
- **US4 (P2)**: Follows the integrated results of US1–US3; its evidence tasks can be prepared in parallel with implementation but final acceptance depends on story outputs.

### Parallel Opportunities

- Setup tasks T002–T005 can run in parallel after T001 establishes the package boundary.
- Foundational tasks T017–T018 can run in parallel with the shared API, route, store, design, and UX foundation after the directory structure exists.
- US1 handoff templates T020–T023 can run in parallel; T025–T026 follow the schema and registry.
- US3 domain adapters/screens T034–T041 can run in parallel by domain after T006–T016; T042–T044 follow the domain implementations.
- US4 evidence tasks T046–T049 can run in parallel after the relevant shared primitives exist.
- Polish documentation tasks T051–T053 can run in parallel.

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1 setup.
2. Complete Phase 2 foundational contracts and shared primitives.
3. Complete Phase 3 handoff manifests, acceptance matrix, and Gateway contract checks.
4. Stop and validate that all four demos have reproducible, contract-visible handoffs.

### Incremental Delivery

1. Add US2 for stable routes and session-safe navigation.
2. Add US3 domain lanes in parallel, validating each lane independently.
3. Add US4 evidence and quality gates.
4. Complete Polish tasks and reconcile final service contracts.

### Parallel Team Strategy

1. Shared team completes Setup and Foundational phases together.
2. One owner handles US1 handoff governance; one handles US2 routing/session; domain owners handle the four US3 lanes.
3. Accessibility/security reviewers prepare US4 evidence in parallel.
4. All owners join the final quickstart and contract reconciliation pass.

## Notes

- Every task has a checkbox, sequential task ID, required story label where applicable, and an exact repository path.
- `[P]` marks only tasks designed for separate files and no incomplete prerequisite conflict.
- Domain business logic, service schemas, Gateway implementation, credential issuance, and database work are explicitly excluded by the feature specification.
