# Tasks: ID-US-002 Authenticate and Create a Session

**Input**: Design documents from `specs/004-authenticate-session/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [login contract](contracts/id-auth-002-login.md), and [quickstart.md](quickstart.md)

**Tests**: Tests are required by the feature specification, plan, constitution, and quickstart. Write each story's tests first and confirm they fail before its implementation begins.

**Organization**: Tasks are grouped by user story so each user-facing increment can be completed and validated independently after the shared login foundation is in place.

## Format: `[ID] [P?] [Story] Description`

- **[P]** marks work that can proceed in parallel because it targets different files and has no incomplete-task dependency.
- **[US#]** identifies the user story traced from [spec.md](spec.md).
- Every task includes the exact repository path it changes or validates.

## Phase 1: Setup and Contract Alignment

**Purpose**: Establish the feature-specific configuration boundary and retire ambiguity around the current development login fixture before adding authentication behavior.

- [X] T001 [P] Add externalized login-session, cookie, refresh-expiry, throttle, and protected-fingerprint configuration properties in `services/identity-service/src/main/java/com/stockastic/identity/config/LoginSessionProperties.java` and validate required non-secret settings in `services/identity-service/src/test/java/com/stockastic/identity/config/ExternalConfigurationValidationTest.java`.
- [X] T002 [P] Add the Identity-owned forward migration for refresh sessions, failed-login attempts, required indexes/constraints, and compatible administrator role support in `services/identity-service/src/main/resources/db/migration/V4__create_identity_login_sessions.sql`.

---

## Phase 2: Foundational Login and Gateway Boundary

**Purpose**: Create the Identity-only persistence, trusted Gateway metadata path, and security/configuration prerequisites shared by all login stories.

**⚠️ CRITICAL**: Complete this phase before implementing any user-story behavior.

- [X] T003 [P] Add refresh-session persistence and independent-revocation fields in `services/identity-service/src/main/java/com/stockastic/identity/entity/RefreshSessionEntity.java`.
- [X] T004 [P] Add privacy-preserving failed-attempt persistence for identifier/source fingerprints and rolling-window timestamps in `services/identity-service/src/main/java/com/stockastic/identity/entity/FailedLoginAttemptEntity.java`.
- [X] T005 [P] Add identity-only lookup/count/update methods for accounts, credentials, sessions, and failed attempts in `services/identity-service/src/main/java/com/stockastic/identity/repository/UserAccountRepository.java`, `services/identity-service/src/main/java/com/stockastic/identity/repository/UserCredentialRepository.java`, `services/identity-service/src/main/java/com/stockastic/identity/repository/RefreshSessionRepository.java`, and `services/identity-service/src/main/java/com/stockastic/identity/repository/FailedLoginAttemptRepository.java`.
- [X] T006 [P] Add migration and persistence coverage for session isolation, token-hash uniqueness, expiry/revocation fields, attempt fingerprints, indexes, and the role-constraint change in `services/identity-service/src/test/java/com/stockastic/identity/IdentityLoginPostgresIntegrationTest.java` and `services/identity-service/src/test/java/com/stockastic/identity/IdentityMigrationConventionTest.java`.
- [X] T007 Configure the existing JWT issuer and Security boundary to use approved externalized signing/session settings, keep login public through Gateway only, and preserve JWKS/internal-token behavior in `services/identity-service/src/main/java/com/stockastic/identity/config/JwtIssuerConfig.java`, `services/identity-service/src/main/java/com/stockastic/identity/config/JwtIssuerProperties.java`, and `services/identity-service/src/main/java/com/stockastic/identity/config/SecurityConfig.java`.
- [X] T008 Add a Gateway login filter that strips browser-supplied trusted-source metadata, derives one trusted source value, and forwards it only to Identity login in `services/api-gateway/src/main/java/com/stockastic/gateway/filter/LoginClientSourceWebFilter.java` and register it in `services/api-gateway/src/main/java/com/stockastic/gateway/config/GatewaySecurityConfig.java`.
- [X] T009 Add Gateway contract coverage for public login routing, retained generic edge limiting, client-source spoofing removal, and trusted forwarding in `services/api-gateway/src/test/java/com/stockastic/gateway/LoginClientSourceWebFilterTest.java`, `services/api-gateway/src/test/java/com/stockastic/gateway/GatewaySecurityContractTest.java`, and `services/api-gateway/src/test/java/com/stockastic/gateway/EdgePolicyContractTest.java`.

**Checkpoint**: Identity owns the required data model and Gateway supplies only trusted login source metadata; user stories can now be implemented without a second public login path.

---

## Phase 3: User Story 1 — Sign in as an active registered user (Priority: P1) 🎯 MVP

**Goal**: An active registered user can submit valid credentials through Gateway, receive one protected session plus the approved short-lived access context, and reach a safe server-role-authorized destination.

**Independent Test**: With a known active account, submit valid credentials to `POST /api/v1/identity/auth/login` through Gateway and verify exactly one new opaque refresh session, the approved response/cookie, safe in-memory frontend state, and the authorized return/default destination.

### Tests for User Story 1 — write first and confirm failure

- [X] T010 [P] [US1] Add the successful-login request/response/cookie contract test for `POST /api/v1/identity/auth/login` in `services/identity-service/src/test/java/com/stockastic/identity/contract/IdentityLoginContractTest.java`.
- [X] T011 [P] [US1] Add transaction and PostgreSQL integration coverage proving an active account creates exactly one new session per submit, produces a 900-second access context, and leaves independently usable existing sessions intact in `services/identity-service/src/test/java/com/stockastic/identity/IdentityLoginPostgresIntegrationTest.java`.
- [X] T012 [P] [US1] Add service-level credential, active-status, token-claim, cookie-attribute, and audit-redaction tests in `services/identity-service/src/test/java/com/stockastic/identity/service/IdentityAuthenticationServiceTest.java` and `services/identity-service/src/test/java/com/stockastic/identity/audit/AuthenticationAuditTest.java`.
- [X] T013 [P] [US1] Add Gateway-to-browser login-success integration coverage for the approved versioned route, correlation propagation, and `Set-Cookie` forwarding in `services/api-gateway/src/test/java/com/stockastic/gateway/IdentityLoginRouteContractTest.java`.
- [X] T014 [P] [US1] Add frontend successful-sign-in, in-memory-session, and safe return/default-route tests in `frontend/tests/integration/identityLogin.test.js` and `frontend/tests/integration/routeAndSession.test.js`.
- [X] T015 [P] [US1] Add sign-in keyboard, label, password-visibility, focus, live-status, 320px, and 200%-zoom coverage in `frontend/tests/accessibility/identityLogin.a11y.test.js` and `frontend/tests/responsive/identityLogin.responsive.test.js`.

### Implementation for User Story 1

- [X] T016 [P] [US1] Add the validated approved login request representation in `services/identity-service/src/main/java/com/stockastic/identity/dto/request/LoginRequest.java`.
- [X] T017 [P] [US1] Add safe successful-login response representations for access context and server-issued user data in `services/identity-service/src/main/java/com/stockastic/identity/dto/response/LoginResponse.java` and `services/identity-service/src/main/java/com/stockastic/identity/dto/response/AuthenticatedUserResponse.java`.
- [X] T018 [US1] Implement transactional successful authentication—identifier normalization, password verification, ACTIVE eligibility, opaque-token hashing, session persistence, access JWT issuance, and redacted audit success—in `services/identity-service/src/main/java/com/stockastic/identity/service/IdentityAuthenticationService.java` and `services/identity-service/src/main/java/com/stockastic/identity/service/impl/IdentityAuthenticationServiceImpl.java`.
- [X] T019 [US1] Expose the database-backed login controller, set the host-only HttpOnly SameSite=Lax cookie with production/local `Secure` behavior, and preserve the existing safe correlation envelope in `services/identity-service/src/main/java/com/stockastic/identity/controller/AuthenticationController.java` and `services/identity-service/src/main/java/com/stockastic/identity/config/CorrelationIdFilter.java`.
- [X] T020 [US1] Remove the conflicting development public login mapping while retaining the JWKS and internal service-token endpoints in `services/identity-service/src/main/java/com/stockastic/identity/controller/JwtIssuerController.java` and update its coverage in `services/identity-service/src/test/java/com/stockastic/identity/JwtIssuerControllerTest.java`.
- [X] T021 [US1] Add the Gateway-backed login API adapter and map only approved response fields into non-persistent session state in `frontend/src/features/identity/api.js`, `frontend/src/features/identity/state.js`, and `frontend/src/store/sessionSlice.js`.
- [X] T022 [US1] Create the accessible public sign-in form with identifier/password input, show/hide-password state, duplicate-submit guard, loading/success states, password clearing, and no secret persistence in `frontend/src/features/identity/screens/LoginScreen.jsx`.
- [X] T023 [US1] Render the sign-in screen from the canonical public Identity route and redirect an already-authenticated visitor safely in `frontend/src/features/identity/publicRoutes.jsx` and `frontend/src/routes/AppRouter.jsx`.
- [X] T024 [US1] Validate internal requested destinations against server-issued roles and apply the investor, administrator, and unsupported-role defaults in `frontend/src/routes/redirectPolicy.js` and `frontend/src/routes/routeRegistry.js`.

**Checkpoint**: A valid active user can sign in through Gateway and receive the approved browser-managed session plus safe navigation without exposing a refresh credential.

---

## Phase 4: User Story 2 — Receive a safe failed sign-in outcome (Priority: P1)

**Goal**: Unknown identifiers, wrong passwords, and ineligible account states yield one externally indistinguishable failure; validation, throttling, and unavailable dependencies produce safe, actionable alternatives without a session.

**Independent Test**: Exercise each rejected credential/account state, malformed request, exhausted attempt window, and unavailable dependency; verify the specified status/code/message/retryability parity and that no usable session exists.

### Tests for User Story 2 — write first and confirm failure

- [X] T025 [P] [US2] Add controller contract tests for `VALIDATION_ERROR`, identical `INVALID_CREDENTIALS`, `RATE_LIMITED`, and `AUTHENTICATION_UNAVAILABLE` envelopes in `services/identity-service/src/test/java/com/stockastic/identity/contract/IdentityLoginContractTest.java` and `services/identity-service/src/test/java/com/stockastic/identity/contract/IdentityLoginValidationTest.java`.
- [X] T026 [P] [US2] Add service/integration tests for unknown identifiers, wrong passwords, blocked/deleted/inactive accounts, source-isolated five-attempt rolling windows, retry expiry, and no-partial-session failures in `services/identity-service/src/test/java/com/stockastic/identity/service/IdentityAuthenticationServiceTest.java` and `services/identity-service/src/test/java/com/stockastic/identity/IdentityLoginPostgresIntegrationTest.java`.
- [X] T027 [P] [US2] Add frontend tests for safe validation, generic unauthorized parity, rate-limited, unavailable, unexpected-error, retry-by-user-only, focus-to-summary, and password-clearing states in `frontend/tests/integration/identityLogin.test.js` and `frontend/tests/accessibility/identityLogin.a11y.test.js`.

### Implementation for User Story 2

- [X] T028 [US2] Implement fingerprinted failed-attempt counting/recording, pre-verification throttle enforcement, generic credential failure behavior, and rollback/no-partial-session handling in `services/identity-service/src/main/java/com/stockastic/identity/service/impl/IdentityAuthenticationServiceImpl.java`, `services/identity-service/src/main/java/com/stockastic/identity/repository/FailedLoginAttemptRepository.java`, and `services/identity-service/src/main/java/com/stockastic/identity/config/LoginSessionProperties.java`.
- [X] T029 [US2] Add stable login exception types and map them into the existing safe error envelope without internals or sensitive values in `services/identity-service/src/main/java/com/stockastic/identity/exception/InvalidCredentialsException.java`, `services/identity-service/src/main/java/com/stockastic/identity/exception/LoginRateLimitedException.java`, `services/identity-service/src/main/java/com/stockastic/identity/exception/AuthenticationUnavailableException.java`, and `services/identity-service/src/main/java/com/stockastic/identity/exception/GlobalExceptionHandler.java`.
- [X] T030 [US2] Require the Identity authentication path to accept the throttle source only after the existing Gateway-only boundary succeeds, and reject/ignore untrusted direct input in `services/identity-service/src/main/java/com/stockastic/identity/config/GatewayOnlyFilter.java` and `services/identity-service/src/main/java/com/stockastic/identity/controller/AuthenticationController.java`.
- [X] T031 [US2] Record redacted audit success/failure outcomes and preserve correlation evidence without credential, token, raw identifier, or raw client-source values in `services/identity-service/src/main/java/com/stockastic/identity/audit/AuditAction.java`, `services/identity-service/src/main/java/com/stockastic/identity/audit/AuditEventService.java`, and `services/identity-service/src/main/java/com/stockastic/identity/service/impl/IdentityAuthenticationServiceImpl.java`.
- [X] T032 [US2] Render all safe sign-in failure states, disable duplicate submission, clear the password after completion, and expose retry only after explicit user action in `frontend/src/features/identity/screens/LoginScreen.jsx` and `frontend/src/api/errorHandling.js`.

**Checkpoint**: Every failed authentication outcome is safe, non-disclosing, properly throttled, and leaves the browser and Identity schema without a newly usable session.

---

## Phase 5: User Story 3 — Navigate between registration and sign-in safely (Priority: P2)

**Goal**: Anonymous visitors can move between the existing registration journey and canonical sign-in route without credential/session transfer, and sign-in never follows an unsafe or unauthorized return target.

**Independent Test**: Start at `/sign-in`, navigate to registration, complete its existing success state, return to `/sign-in`, then test invalid, external, and role-forbidden `returnTo` values after a valid sign-in.

### Tests for User Story 3 — write first and confirm failure

- [X] T033 [P] [US3] Add canonical registration/sign-in navigation and no-secret-route-state coverage in `frontend/tests/integration/identityRegistrationRecovery.test.js` and `frontend/tests/integration/identityLogin.test.js`.
- [X] T034 [P] [US3] Add authorized, invalid, external, and role-forbidden post-login return-destination coverage in `frontend/tests/integration/routeAndSession.test.js` and `frontend/tests/contract/gatewayCapabilityMapping.test.js`.

### Implementation for User Story 3

- [X] T035 [US3] Add the canonical account-creation action to the sign-in experience without route-state secrets in `frontend/src/features/identity/screens/LoginScreen.jsx` and `frontend/src/features/identity/publicRoutes.jsx`.
- [X] T036 [US3] Preserve the established registration-success return to `/sign-in` while preventing credentials, tokens, account state, and error details from crossing navigation in `frontend/src/features/identity/screens/RegistrationScreen.jsx` and `frontend/src/features/identity/routes.jsx`.
- [X] T037 [US3] Enforce safe return-target parsing and authoritative protected-route re-evaluation after navigation in `frontend/src/routes/redirectPolicy.js` and `frontend/src/routes/ProtectedRoute.jsx`.

**Checkpoint**: Registration and login form a safe bidirectional anonymous journey, and all post-login navigation is constrained by canonical internal routes and server-issued role context.

---

## Phase 6: Polish and Cross-Cutting Validation

**Purpose**: Complete quality evidence, configuration documentation, and full-feature validation without expanding scope.

- [X] T038 [P] Add security-boundary regression coverage for Gateway-only access, CORS/credentials, no direct browser Identity access, and safe login error serialization in `services/identity-service/src/test/java/com/stockastic/identity/IdentitySecurityContractTest.java` and `services/api-gateway/src/test/java/com/stockastic/gateway/GatewaySecurityContractTest.java`.
- [X] T039 [P] Add frontend non-persistence/redaction regression coverage for passwords, access tokens, refresh credentials, headers, URL state, and private error details in `frontend/tests/integration/safetyEvidence.test.js`, `frontend/tests/unit/stateBoundaries.test.js`, and `frontend/tests/helpers/redaction.js`.
- [X] T040 [P] Run the focused Identity suite from `services/identity-service` using the command documented in `specs/004-authenticate-session/quickstart.md`.
- [X] T041 [P] Run the focused Gateway suite from `services/api-gateway` using the command documented in `specs/004-authenticate-session/quickstart.md`.
- [X] T042 [P] Run frontend lint, test, and build from `frontend` using the commands documented in `specs/004-authenticate-session/quickstart.md`, distinguishing a Windows runner-permission failure from an application-test failure.
- [ ] T043 Execute the manual browser cookie, parallel-session, Gateway route, role-navigation, keyboard, visible-focus, 320px, and 200%-zoom checks in `specs/004-authenticate-session/quickstart.md` and attach only redacted evidence to the feature handoff.

---

## Dependencies and Execution Order

### Phase Dependencies

```text
Phase 1 (setup/contract alignment)
  -> Phase 2 (shared Identity and Gateway foundation)
    -> Phase 3 (US1: valid sign-in MVP)
      -> Phase 4 (US2: safe failed outcomes)
        -> Phase 5 (US3: registration/navigation safety)
          -> Phase 6 (cross-cutting validation)
