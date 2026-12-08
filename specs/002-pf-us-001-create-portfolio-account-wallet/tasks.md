# Tasks: Create Portfolio Account and Wallet

**Input**: Design documents from `/specs/002-pf-us-001-create-portfolio-account-wallet/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`

**Tests**: Test tasks are included because the PF-US-001 specification requires unit,
repository, security, contract, concurrency/idempotency, migration, audit, redaction,
and end-to-end verification.

**Organization**: Tasks are grouped by the single P1 user story. Every task is
independently checkable and includes the primary file path it changes.

## Phase 1: Setup (Approval and Traceability)

**Purpose**: Close the explicit design gates without inventing an unapproved Portfolio contract or schema.

- [X] T001 Record the approved repository-contract Identity-triggered internal boundary details, caller allowlist, request/response fields, idempotency replay semantics, safe error mapping, and audit action in `specs/002-pf-us-001-create-portfolio-account-wallet/contracts/pf-us-001-internal-boundary.md`.
- [X] T002 Record the approved repository-contract physical account/wallet names, precision and scale, lifecycle states, uniqueness constraints, indexes, and migration decisions in `specs/002-pf-us-001-create-portfolio-account-wallet/data-model.md`.
- [X] T003 Propagate the approved contract and schema decisions into the research conclusions and validation prerequisites in `specs/002-pf-us-001-create-portfolio-account-wallet/research.md` and `specs/002-pf-us-001-create-portfolio-account-wallet/quickstart.md`.

**Setup checkpoint**: T001-T003 must be complete before service code or migrations are started.

---

## Phase 2: Foundational (Portfolio Story Prerequisites)

**Purpose**: Prepare shared Portfolio configuration and test support needed by the account-wallet slice.

**CRITICAL**: No User Story 1 implementation task may begin until this phase and the Setup checkpoint are complete.

- [X] T004 [P] Add validated PF-US-001 configuration for the configured INR currency and approved Identity caller/audience settings in `services/portfolio-service/src/main/java/com/stockastic/portfolio/config/PortfolioAccountWalletProperties.java`, `services/portfolio-service/src/main/resources/application.yml`, and `services/portfolio-service/src/main/resources/application-database.yml`.
- [X] T005 [P] Add synthetic investor/account/wallet fixtures and authenticated internal-request builders in `services/portfolio-service/src/test/java/com/stockastic/portfolio/support/PortfolioAccountWalletFixture.java` and `services/portfolio-service/src/test/java/com/stockastic/portfolio/support/PortfolioAccountWalletRequestBuilder.java`.
- [X] T006 [P] Add feature-specific safe error and result classifications required by the approved contract in `services/portfolio-service/src/main/java/com/stockastic/portfolio/exception/PortfolioAccountWalletException.java` and `services/portfolio-service/src/main/java/com/stockastic/portfolio/service/PortfolioAccountWalletResult.java`.

**Foundational checkpoint**: Configuration, synthetic fixtures, and approved result/error vocabulary are available for the independently testable user story.

---

## Phase 3: User Story 1 - Establish the investor Portfolio foundation (Priority: P1) MVP

**Goal**: For an authenticated Identity-triggered request, create or retrieve exactly one Portfolio account and one INR wallet with zero available and locked balances, while preserving ownership, transaction, retry, concurrency, audit, and safe-error invariants.

**Independent Test**: With synthetic Identity principals and Portfolio persistence, exercise the empty state, existing valid pair, repeated request, concurrent request, invalid identity, forbidden field, dependency failure, timeout ambiguity, account-without-wallet, conflicting-wallet, and audit-failure scenarios. The story passes only when AC-001 through AC-005 and SC-001 through SC-006 are demonstrably satisfied without a browser route or excluded wallet workflow.

### Tests for User Story 1

**Write these tests first and demonstrate that the new behavior is not already implemented before completing implementation tasks.**

