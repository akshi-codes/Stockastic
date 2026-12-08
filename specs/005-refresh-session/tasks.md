# Tasks: ID-US-003 Refresh and Restore User Session

**Input**: Design documents from `specs/005-refresh-session/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`, and `quickstart.md`

**Tests**: Tests are included because the specification requires functional, contract, security, PostgreSQL concurrency, frontend integration, accessibility, responsive, and end-to-end evidence.

**Organization**: Tasks are grouped by user story so runtime renewal, reload restoration, and terminal failure recovery remain independently reviewable and testable.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel because it targets different files and does not depend on an incomplete task.
- **[Story]**: Maps the task to User Story 1, 2, or 3 from `spec.md`.
- Every task names the exact repository path it creates or changes.

## Phase 1: Setup (Feature Test Scaffolding)

**Purpose**: Establish reusable feature fixtures without changing production behavior or adding dependencies.

- [X] T001 [P] Extend frontend session fixtures with investor/admin/reviewer users, `/me` responses, token responses, and terminal errors in `frontend/tests/helpers/session.js`
- [X] T002 [P] Create reusable account, refresh-family, and JWT test fixtures in `services/identity-service/src/test/java/com/stockastic/identity/support/SessionTestFixtures.java`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Add the shared persistence, credential, cookie, error, and audit foundations required by all three stories.

**Critical**: No user-story implementation begins until this phase is complete.

### Tests for the foundation

- [X] T003 [P] Extend migration-order and immutable-history assertions for the new V5 migration in `services/identity-service/src/test/java/com/stockastic/identity/IdentityMigrationConventionTest.java`
- [X] T004 [P] Add failing repository tests for pessimistic token-hash lookup, one-successor lineage, family-scoped revocation, and exact-expiry evaluation in `services/identity-service/src/test/java/com/stockastic/identity/repository/RefreshSessionRepositoryTest.java`

### Shared implementation

- [X] T005 Add the forward-only family/rotation lineage migration with V4 backfill, constraints, and indexes in `services/identity-service/src/main/resources/db/migration/V5__add_refresh_session_rotation.sql`
- [X] T006 [P] Extend the JPA model with family, predecessor, successor, and rotation state plus mutation methods that preserve absolute expiry in `services/identity-service/src/main/java/com/stockastic/identity/entity/RefreshSessionEntity.java`
- [X] T007 Add pessimistic token lookup and bounded family-revocation operations in `services/identity-service/src/main/java/com/stockastic/identity/repository/RefreshSessionRepository.java` (depends on T005 and T006)
- [X] T008 [P] Define opaque-token generation, SHA-256 verification, and access-token issuance operations in `services/identity-service/src/main/java/com/stockastic/identity/service/SessionTokenService.java`
- [X] T009 Implement the shared credential operations without logging credential material in `services/identity-service/src/main/java/com/stockastic/identity/service/impl/SessionTokenServiceImpl.java` (depends on T008)
- [X] T010 Refactor login to use `SessionTokenService` and create a root refresh family without changing the ID-US-002 response in `services/identity-service/src/main/java/com/stockastic/identity/service/impl/IdentityAuthenticationServiceImpl.java` (depends on T006 and T009)
- [X] T011 [P] Centralize replacement and terminal-expiry cookie construction with existing name/path/Secure/HttpOnly/SameSite settings in `services/identity-service/src/main/java/com/stockastic/identity/config/RefreshCookieFactory.java`
- [X] T012 Refactor login cookie emission to use `RefreshCookieFactory` in `services/identity-service/src/main/java/com/stockastic/identity/controller/AuthenticationController.java` (depends on T011)
- [X] T013 [P] Add safe `SESSION_INVALID` and current-user denial exception mappings while preserving the existing `ApiErrorResponse` shape in `services/identity-service/src/main/java/com/stockastic/identity/exception/SessionInvalidException.java`, `services/identity-service/src/main/java/com/stockastic/identity/exception/CurrentUserForbiddenException.java`, and `services/identity-service/src/main/java/com/stockastic/identity/exception/GlobalExceptionHandler.java`
- [X] T014 [P] Add versioned refresh success/rejection/replay and current-user success/denial action names in `services/identity-service/src/main/java/com/stockastic/identity/audit/AuditAction.java`