```

- **Phase 1** starts immediately. T001 and T002 can run in parallel.
- **Phase 2** depends on Phase 1. T003–T006 can progress in parallel where their file dependencies permit. T007–T009 require the relevant shared configuration/model decisions.
- **US1** depends on the completed foundation and is the MVP. It includes both backend and frontend because a successful login requires the Gateway route, protected cookie, in-memory session state, and safe navigation as one outcome.
- **US2** depends on US1's authentication orchestration but is independently verifiable with invalid/ineligible credentials and no active session.
- **US3** depends on the sign-in screen and redirect policy from US1; it is independently verifiable as an anonymous navigation and safe-return flow.
- **Phase 6** runs only after the desired story phases are complete.

### User Story Dependencies

- **US1 (P1)**: Starts after Phase 2; no dependency on another user story. This is the recommended MVP.
- **US2 (P1)**: Starts after US1's core login orchestration; extends it with safe error and throttle behavior rather than creating a second login path.
- **US3 (P2)**: Starts after US1's public sign-in route and redirect policy; it retains the existing registration scope and adds no automatic sign-in.

### Parallel Opportunities

- Phase 1: T001 and T002.
- Phase 2: T003, T004, T005, and T006 after the migration shape is agreed.
- US1 tests: T010–T015 can be written in parallel; T016 and T017 can be implemented in parallel after those contract decisions settle.
- US2 tests: T025–T027 can be written in parallel.
- US3 tests: T033 and T034 can be written in parallel.
- Validation: T038–T042 can run in parallel when the implementation is stable.

## Parallel Example: User Story 1

```text
Task: "T010 — Add API login contract coverage in services/identity-service/src/test/java/com/stockastic/identity/contract/IdentityLoginContractTest.java"
Task: "T013 — Add Gateway login route coverage in services/api-gateway/src/test/java/com/stockastic/gateway/IdentityLoginRouteContractTest.java"
Task: "T014 — Add successful browser-flow coverage in frontend/tests/integration/identityLogin.test.js"
Task: "T015 — Add accessibility/responsive coverage in frontend/tests/accessibility/identityLogin.a11y.test.js and frontend/tests/responsive/identityLogin.responsive.test.js"
```

## Implementation Strategy

### MVP First — User Story 1

1. Complete Phases 1 and 2 so the data model, Gateway trust boundary, external configuration, and existing fixture replacement are unambiguous.
2. Complete US1 tests before US1 production tasks.
3. Complete T016–T024 and validate an active investor sign-in end-to-end through Gateway.
4. Stop and validate US1 independently before adding failure/throttle behavior or registration-navigation refinements.

### Incremental Delivery

1. Deliver US1: active-account authentication, one protected session, safe access context, and role-aware navigation.
2. Deliver US2: generic non-disclosure, validation, rate limiting, availability behavior, and redacted audit evidence.
3. Deliver US3: canonical registration/sign-in travel and return-target hardening.
4. Complete Phase 6 before merge, including all applicable test and manual evidence.

### Guardrails

- Do not create a second public login mapping, direct browser-to-Identity route, alternate authentication provider, persistent browser token store, password-recovery flow, or remembered-device feature.
- Never log or return passwords, password hashes, refresh credentials, raw access tokens, raw client source, internal exceptions, or account-existence/lifecycle details.
- Do not edit an applied Flyway migration; use `V4__create_identity_login_sessions.sql` for Identity-owned schema changes.
- Keep session refresh/rotation and logout/revocation user journeys for ID-US-003 and ID-US-004; this feature only provides the data and independent-session capability they require.