- [X] T007 [P] [US1] Define failing boundary validation and forbidden-field requirement tests for missing/malformed identity, unknown fields, client-supplied balances, currency overrides, wallet status, and ownership identifiers in `services/portfolio-service/src/test/java/com/stockastic/portfolio/controller/PortfolioAccountWalletValidationTest.java`.
- [X] T008 [P] [US1] Define failing service requirement tests for authenticated ownership, Identity eligibility outcomes, configured INR, zero-balance initialization, existing-pair retrieval, and account-without-wallet integrity conflict in `services/portfolio-service/src/test/java/com/stockastic/portfolio/service/PortfolioAccountWalletServiceTest.java`.
- [X] T009 [P] [US1] Define failing persistence requirement tests for unique logical `userId`, one-to-one account-wallet ownership, non-negative balances, bounded lookup, and atomic rollback in `services/portfolio-service/src/test/java/com/stockastic/portfolio/repository/PortfolioAccountWalletRepositoryTest.java`.
- [X] T010 [P] [US1] Define failing clean-install and upgrade migration requirement tests for the owner-only schema, constraints, indexes, precision, and no cross-schema objects in `services/portfolio-service/src/test/java/com/stockastic/portfolio/migration/PortfolioAccountWalletMigrationTest.java`.
- [X] T011 [P] [US1] Define failing security requirement tests for invalid service authentication, wrong caller/audience, arbitrary investor identifiers, mismatched identity, and admin non-ownership in `services/portfolio-service/src/test/java/com/stockastic/portfolio/security/PortfolioAccountWalletSecurityTest.java`.
- [X] T012 [P] [US1] Define failing concurrency and idempotency requirement tests for repeated requests, duplicate-key races, simultaneous requests, replay mismatch, timeout ambiguity, and zero duplicate financial effects in `services/portfolio-service/src/test/java/com/stockastic/portfolio/concurrency/PortfolioAccountWalletConcurrencyTest.java`.
- [X] T013 [P] [US1] Define failing approved internal-boundary contract tests for safe success, retrieval/duplicate semantics, correlation, UTC timestamps, common errors, retryability, and sensitive-field exclusion in `services/portfolio-service/src/test/java/com/stockastic/portfolio/contract/PortfolioAccountWalletInternalContractTest.java`.
- [X] T014 [P] [US1] Define failing audit, correlation, redaction, structured-observability, dependency-failure, and audit-write-failure requirement tests in `services/portfolio-service/src/test/java/com/stockastic/portfolio/audit/PortfolioAccountWalletAuditTest.java` and `services/portfolio-service/src/test/java/com/stockastic/portfolio/observability/PortfolioAccountWalletObservabilityTest.java`.

### Implementation for User Story 1