**Checkpoint**: V4 databases upgrade safely, new sessions have family lineage, login remains compatible, and shared credential/cookie/error/audit primitives are ready.

---

## Phase 3: User Story 1 — Continue After Access Expiry (Priority: P1) MVP

**Goal**: Rotate one valid refresh credential and resume eligible read-only requests once, including one coordinated renewal across same-origin tabs.

**Independent Test**: Start with an `ACTIVE` user, expired access token, and valid refresh cookie. Trigger 2–50 eligible reads in one or more tabs; exactly one refresh occurs, one successor is committed with unchanged absolute expiry, each read replays at most once with the new bearer, and no write is replayed.

### Tests for User Story 1

> Write these tests first and demonstrate the relevant failure before production implementation.

- [X] T015 [P] [US1] Add failing unit tests for valid rotation, expiry equality, ineligible account, predecessor reuse, family-only revocation, signing failure, and audit rollback in `services/identity-service/src/test/java/com/stockastic/identity/service/IdentitySessionServiceTest.java`
- [X] T016 [P] [US1] Add failing MockMvc contract tests for refresh request/body/origin validation, login-compatible success, replacement/clearing cookies, no-store headers, and stable error codes in `services/identity-service/src/test/java/com/stockastic/identity/contract/IdentityRefreshContractTest.java`
- [X] T017 [P] [US1] Add failing PostgreSQL tests for V4 backfill, concurrent presentation, one successor, durable replay-family revocation after returned `401`, unrelated-family survival, absolute expiry, and rollback plus `503` when revocation/audit persistence fails in `services/identity-service/src/test/java/com/stockastic/identity/IdentityRefreshPostgresIntegrationTest.java`
- [X] T018 [P] [US1] Add failing redacted audit assertions and exact `identity.session.refresh` bounded `outcome`/`reason` metric assertions for refresh success, rejection, replay, and technical failure in `services/identity-service/src/test/java/com/stockastic/identity/audit/IdentityRefreshAuditTest.java`
- [X] T019 [P] [US1] Add failing Gateway contract tests proving public refresh routing, credentialed cookie forwarding, correlation propagation, origin/CORS policy, and safe `429` behavior in `services/api-gateway/src/test/java/com/stockastic/gateway/IdentityRefreshRouteContractTest.java`
- [X] T020 [P] [US1] Add failing Axios tests for same-tab single flight, safe-method eligibility, no mutation replay, stale Authorization removal, one replay, repeated-401 termination, and no refresh on 403/404/429/5xx in `frontend/tests/unit/gatewaySessionRecovery.test.js`
- [X] T021 [P] [US1] Add failing cross-tab tests for leader election, ephemeral success, waiting-tab `/me` revalidation, leader closure, timeout, sign-out, ambiguous response, and unsupported coordination in `frontend/tests/unit/sessionCoordinator.test.js`

### Implementation for User Story 1

- [X] T022 [P] [US1] Define the refresh operation and result boundary in `services/identity-service/src/main/java/com/stockastic/identity/service/IdentitySessionService.java`
- [X] T023 [US1] Implement row-locked transactional rotation, eligibility checks, absolute expiry, one successor, and replay-family revocation with mandatory audit; return a committed replay-rejection result instead of throwing inside the transaction, and roll back revocation/rotation on persistence or audit failure for controller-level `503` mapping in `services/identity-service/src/main/java/com/stockastic/identity/service/impl/IdentitySessionServiceImpl.java` (depends on T007, T009, T013, T014, and T022)
- [X] T024 [P] [US1] Validate browser Origin/Referer against configured allowed origins without weakening Gateway-only enforcement in `services/identity-service/src/main/java/com/stockastic/identity/config/RefreshOriginValidator.java`
- [X] T025 [US1] Add `POST /api/v1/identity/auth/refresh` with empty-body validation, protected cookie extraction, origin enforcement, replacement/expiry cookie behavior, correlation, no-store headers, generic `401` mapping only after a committed replay-rejection result, and `503` mapping for transaction/audit failure in `services/identity-service/src/main/java/com/stockastic/identity/controller/AuthenticationController.java` (depends on T011, T023, and T024)
- [X] T026 [US1] Record redacted versioned audit outcomes and the exact `identity.session.refresh` counter with bounded contract-defined `outcome`/`reason` tags inside refresh transaction/failure paths, excluding identifiers, correlation, token data, and unbounded text from labels, in `services/identity-service/src/main/java/com/stockastic/identity/service/impl/IdentitySessionServiceImpl.java` (depends on T023)
- [X] T027 [P] [US1] Implement Web Locks leader election and Broadcast Channel transient completion/invalidation messages without browser persistence in `frontend/src/api/sessionCoordinator.js`
- [X] T028 [US1] Replace same-tab-only renewal with coordinated refresh, remove stale Authorization before one safe replay, and fail closed on ambiguous outcomes in `frontend/src/api/gatewayClient.js` (depends on T027)
- [X] T029 [US1] Connect runtime expiry/invalidation callbacks to coordinated refresh without marking refresh success as authenticated in `frontend/src/store/sessionEffects.js` (depends on T028)

**Checkpoint**: User Story 1 is independently usable for runtime access expiry and passes unit, contract, PostgreSQL concurrency, Gateway, and frontend coordination tests.

---

## Phase 4: User Story 2 — Restore Identity After Reload (Priority: P1)

**Goal**: Restore authoritative current-user context after startup/reload without persisted authentication state or protected-content flashes.

**Independent Test**: Hard reload with a valid refresh cookie and no access token. The app runs `/me` → `401` → one refresh → one `/me` replay, retains the new in-memory token, normalizes the verified user, and enables the correct route only after `/me` succeeds. An in-lifetime remount with a valid token reaches `/me` without refresh.

### Tests for User Story 2

> Write these tests first and demonstrate the relevant failure before production implementation.

- [X] T030 [P] [US2] Add failing unit tests for authoritative subject lookup, `INVESTOR`/`ADMIN`/`REVIEWER` mapping, KYC decision matrix, unsupported values, missing account, and denied existing account in `services/identity-service/src/test/java/com/stockastic/identity/service/CurrentUserServiceTest.java`
- [X] T031 [P] [US2] Add failing MockMvc contract tests for the exact flat `/me` DTO, null non-investor fields, no-store/no-Set-Cookie behavior, no mutation, and stable 401/403/503 errors in `services/identity-service/src/test/java/com/stockastic/identity/contract/IdentityCurrentUserContractTest.java`
- [X] T032 [P] [US2] Add failing security tests proving valid JWT issuer/audience/expiry validation and `/me` access for `INVESTOR`, `ADMIN`, and `REVIEWER` only in `services/identity-service/src/test/java/com/stockastic/identity/IdentityCurrentUserSecurityTest.java`
- [X] T033 [P] [US2] Add failing Gateway tests proving `/me` requires bearer authentication, routes only through Identity discovery, preserves correlation, never uses the refresh cookie as authorization, and does not relax bearer/role enforcement for representative downstream protected routes after `/me` succeeds in `services/api-gateway/src/test/java/com/stockastic/gateway/IdentityCurrentUserRouteContractTest.java`
- [X] T034 [P] [US2] Add failing integration tests for hard reload, in-lifetime remount, one refresh plus one `/me` replay, flat-response normalization, token preservation, duplicate bootstrap, and no protected-content flash in `frontend/tests/integration/sessionBootstrap.test.js`
- [X] T035 [P] [US2] Add failing state/storage tests proving authenticated status, current user, claims, and credentials are absent from Redux persistence and late generations cannot hydrate state in `frontend/tests/unit/sessionState.test.js`