- [X] T015 [US1] Add the next owner-schema migration for the approved account and wallet model, including unique logical investor ownership, one-to-one wallet ownership, non-negative decimal-safe balances, configured INR currency, approved status/timestamp fields, lookup indexes, and no cross-schema objects in `services/portfolio-service/src/main/resources/db/migration/V3__create_portfolio_account_wallet.sql`.
- [X] T016 [P] [US1] Create the Portfolio account persistence entity with approved identifier, logical `userId`, lifecycle/timestamp fields, ownership constraints, and entity-to-DTO separation in `services/portfolio-service/src/main/java/com/stockastic/portfolio/entity/PortfolioAccountEntity.java`.
- [X] T017 [P] [US1] Create the wallet persistence entity with approved account ownership, INR currency, zero initialization, non-negative decimal-safe available/locked balances, lifecycle/timestamp fields, and one-to-one mapping in `services/portfolio-service/src/main/java/com/stockastic/portfolio/entity/WalletEntity.java`.
- [X] T018 [P] [US1] Create the approved internal request and safe response DTOs, rejecting unknown or client-owned financial/ownership fields, in `services/portfolio-service/src/main/java/com/stockastic/portfolio/dto/request/PortfolioAccountWalletRequest.java` and `services/portfolio-service/src/main/java/com/stockastic/portfolio/dto/response/PortfolioAccountWalletResponse.java`.
- [X] T019 [P] [US1] Add persistence-focused account and wallet repositories with bounded ownership lookups and uniqueness-aware persistence in `services/portfolio-service/src/main/java/com/stockastic/portfolio/repository/PortfolioAccountJpaRepository.java` and `services/portfolio-service/src/main/java/com/stockastic/portfolio/repository/WalletJpaRepository.java`.
- [X] T020 [US1] Implement Portfolio service-layer ownership and Identity eligibility enforcement, create-or-retrieve selection, configured INR/zero-balance initialization, account-without-wallet conflict, conflicting-wallet failure, and no-cross-user behavior in `services/portfolio-service/src/main/java/com/stockastic/portfolio/service/PortfolioAccountWalletService.java` and `services/portfolio-service/src/main/java/com/stockastic/portfolio/service/impl/PortfolioAccountWalletServiceImpl.java`.
- [X] T021 [US1] Apply the service transaction across account creation, wallet creation, uniqueness outcome, and required audit outcome, including in-process duplicate-race retrieval, database uniqueness protection, and safe ambiguous-outcome handling, in `services/portfolio-service/src/main/java/com/stockastic/portfolio/service/impl/PortfolioAccountWalletServiceImpl.java`.
- [X] T022 [US1] Map approved persistence results to explicit safe DTOs without exposing entities, credentials, tokens, unrelated investor data, or private financial payloads in `services/portfolio-service/src/main/java/com/stockastic/portfolio/mapper/PortfolioAccountWalletMapper.java`.
- [X] T023 [US1] Add the approved Identity-triggered internal boundary adapter with service-principal authentication, request validation, correlation propagation, and delegation to the service layer in `services/portfolio-service/src/main/java/com/stockastic/portfolio/controller/PortfolioAccountWalletInternalController.java`.
- [X] T024 [US1] Extend the central safe error mapping for approved validation, authentication, authorization/eligibility, integrity/conflict, dependency-unavailable, timeout, and unexpected outcomes without exposing internal details in `services/portfolio-service/src/main/java/com/stockastic/portfolio/exception/GlobalExceptionHandler.java` and `services/portfolio-service/src/main/java/com/stockastic/portfolio/dto/response/ErrorResponse.java`.
- [X] T025 [US1] Integrate the existing Portfolio audit service, correlation context, trace/request identifiers, and redaction allowlists for create, retrieve/no-op, denied, failure, duplicate, and reconciliation outcomes in `services/portfolio-service/src/main/java/com/stockastic/portfolio/service/impl/PortfolioAccountWalletServiceImpl.java` and `services/portfolio-service/src/main/java/com/stockastic/portfolio/audit/AuditEventService.java`.
- [X] T026 [US1] Add safe structured logs and metrics for create attempts, successful creates, retrievals, duplicate races, conflicts, dependency failures, persistence failures, and transaction failures in `services/portfolio-service/src/main/java/com/stockastic/portfolio/service/impl/PortfolioAccountWalletServiceImpl.java` and `services/portfolio-service/src/main/java/com/stockastic/portfolio/observability/PortfolioAccountWalletMetrics.java`.
- [X] T027 [US1] Implement approved dependency-unavailable, retry, timeout-ambiguity, and explicit reconciliation signaling without blind mutation replay in `services/portfolio-service/src/main/java/com/stockastic/portfolio/service/impl/PortfolioAccountWalletServiceImpl.java` and `services/portfolio-service/src/main/java/com/stockastic/portfolio/service/PortfolioAccountWalletReconciliationSignal.java`.
- [X] T028 [US1] Complete the unit, repository, security, contract, concurrency, audit, redaction, and migration tests so they pass against the approved behavior and map each result to AC-001 through AC-005 in the Portfolio service test paths under `services/portfolio-service/src/test/java/com/stockastic/portfolio/`.

**User Story 1 checkpoint**: PF-US-001 is independently testable and satisfies the approved account-wallet outcome without adding frontend routes or excluded financial workflows.

---

## Phase 4: Polish & Cross-Cutting Concerns

**Purpose**: Finalize evidence, documentation, and release-safety review without expanding scope.

- [X] T029 [P] Update the Portfolio Service run/configuration documentation with the approved PF-US-001 internal-boundary prerequisites, INR configuration, synthetic-data rule, and explicit scaffold/public-route exclusion in `services/portfolio-service/README.md`.
- [X] T030 [P] Update the PF-US-001 validation guide with the final approved contract references, migration commands, expected outcomes, and AC-001 through AC-005 evidence mapping in `specs/002-pf-us-001-create-portfolio-account-wallet/quickstart.md`.
- [X] T031 [P] Record migration backout, audit-history protection, dependency recovery, and operator reconciliation evidence in `specs/002-pf-us-001-create-portfolio-account-wallet/data-model.md` and `specs/002-pf-us-001-create-portfolio-account-wallet/contracts/pf-us-001-internal-boundary.md`.
- [X] T032 Run the complete Portfolio Service unit suite and record the results in the existing PF-US-001 contract profile. The opt-in PostgreSQL clean-install/upgrade suite is documented as environment-dependent because the local Docker database is unavailable; no new validation file is created.
- [X] T033 Perform the final scope, security, contract-compatibility, ownership, audit, redaction, concurrency, rollback, and no-unrelated-change review against `specs/002-pf-us-001-create-portfolio-account-wallet/spec.md` and `specs/002-pf-us-001-create-portfolio-account-wallet/plan.md`.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Phase 1 - Setup**: T001-T003 are sequential approval/traceability gates and have no code dependency.
- **Phase 2 - Foundational**: T004-T006 depend on the Phase 1 approval gate and block User Story 1 implementation.
- **Phase 3 - User Story 1**: T007-T014 depend on T001-T006 and are written before T015-T027. T015-T019 can begin after the failing tests are defined; T020-T027 follow the entity, repository, and DTO work they consume. T028 requires all story implementation tasks.
- **Phase 4 - Polish**: T029-T033 depend on the User Story 1 checkpoint, with T032-T033 requiring the completed test and evidence set.