### Implementation for User Story 2

- [X] T036 [P] [US2] Create the stable six-field role-aware response record in `services/identity-service/src/main/java/com/stockastic/identity/dto/response/CurrentUserResponse.java`
- [X] T037 [P] [US2] Define verified-subject current-user lookup in `services/identity-service/src/main/java/com/stockastic/identity/service/CurrentUserService.java`
- [X] T038 [US2] Implement authoritative account lookup, exact 401/403 classification, supported-role validation, the investor eligibility matrix, versioned redacted current-user success/denial audit evidence, and the exact `identity.current_user.read` counter with bounded contract-defined `outcome`/`reason` tags in `services/identity-service/src/main/java/com/stockastic/identity/service/impl/CurrentUserServiceImpl.java` (depends on T036, T037, T013, and T014)
- [X] T039 [US2] Add read-only `GET /api/v1/identity/me` using the validated JWT subject with no-store headers and no credential/session mutation in `services/identity-service/src/main/java/com/stockastic/identity/controller/CurrentUserController.java` (depends on T038)
- [X] T040 [P] [US2] Add the explicit `/me` matcher for `INVESTOR`, `ADMIN`, and `REVIEWER` before the existing Identity catch-all in `services/identity-service/src/main/java/com/stockastic/identity/config/SecurityConfig.java`
- [X] T041 [P] [US2] Add strict `/me` response validation and login/current-user normalization without fabricating claims in `frontend/src/store/sessionModel.js`
- [X] T042 [US2] Add unavailable state and normalized authenticated-user transitions with generation guards in `frontend/src/store/sessionSlice.js` (depends on T041)
- [X] T043 [US2] Remove session status from redux-persist while retaining non-auth preferences in `frontend/src/store/store.js` (depends on T042)
- [X] T044 [US2] Separate access-token acceptance from current-user hydration and implement bounded authoritative startup recovery in `frontend/src/store/sessionEffects.js` (depends on T028, T041, T042, and T043)
- [X] T045 [US2] Deduplicate React Strict Mode startup work and clean up coordination listeners in `frontend/src/app/SessionBootstrap.jsx` (depends on T044)
- [X] T046 [US2] Keep protected content behind bootstrapping and map authenticated, anonymous, denied/revoked, expired, and unavailable states consistently in `frontend/src/routes/ProtectedRoute.jsx` (depends on T042 and T044)

**Checkpoint**: User Story 2 independently restores authoritative identity for all supported roles and never relies on persisted authentication state.

---

## Phase 5: User Story 3 — Recover Safely From Session Failure (Priority: P2)

**Goal**: Provide deterministic, accessible terminal recovery without loops, unsafe redirects, credential leakage, or stale-state restoration.

**Independent Test**: Exercise invalid/expired/reused/ambiguous refresh, missing account, denied account, malformed `/me`, temporary unavailability, public/protected pages, leader loss, and sign-out races. Each case reaches exactly one approved terminal state with no protected-content flash, automatic write replay, credential exposure, or stale restoration.

### Tests for User Story 3

> Write these tests first and demonstrate the relevant failure before production implementation.

- [X] T047 [P] [US3] Add failing backend failure-contract tests for generic session rejection, cookie expiry, origin denial, missing-account 401, existing-account 403, unsupported-state 503, no-store headers, and redaction in `services/identity-service/src/test/java/com/stockastic/identity/contract/IdentitySessionFailureContractTest.java`
- [X] T048 [P] [US3] Add failing refresh and current-user audit tests proving versioned actor/action/target/outcome/correlation fields, exact bounded metric names/tags, and absence of token, cookie, Authorization, hash, password, identifiers, correlation values, and unbounded text from metric labels in `services/identity-service/src/test/java/com/stockastic/identity/audit/IdentitySessionAuditTest.java`
- [X] T049 [P] [US3] Add failing frontend tests for public-page stability, protected-route sign-in redirect, denied/unavailable distinction, safe return paths, repeated notifications, logout/newer-session races, and ambiguous refresh in `frontend/tests/integration/sessionFailureRecovery.test.js`
- [X] T050 [P] [US3] Add keyboard, focus, live-region, non-color, and no-protected-flash assertions for every recovery state in `frontend/tests/accessibility/sessionRecovery.a11y.test.js`
- [X] T051 [P] [US3] Add stable-layout assertions at 375 px, 768 px, and 1440 px for loading, denied, expired, unavailable, and sign-in recovery in `frontend/tests/responsive/sessionRecovery.responsive.test.js`