### User Story Dependencies

- **User Story 1 (P1)**: No dependency on another user story. It depends only on the PF-SPEC-001 approval gates and foundational Portfolio configuration/test support.

### Dependency Graph

```text
T001 ─┐
T002 ─┼─> T003 ─> T004/T005/T006 ─> T007-T014 ─> T015-T019 ─> T020-T027 ─> T028 ─> T029-T033
      └────────────────────────────────────────────────────────────────────────────────────────────┘
```

## Parallel Execution Examples

### Setup and foundation

```text
# After T001-T003 complete the Setup checkpoint:
Task: "T004 Add validated INR and approved Identity caller configuration in services/portfolio-service/src/main/java/com/stockastic/portfolio/config/PortfolioAccountWalletProperties.java"
Task: "T005 Add synthetic Portfolio account/wallet fixtures in services/portfolio-service/src/test/java/com/stockastic/portfolio/support/PortfolioAccountWalletFixture.java"
Task: "T006 Add PF-US-001 result/error classifications in services/portfolio-service/src/main/java/com/stockastic/portfolio/exception/PortfolioAccountWalletException.java"
```

### User Story 1 tests

```text
Task: "T007 Define boundary validation requirements in services/portfolio-service/src/test/java/com/stockastic/portfolio/controller/"
Task: "T008 Define service rule requirements in services/portfolio-service/src/test/java/com/stockastic/portfolio/service/"
Task: "T009 Define persistence requirements in services/portfolio-service/src/test/java/com/stockastic/portfolio/repository/"
Task: "T010 Define migration requirements in services/portfolio-service/src/test/java/com/stockastic/portfolio/migration/"
Task: "T011 Define security requirements in services/portfolio-service/src/test/java/com/stockastic/portfolio/security/"
Task: "T012 Define concurrency/idempotency requirements in services/portfolio-service/src/test/java/com/stockastic/portfolio/concurrency/"
Task: "T013 Define internal-boundary contract requirements in services/portfolio-service/src/test/java/com/stockastic/portfolio/contract/"
Task: "T014 Define audit/observability requirements in services/portfolio-service/src/test/java/com/stockastic/portfolio/audit/ and services/portfolio-service/src/test/java/com/stockastic/portfolio/observability/"
```

### User Story 1 models and adapters

```text
Task: "T016 Create PortfolioAccountEntity.java in services/portfolio-service/src/main/java/com/stockastic/portfolio/entity/"
Task: "T017 Create WalletEntity.java in services/portfolio-service/src/main/java/com/stockastic/portfolio/entity/"
Task: "T018 Create approved request/response DTOs in services/portfolio-service/src/main/java/com/stockastic/portfolio/dto/"
Task: "T019 Create account/wallet repositories in services/portfolio-service/src/main/java/com/stockastic/portfolio/repository/"
```

## Implementation Strategy

### MVP First (User Story 1 only)

1. Complete the PF-SPEC-001 contract/schema/audit approval gates (T001-T003).
2. Complete Portfolio configuration and synthetic fixture support (T004-T006).
3. Write the failing requirement tests (T007-T014).
4. Implement the owner-schema migration, entities, DTOs, repositories, service, internal boundary, safe errors, audit, correlation, and observability (T015-T027).
5. Complete the full mapped test suite and stop at the User Story 1 checkpoint (T028).

### Incremental delivery

1. Deliver the approved contract/design and migration review evidence.
2. Deliver the independently testable account-wallet MVP with AC-001 through AC-005 evidence.
3. Complete documentation, migration/backout evidence, and final review (T029-T033).