### Implementation for User Story 3

- [X] T052 [P] [US3] Complete terminal cookie expiry, generic safe errors, correlation, no-store, and 401/403/503 response handling in `services/identity-service/src/main/java/com/stockastic/identity/controller/AuthenticationController.java`, `services/identity-service/src/main/java/com/stockastic/identity/controller/CurrentUserController.java`, and `services/identity-service/src/main/java/com/stockastic/identity/exception/GlobalExceptionHandler.java`
- [X] T053 [P] [US3] Present stable accessible expired, denied/revoked, unavailable, and recovery actions without changing unrelated layouts in `frontend/src/routes/fallbackPages.jsx`
- [X] T054 [P] [US3] Enforce normalized relative return paths and role-safe fallbacks for session recovery in `frontend/src/routes/redirectPolicy.js`
- [X] T055 [US3] Make sign-out/invalidation/newer generation win over refresh and `/me`, and make leader closure/timeout fail closed in `frontend/src/store/sessionEffects.js` and `frontend/src/api/sessionCoordinator.js` (depends on T027, T044, T053, and T054)
- [X] T056 [P] [US3] Extend frontend error normalization/redaction so session failures expose safe codes and correlation only in `frontend/src/api/errorHandling.js`

**Checkpoint**: All three user stories are independently testable and their integrated failure paths are bounded, accessible, and fail closed.

---

## Phase 6: Polish and Cross-Cutting Evidence

**Purpose**: Publish compatibility details, run the complete evidence matrix, and prepare merge-review proof.

- [X] T057 [P] Update the published Identity endpoint, DTO, stable error-code, role/KYC, cookie, caching, metric, append-only pending-lifecycle-approval retention, and compatibility documentation in `contracts/services/identity-service.md`
- [X] T058 [P] Reconcile the consolidated refresh and current-user summaries, metric names/tags, replay commit semantics, and no-automated-purge retention behavior with the approved feature contract in `contracts/consolidated-api-contracts-v1.md`
- [ ] T059 Run the focused and full Identity unit/contract/security/PostgreSQL suites and record commands/results against the matrix in `specs/005-refresh-session/quickstart.md`
- [X] T060 Run the Gateway route/security contract suite and record cookie, bearer, correlation, downstream-authorization, and `429` evidence in `specs/005-refresh-session/quickstart.md` (depends on T059)
- [X] T061 Run frontend lint, Vitest, and production build and record bootstrap, replay, cross-tab, accessibility, responsive, and storage evidence in `specs/005-refresh-session/quickstart.md` (depends on T060)
- [ ] T062 Execute the two-tab browser scenarios, 10 warm-up plus 100 measured two-second recovery attempts, lost-response/sign-out races, and credential-exposure inspection and record sample count, durations, count within threshold, 95th percentile, and redacted results in `specs/005-refresh-session/quickstart.md` (depends on T061)
- [ ] T063 Map FR-001 through FR-043, AC-001 through AC-014, and SC-001 through SC-012 to concrete evidence, run `git diff --check`, and document any approved residual difference in `specs/005-refresh-session/quickstart.md` (depends on T062)

---

## Dependencies and Execution Order

### Phase dependencies