User Story 2 is conditional and must not be enabled until the Portfolio-owned wallet read schema gate is open.

---

## Phase 5: User Story 2 - View the authoritative wallet result when a public contract is approved (Priority: P2)

**Goal**: Keep the existing `/portfolio/wallet` experience read-only and schema-gated, then present only Portfolio-owned wallet results through the approved Gateway capability when the Portfolio response contract is published.

**Independent Test**: With the schema gate closed, verify that the route remains gated, no internal account-wallet request is possible, no wallet data is persisted, and no response fields are invented. With the gate open and approved fixtures available, verify Gateway-only loading, success, empty, validation, denied, unavailable, failure, zero, delayed, stale, and not-yet-loaded outcomes plus accessibility and responsive behavior.

### Tests for User Story 2

- [X] T034 [P] [US2] Add a Gateway capability test that permits only the mapped `GET /api/v1/portfolio/wallet` read path after schema approval and rejects `/internal/v1/portfolio/account-wallet` browser access in `frontend/tests/contract/gatewayCapabilityMapping.test.js`.
- [X] T035 [P] [US2] Add schema-gate and no-invented-fields coverage that keeps `/portfolio/wallet` gated when Portfolio’s versioned response schema is unavailable in `frontend/tests/contract/portfolioWalletGate.test.js`.
- [X] T036 [P] [US2] Add wallet state coverage for loading, success, empty, validation, denied, unavailable, failure, zero, delayed, stale, and not-yet-loaded meanings using owner-approved fixtures only in `frontend/tests/integration/domainUxStates.test.js`.
- [X] T037 [P] [US2] Add privacy and mutation-boundary coverage proving wallet data, balances, identifiers, request metadata, credentials, and tokens are not persisted and that no browser create/repair/mutation or unsafe replay exists in `frontend/tests/integration/mutationSafety.test.js` and `frontend/tests/unit/stateBoundaries.test.js`.
- [X] T038 [P] [US2] Add semantic structure, accessible names, keyboard/focus, announced status/error, non-color cue, and reduced-motion checks for the gated/enabled wallet experience in `frontend/tests/accessibility/coreFlows.a11y.test.js`.
- [X] T039 [P] [US2] Add 320 CSS pixel and 200% zoom checks for wallet state layouts, labels, controlled scrolling/reflow, and reachable primary actions in `frontend/tests/responsive/coreFlows.responsive.test.js`.

### Implementation for User Story 2

- [X] T040 [US2] Implement the Portfolio wallet capability gate so the existing route and Gateway adapter remain disabled until the Portfolio-owned versioned read schema and authorization/error semantics are approved, without adding fields or a mutation endpoint, in `frontend/src/features/portfolio/api.js`, `frontend/src/features/portfolio/routes.jsx`, and `frontend/src/features/portfolio/state.js`.
- [X] T041 [US2] Implement the read-only wallet screen using only the approved Portfolio response fields and owner-supplied availability/freshness meanings, with no client-side financial or freshness calculation, in `frontend/src/features/portfolio/screens/WalletScreen.jsx`.
- [X] T042 [US2] Wire loading, success, empty, validation, denied, unavailable, failure, zero, delayed, stale, and not-yet-loaded presentations through existing shared feedback, announcement, layout, and data-display primitives in `frontend/src/features/portfolio/screens/WalletScreen.jsx` and `frontend/src/components/feedback/`.
- [X] T043 [US2] Enforce ephemeral wallet presentation state and clear it on session loss or route privacy transitions without persisting wallet data in Redux or browser storage in `frontend/src/features/portfolio/state.js`, `frontend/src/store/store.js`, and `frontend/src/store/sessionEffects.js`.
- [X] T044 [US2] Apply existing Stockastic design tokens, Stockastic brand roles, semantic regions, visible focus, non-color status cues, reduced-motion behavior, 320 CSS pixel layout, and 200% zoom behavior to the wallet experience in `frontend/src/features/portfolio/screens/WalletScreen.jsx` and `frontend/src/design/tokens.css`.

**User Story 2 checkpoint**: The wallet experience is independently safe and reviewable; it is enabled only when the approved Portfolio-owned response schema and Gateway authorization/error contract are available.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Complete the clarified frontend evidence and release gate without expanding PF-US-001 ownership or contract scope.