- **Phase 1 — Setup**: Starts immediately.
- **Phase 2 — Foundational**: Starts after fixture shape is agreed; blocks all production user-story work.
- **Phase 3 — US1**: Starts after Phase 2 and is the MVP increment.
- **Phase 4 — US2**: Starts after Phase 2. Backend `/me` and normalization can proceed in parallel with US1; the complete no-token bootstrap path integrates US1 refresh at T044.
- **Phase 5 — US3**: Depends on completed US1 and US2 state/error boundaries.
- **Phase 6 — Polish**: Depends on every story selected for delivery.

### User-story dependency graph

```text
Setup
  |
Foundation
  |\
  | +--> US2 authoritative /me and startup model
  +----> US1 refresh rotation and safe replay
           \                         /
            +------> US3 failure recovery
                         |
                      Polish
```

### Within each user story

- Write and observe the story tests failing before production implementation.
- Complete data/entity/DTO changes before service orchestration.
- Complete services before controller and frontend integration.
- Complete core behavior before user-facing failure-state integration.
- Stop at each checkpoint and run that story's focused tests independently.

## Parallel Opportunities

- T001 and T002 are independent setup work.
- T003, T004, T008, T011, T013, and T014 target independent foundational files.
- US1 test tasks T015–T021 can be authored in parallel after the foundation contract is fixed.
- US1 backend T022/T024 and frontend T027 can proceed in parallel; T023/T025 and T028/T029 then integrate them.
- US2 test tasks T030–T035 can be authored in parallel.
- US2 backend DTO/service/security tasks T036, T037, and T040 can proceed alongside frontend model task T041.
- US1 and the independent backend/model portions of US2 can proceed concurrently after Phase 2.
- US3 tests T047–T051 and independent implementation tasks T052–T054/T056 can proceed in parallel before T055 integrates races.
- Documentation tasks T057 and T058 can proceed in parallel after implementation stabilizes; T059–T063 are sequential because they update the same evidence file and build on prior validation results.

## Parallel Examples

### User Story 1

```text
Backend track: T015 → T022 → T023 → T025 → T026
Database track: T017 (test) alongside T023, then validate against T005–T007
Gateway track: T019
Frontend track: T020 + T021 → T027 → T028 → T029
```

### User Story 2

```text
Backend track: T030 + T031 + T032 → T036 + T037 + T040 → T038 → T039
Gateway track: T033
Frontend track: T034 + T035 → T041 → T042 + T043 → T044 → T045 + T046
```

### User Story 3

```text
Backend track: T047 + T048 → T052
UX track: T050 + T051 → T053 + T054
Race/safety track: T049 → T055 + T056
```

## Implementation Strategy

### MVP first: User Story 1

1. Complete Phase 1 and Phase 2.
2. Complete US1 backend rotation and frontend safe-read recovery.
3. Run US1 unit, contract, PostgreSQL concurrency, Gateway, and frontend tests.
4. Stop and review strict rotation/replay behavior before adding startup restoration.

### Incremental delivery

1. **Foundation**: migration, lineage, token/cookie/error/audit primitives.
2. **US1**: runtime refresh, one safe replay, and cross-tab coordination.
3. **US2**: `/me`, authoritative startup hydration, and no persisted auth state.
4. **US3**: terminal failure, safe navigation, races, accessibility, and responsive states.
5. **Polish**: published contracts and complete evidence matrix.

### Multi-developer strategy

After Phase 2, one backend/frontend pair can deliver US1 while another pair builds the independent `/me` and startup model portions of US2. Merge US1 before T044 integrates no-token startup refresh. Complete US3 only after both state machines are stable.

## Notes

- `[P]` means different files and no dependency on unfinished work; tasks sharing a file remain ordered.
- Tests are intentionally listed before implementation and must demonstrate the missing behavior first.
- No task adds a third-party dependency, new auth system, direct Identity browser URL, or automatic mutation replay.
- Preserve unrelated work and existing registration/sign-in behavior throughout implementation.
- Commit after each task or cohesive task group and keep evidence traceable to this feature package.