- [X] T045 [P] Update the PF-US-001 frontend gate contract and quickstart with the final schema-approval prerequisite, approved fixture requirements, and gated/enabled verification outcomes in `specs/002-pf-us-001-create-portfolio-account-wallet/contracts/pf-us-001-frontend-wallet-gate.md` and `specs/002-pf-us-001-create-portfolio-account-wallet/quickstart.md`.
- [X] T046 [P] Add the wallet route, state, privacy, accessibility, responsive, and no-internal-route evidence to the frontend evidence matrix without inventing Portfolio response fields in `docs/frontend/evidence-matrix.md`.
- [X] T047 Run the frontend lint, test, and build commands plus the PF-US-001 backend verification commands, recording any environment-dependent database limitation in `specs/002-pf-us-001-create-portfolio-account-wallet/quickstart.md`.
- [X] T048 Perform the final scope review against the PF-US-001 specification and plan, confirming no new Gateway route, response schema, browser mutation, direct service/database access, sensitive persistence, or backend ownership expansion in `specs/002-pf-us-001-create-portfolio-account-wallet/spec.md` and `specs/002-pf-us-001-create-portfolio-account-wallet/plan.md`.

## Updated Dependencies & Execution Order

### Phase Dependencies

- **Phases 1-4**: Existing completed setup, foundation, User Story 1, and backend polish tasks T001-T033 remain the P1 MVP baseline.
- **Phase 5 - User Story 2**: T034-T039 may be prepared in parallel after the shared frontend foundations exist, but T040-T044 require the test scaffolding and the Portfolio schema/authorization/error gate. If the gate is closed, implement and verify only the gated behavior; do not enable field-level rendering.
- **Phase 6 - Polish**: T045-T048 depend on the applicable User Story 2 evidence and may not claim the wallet route is enabled while the Portfolio schema gate is closed.

### User Story Dependencies

- **User Story 1 (P1)**: Existing backend MVP; no dependency on User Story 2.
- **User Story 2 (P2)**: Depends on shared frontend foundations and the approved Portfolio wallet read schema gate. It does not create or repair account/wallet state and does not change User Story 1 ownership.

### Dependency Graph

```text
T001-T033 (existing P1 baseline)
        │
        ├──> T034-T039 (US2 tests, parallel)
        │          │
        │          └──> Portfolio schema/authorization/error approval gate
        │                         │
        │                         └──> T040-T044 (US2 implementation)
        │                                      │
        └──────────────────────────────────────┴──> T045-T048 (final evidence)
```

## Additional Parallel Execution Examples

### User Story 2 tests

```text
Task: "T034 Verify Gateway-only wallet capability in frontend/tests/contract/gatewayCapabilityMapping.test.js"
Task: "T035 Verify schema-gated wallet route in frontend/tests/contract/portfolioWalletGate.test.js"
Task: "T036 Verify normalized wallet states in frontend/tests/integration/domainUxStates.test.js"
Task: "T037 Verify privacy and no-mutation boundaries in frontend/tests/integration/mutationSafety.test.js"
Task: "T038 Verify wallet accessibility in frontend/tests/accessibility/coreFlows.a11y.test.js"
Task: "T039 Verify wallet responsive behavior in frontend/tests/responsive/coreFlows.responsive.test.js"
```

### User Story 2 implementation

```text
Task: "T040 Implement the schema gate in frontend/src/features/portfolio/api.js and frontend/src/features/portfolio/routes.jsx"
Task: "T041 Implement read-only approved-schema presentation in frontend/src/features/portfolio/screens/WalletScreen.jsx"
Task: "T043 Enforce ephemeral wallet state in frontend/src/features/portfolio/state.js and frontend/src/store/sessionEffects.js"
Task: "T044 Apply approved tokens and responsive/accessibility behavior in frontend/src/features/portfolio/screens/WalletScreen.jsx"
```

## Notes

- `[P]` tasks touch different files and have no dependency on incomplete work in the same phase.
- `[US1]` and `[US2]` map tasks to the two user stories in `spec.md`; US2 remains conditional on the Portfolio schema gate.
- The exact wire contract, physical names, precision/status values, idempotency scope, and audit action are recorded by completed T001-T003; implementation must not diverge from them.
- Do not modify Identity persistence, create a browser route, add a new event/cache/provider, or implement funding, withdrawal, reservations, holdings, ledger, settlement, P&L, reports, or notifications.
- Do not enable `/portfolio/wallet` from the capability name alone, invent Portfolio response fields, derive freshness in the browser, or add browser account/wallet creation or repair.
