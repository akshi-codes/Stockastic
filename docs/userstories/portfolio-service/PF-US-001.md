# PF-US-001 - Create Portfolio Account and Wallet

## Story Metadata and Traceability

- **Epic/capability:** Portfolio account, wallet, and financial ownership foundation
- **Sprint / status:** Sprint 1 / To Do
- **Priority / estimate:** Medium / 5 points
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio Service
- **Owned schema:** `portfolio`
- **Branch:** `feature/PF-US-001-create-portfolio-account-wallet`
- **Last reviewed:** 2026-09-11
- **Backlog source:** [`docs/planning/backlog.md`](../../planning/backlog.md), PF-US-001
- **Plan source:** [`docs/planning/plan.md`](../../planning/plan.md), Sprint 1 and Portfolio ownership matrix
- **Primary dependency:** `ID-US-001` — Register an investor account
- **Other dependencies:** `PF-SPEC-001` (the approved Portfolio specification package), `PLAT-005`, `PLAT-006`
- **Live-tracker status:** Not available in this workspace; confirm sprint, status, and owners against
  the approved live tracker before release.
- **Additional developer requirements:** None supplied beyond the approved story and the provided `ID-US-001` reference.

The repository planning files are the available versioned planning baseline. The supplied `ID-US-001.md`
is treated as an upstream contract reference, not as an instruction to change Identity behavior. If the
live tracker differs from this baseline, the discrepancy must be resolved before release rather than
guessed.

## User Story

As an authenticated investor,
I want the platform to create or retrieve my Portfolio account and wallet,
so that portfolio-owned financial workflows have one protected account and wallet to use.

The measurable outcome is that one investor identity maps to at most one Portfolio account and one
wallet, with configured-currency balances initialized to zero and no duplicate wallet created during
retries or concurrent requests.

### Approved backlog baseline

The backlog wording is preserved here for traceability: “As a authenticated investor, I want the
platform to create Portfolio Account and Wallet, so that this capability works consistently across its
owning service and dependent workflows.”

The three approved backlog acceptance criteria are expanded below as AC-001 through AC-005 without
changing their intent:

1. Exactly one Portfolio account and wallet are created/retrieved per investor through an idempotent
   Identity-triggered or lazy-create contract.
2. Initial available and locked balances are zero in the configured currency and cannot be
   client-supplied.
3. Creation is transactional, ownership-protected, and produces no duplicate wallet under concurrency.

The backlog delivery slices remain: T1 contract and decisions; T2 data model and migration; T3 domain
implementation; T4 approved integration and failure handling; T5 operations and audit evidence; and T6
unit, repository, security, contract, concurrency/idempotency, and end-to-end verification.

## Scope

**Repository:** Stockastic monorepo.

**Module:** `services/portfolio-service` and its approved Portfolio contract/specification artifacts.

**Frontend:** The frontend scope is limited to the existing protected Portfolio wallet experience and
its read-only, Gateway-bound presentation contract. No new browser route, browser mutation, client-owned
financial state, or direct Portfolio-service access is approved. The conditional enablement, schema gate,
UX states, privacy boundary, accessibility requirements, expected frontend files, and test evidence are
defined below. All backend scope and ownership remain unchanged.

**Backend:** Portfolio account and wallet creation/retrieval, ownership enforcement, transactional
initialization, duplicate/concurrency protection, safe errors, correlation, audit integration, and
verification.

**Database:** Portfolio-owned PostgreSQL schema only. The account and wallet records, constraints,
indexes, precision, currency, and status fields belong to `portfolio`. Cross-schema foreign keys and
writes to Identity tables are prohibited; `userId` is a logical identifier from the Identity contract.

**External services:** Identity for the authoritative investor identity and account state through the
approved authenticated internal contract. The API Gateway remains the sole public entry point, but
no public PF-US-001 route is in scope. No direct database access to Identity is allowed.

**In scope:**

- One Portfolio account per authoritative Identity `userId`.
- One wallet owned by that Portfolio account.
- Configured INR-only v1 currency, injected by Portfolio configuration.
- Zero initial available and locked balances.
- Safe create-or-retrieve behavior, transactionality, ownership checks, and concurrency protection.
- Audit, correlation, structured failure evidence, migration, and applicable tests.

**Out of scope:**

- Registration, login, refresh, logout, password, session, KYC, or consent behavior owned by Identity.
- Funding, withdrawal, OTP, reservations, holdings, ledger movements, settlement, P&L, or reports.
- Portfolio-to-Identity database reads or writes.
- Client-supplied balances, currency overrides, or wallet mutations during creation.
- Notifications, provider integrations, or new brokers/caches.

### Downstream impact

`PF-US-002` and `PF-US-003` depend on this account/wallet foundation for reservations. Later wallet,
ledger, funding, settlement, and Portfolio demo stories also depend on its ownership and initialization
invariants. No downstream story may bypass the Portfolio account or create a substitute wallet.

## Frontend and Experience Boundary

PF-US-001 defines a frontend-only read/presentation specification for the existing Portfolio experience;
it does not move account or wallet ownership into the browser. The browser must never call
`/internal/v1/portfolio/account-wallet`, a Portfolio service URL, or a database, and must never create,
initialize, repair, reconcile, calculate, or mutate wallet state. No browser mutation for account or
wallet creation is permitted. The owning Portfolio response is authoritative for every displayed value.

### Existing route and current architecture baseline

- Use the existing protected `/portfolio/wallet` route. Do not add a new Portfolio route or change the
  application shell, navigation, authentication guard, session lifecycle, redirect behavior, or route
  authorization model.
- Reuse the existing `features/portfolio/` lane, `portfolioApi` adapter, Gateway client, common error
  normalization/redaction, correlation handling, and capability registry.
- The existing adapter maps the wallet capability to `GET /api/v1/portfolio/wallet` but intentionally
  rejects the request while the read contract is gated. This behavior is required until the schema gate
  below is satisfied.
- The current protected route is authenticated-only. Access denial remains a route/service outcome and
  is not reimplemented as client authorization logic.

### Schema and Gateway enablement gate

The wallet view remains gated and makes no wallet request until Portfolio publishes and approves all of
the following owner artifacts:

1. A versioned wallet read response schema, including the authoritative account/wallet display values,
   statuses, timestamps, and balance meanings. This specification deliberately invents no response field.
2. Portfolio-owned authorization semantics for the authenticated investor and the Gateway mapping for
   `GET /api/v1/portfolio/wallet`.
3. Approved empty/not-yet-created semantics, availability and freshness semantics, integrity-conflict
   semantics, and safe error mapping for validation, denied, unavailable, delayed, stale, and failure
   outcomes.
4. Approved fixtures matching those response and error shapes.

Until these approvals exist, the UI presents a gated/unavailable explanation that states no wallet request
was made and gives safe support guidance. It must not substitute local fields, infer an absent wallet,
create a fallback endpoint, enable a guessed flow, or represent an account-without-wallet condition as a
browser repair action. The missing approval is a release dependency for the wallet view, not a frontend
implementation decision.

**Current frontend status (2026-09-21):** The repository implementation preserves this closed gate. The
approved Portfolio wallet response schema, investor authorization semantics, empty-result semantics,
availability/freshness meanings, safe error mapping, and owner-approved fixtures remain required before
the wallet view can issue `GET /api/v1/portfolio/wallet` or render Portfolio-owned financial fields.

### Frontend user scenarios

1. **Protected entry:** An authenticated investor opens `/portfolio/wallet`, reaches the existing shell,
   and sees either the approved wallet view or the gated-contract message. An unauthenticated investor is
   handled by the existing protected-route redirect; an unauthorized investor sees the existing safe
   denied outcome.
2. **Read-only wallet display:** After the schema gate opens, the screen requests only the approved
   Gateway path and presents the authoritative account/wallet result without calculating or persisting
   financial state.
3. **Zero balance:** A successful authoritative response whose approved balance value is zero is shown as
   zero, with its currency and status labels from the approved response. Zero is not shown as unavailable,
   delayed, stale, or not-yet-loaded.
4. **Empty/not-yet-created:** An approved legitimate empty result is shown with Portfolio’s exact empty
   meaning and safe next/support guidance. It never starts account or wallet creation.
5. **Recovery and uncertainty:** Validation, denied, unavailable, delayed, stale, and general failure
   outcomes use safe text and the approved status semantics. Retry is offered only for an approved safe
   read retry; timeout ambiguity or an unsafe mutation is never replayed because this story has no browser
   mutation.

### Functional frontend requirements

- **FR-FE-001:** The route must use the existing protected `/portfolio/wallet` route and existing shell;
  no route or guard duplication is allowed.
- **FR-FE-002:** Browser requests, when the gate is open, must use the existing Gateway client and only
  approved `/api/v1/portfolio/**` paths. The frontend must never call `/internal/v1/portfolio/account-wallet`
  or a direct service URL.
- **FR-FE-003:** While the schema gate is closed, `portfolioApi.wallet()` must not issue a network request
  and the screen must expose the gated state.
- **FR-FE-004:** The view must represent loading, successful display, empty/not-yet-created, validation,
  access denied, unavailable service, delayed response, stale data, zero balance, and general failure as
  distinct meanings. Not-yet-loaded values must not be rendered as zero.
- **FR-FE-005:** Portfolio response values, statuses, timestamps, availability, freshness, duplicate/retrieved
  meaning, and safe errors must be presented as authoritative. The browser must not infer, calculate,
  repair, normalize away, or overwrite financial state.
- **FR-FE-006:** Recoverable read failures must provide a safe retry or support path. Retry labels and
  behavior must not imply wallet creation or a second wallet.
- **FR-FE-007:** No account/wallet creation, initialization, repair, balance calculation, mutation, or
  client-owned financial workflow is exposed by this story.
- **FR-FE-008:** Correlation-linked safe errors may guide support where the existing shared error contract
  exposes a safe identifier; raw diagnostics are never shown.

### Accessibility requirements

- Meet WCAG 2.1 AA using semantic page headings, landmarks, labelled regions, accessible names, visible
  focus, logical keyboard order, keyboard-operable retry/support actions, and no keyboard traps.
- Use the existing `AsyncState`, `StateMessage`, `StatusAnnouncement`, `FocusManager`, `FormError`, and
  related shared primitives before creating any equivalent component.
- Announce loading completion, gated/unavailable status, stale/delayed status, and errors through text and
  the existing live-region patterns. Do not communicate meaning by color alone.
- If approved wallet data is tabular or dense, preserve header associations and provide controlled
  accessible scrolling or reflow. Keep labels and primary actions reachable at all zoom levels.
- Respect `prefers-reduced-motion`; do not add non-essential animation.

### Responsive requirements

- Support 320 CSS pixels and 200% zoom without clipping, hidden labels, or unreachable actions.
- Reuse `PageHeader`, `PageContainer`/layout primitives, `Card`, `DataTable` where applicable, and the
  existing responsive token/breakpoint system. Dense account or balance content must stack/reflow or use
  controlled horizontal scrolling with an accessible name and preserved column context.
- Use the configured sans-serif font stack, existing spacing/typography/color tokens, existing Stockastic brand assets, and the
  existing application visual language. Do not add fonts, random icons, external UI libraries, competing
  CSS systems, or duplicate components.
- Portfolio screens use the existing shell, PageContainer/PageHeader, Card, Stack/Grid, feedback, status,
  number, and table primitives so headings, account/wallet summaries, balance/currency presentation,
  freshness indicators, safe retry/support actions, and state messaging remain visually consistent.
- The shell and portfolio screens must reflow at 320 CSS pixels and 200% zoom, retain visible keyboard
  focus, and communicate status through text and semantic live regions as well as any non-color cue.

### Privacy and security requirements

- Keep response data and request state in feature-local in-memory state only. Do not store balances,
  account IDs, wallet IDs, request metadata, correlation data beyond approved transient handling,
  credentials, tokens, or private financial payloads in Redux, browser storage, URLs, or logs.
- Do not expose stack traces, SQL details, internal URLs, service topology, tokens, or sensitive identity
  information in UI copy, diagnostics, fixtures, screenshots, or test evidence.
- Treat Gateway authentication/session behavior and Portfolio authorization as authoritative. Do not let
  a client-supplied identifier select another investor’s account or wallet.
- Do not automatically replay unsafe wallet mutations; this story defines no browser mutation at all.

### Required reusable components and inspected architecture

The implementation must search and reuse the complete `frontend/` tree before adding anything. Existing
reusable components include `AsyncState`, `LoadingState`, `EmptyState`, `ErrorState`, `StateMessage`,
`StatusIndicator`, `DataTable`, `KeyValueList`, `NumberDisplay`, `FocusManager`, `StatusAnnouncement`,
`PageHeader`, `PageContainer`, `Section`, `Card`, `Button`, `Table`, and the existing shell/layout
primitives. Existing design foundations include `frontend/src/design/tokens.css`, `theme.js`, the
responsive breakpoints, reduced-motion rule, typography tokens, Stockastic logos/icons, and the existing
portfolio state vocabulary (`zero`, `delayed`, `stale`, and `not-yet-loaded`). No new shared component is
required by this specification unless implementation proves a reusable gap that cannot be met by these
components.

### Expected frontend files to modify or create

No new frontend file is required by the specification baseline. If the schema gate opens, expected
modifications are limited to the following existing files and relevant existing tests:

- `frontend/src/features/portfolio/api.js` — keep the Gateway-only adapter and enable the approved read
  contract only after approval; never add the internal route.
- `frontend/src/features/portfolio/state.js` — map only approved Portfolio meanings to local ephemeral
  presentation state; retain explicit zero/unavailable/delayed/stale/not-yet-loaded distinctions.
- `frontend/src/features/portfolio/screens/WalletScreen.jsx` — present the approved read-only states using
  existing shared components and accessible announcements.
- `frontend/tests/contract/portfolioWalletGate.test.js` — extend Gateway-only, gate, schema, and no-internal-
  endpoint coverage.
- `frontend/tests/integration/domainUxStates.test.js` and relevant portfolio integration tests — cover all
  required state meanings, safe retry, authoritative response handling, and non-persistence.
- `frontend/tests/accessibility/coreFlows.a11y.test.js` — extend semantic, keyboard, focus, announcement,
  non-color, and reduced-motion checks for the wallet view.
- `frontend/tests/responsive/coreFlows.responsive.test.js` — extend 320 CSS pixel and 200% zoom/reflow or
  controlled-scroll checks.

`frontend/src/features/portfolio/routes.jsx`, `frontend/src/routes/routeRegistry.js`,
`frontend/src/routes/ProtectedRoute.jsx`, `frontend/src/api/gatewayClient.js`,
`frontend/src/api/capabilityRegistry.js`, and `frontend/src/api/errorHandling.js` are existing boundaries
to preserve; they should not change unless a separately approved contract requires a minimal compatible
update. No backend file is part of this frontend specification.

### Backend files explicitly excluded from modification

This frontend scope must not modify Java, Spring Boot, Flyway, database, Identity, Portfolio backend,
Portfolio internal-controller, Portfolio persistence, API Gateway service, or backend contract files. It
must not call or expose `POST /internal/v1/portfolio/account-wallet`, add direct service URLs, add database
access, or create substitute backend behavior.

### Schema, Gateway, and test acceptance criteria

- The wallet route remains gated until the Portfolio-owned versioned read schema, authorization semantics,
  empty semantics, availability/freshness semantics, safe errors, and approved fixtures are available.
- With the gate closed, tests prove no network request is made and no internal endpoint string or direct
  service URL is used.
- With the gate open and approved fixtures, tests cover Gateway-only routing; loading, success, empty,
  denied, unavailable, stale, delayed, zero, not-yet-loaded, validation, and failure states; safe retry;
  authoritative display; no calculation/repair/mutation; and no Redux/browser-storage persistence.
- Accessibility tests cover semantic structure, keyboard navigation, visible focus, focus management,
  status/error announcements, labels, and non-color status meaning.
- Responsive tests cover 320 CSS pixels, 200% zoom, dense-value reflow or controlled accessible scrolling,
  and reachable actions. Tests use existing helpers and synthetic/approved fixtures only.
- Any missing schema or Gateway approval is reported as a release-blocking dependency in this story; no
  inferred response field or unsupported flow is enabled.

## Access and Ownership

- **Access classification:** Authenticated `identity-service` principal through the approved internal
  Portfolio contract. No Gateway or browser route is in scope for PF-US-001.
- The authenticated subject is the source of ownership. The client must not choose an arbitrary
  `userId`, portfolio ID, wallet ID, opening balance, or currency.
- Portfolio validates the user/service identity at its own boundary. Gateway routing alone is not
  authorization.
- The Identity dependency establishes that the user is a valid investor account. `ID-US-001` starts
  the investor as `ACTIVE` with KYC status `NOT_SUBMITTED`; this story does not modify those states.
- Requests with missing, invalid, or mismatched identity are rejected safely. No investor can read or
  create another investor's portfolio through this story.
- Admin authority does not grant investor ownership unless a separately approved administrative
  contract explicitly defines that behavior; no such contract is in scope here.

## Preconditions and Postconditions

### Preconditions

- The caller or trigger has an authenticated Identity/service principal and a valid logical `userId`.
- The Portfolio database and `portfolio` schema are available at the selected environment.
- The configured v1 currency is known to the service and is not client supplied.
- Required Gateway/internal authentication and correlation configuration is present.

### Successful postcondition

- Exactly one Portfolio account exists for the investor.
- Exactly one wallet exists for that account.
- Available and locked balances are zero in the configured currency.
- The response, if the selected contract returns one, contains only approved identifiers and safe
  state; it never contains credentials, tokens, or unrelated investor data.
- The create/retrieve result is durable and auditable through the Portfolio-owned audit boundary,
  using the currently applicable PLAT-011/audit-event-v1 alignment.

### Failure, retry, and timeout postconditions

- Validation, authorization, dependency, or persistence failure does not create a partial account or
  wallet.
- A retry after a successful but ambiguous response returns the existing authoritative result rather
  than creating another wallet.
- A concurrent request produces one committed account-wallet pair; the losing request retrieves or
  safely reports the already-created result according to the approved contract.
- An unresolved transaction outcome is not reported as a new successful financial state without
  reconciliation.

## Functional Flow

1. An authenticated investor workflow supplies the authoritative logical `userId`; no client balance,
   wallet identifier, portfolio identifier, or currency is accepted as an input.
2. Portfolio validates the boundary identity, request shape, account eligibility, and configured
   currency. Identity remains the owner of user/account/KYC state.
3. Portfolio checks for an existing account and wallet using ownership-safe queries.
4. If both exist and are valid, Portfolio returns the existing authoritative result without creating
   another record.
5. If neither exists, Portfolio creates the account and wallet in one transaction, using zero for
   both balances and the configured currency.
6. Database uniqueness and transaction/concurrency controls handle races. A duplicate-key race is
   translated into safe retrieval or the approved conflict response, never a second wallet.
7. Portfolio records the approved audit outcome in the same required transaction boundary and returns
   a safe response with the correlation identifier.

### Alternate and failure flows

- Missing or malformed identity: return the approved authentication/validation error; create nothing.
- User not found, inactive, or not eligible under the approved Identity contract: return a safe
  dependency/eligibility result; do not create Portfolio records.
- Existing account without a wallet: this is a data-integrity condition. Do not silently invent a
  repair policy; surface `Needs confirmation` for the approved repair/reconciliation behavior.
- Existing wallet with conflicting currency or invalid balances: fail safely and raise an operational
  reconciliation signal; do not overwrite financial state.
- Database unavailable or transaction timeout: return an approved dependency/unavailable result; do
  not blindly retry a non-idempotent create.
- Repeated request: return the same account-wallet outcome or the approved idempotent conflict result.

## API Contract

### Approved contract

PF-US-001 uses the authenticated Identity-triggered internal operation
`POST /internal/v1/portfolio/account-wallet`. Only the `identity-service` service
principal may call it, using `X-Internal-Service-Token`, `X-Correlation-Id`, and UUID
`X-Idempotency-Key`. The operation is not exposed through the Gateway or to browsers.

The request contains `userId`, `role=INVESTOR`, and `accountStatus=ACTIVE`; unknown fields,
account/wallet identifiers, balances, currency, wallet status, credentials, tokens, and
other ownership claims are rejected. The safe response contains opaque account/wallet
identifiers, configured INR, zero available/locked balances, `ACTIVE`/`HEALTHY` statuses,
result (`CREATED` or `RETRIEVED`), UTC timestamps, and correlation ID. Replay and mismatch
behavior, safe errors, and audit actions are defined in the feature contract profile.

### Required contract properties

- Public browser traffic, if approved, uses the Gateway `/api/v1` route only; browsers never call
  `/internal/v1` directly.
- Internal traffic uses an approved authenticated `/internal/v1` contract, service identity,
  `X-Correlation-Id`, and the approved mutation idempotency mechanism.
- Request DTOs reject unknown fields and never accept opening balances, wallet status, or arbitrary
  ownership identifiers.
- Responses use explicit DTOs, camelCase JSON, UTC timestamps where applicable, and echo the
  correlation identifier.
- The contract defines duplicate/retry behavior, authorization, dependency failure, and backward
  compatibility in the existing feature contract profile.

### Request and response examples

The approved request and response examples are maintained in the existing PF-US-001 feature contract
profile. They contain no password, token, secret, or unrelated personal/financial data.

### Error Response

The approved service-owned internal contract uses the common safe error envelope with
`timestamp`, HTTP `status`, stable machine-readable `code`, safe `message`, optional `fieldErrors`,
`correlationId`, `retryable`, and approved non-sensitive `details`. PF-US-001 error codes and duplicate
semantics are defined in the feature contract profile. Never expose
stack traces, SQL details, secrets, or sensitive payloads.

### Applicable error cases

- `400 Bad Request` / `VALIDATION_ERROR` or `MALFORMED_REQUEST`: invalid shape or unsupported fields.
- `401 Unauthorized`: missing or invalid investor/service authentication.
- `403 Forbidden`: authenticated principal is not permitted to create or retrieve this resource.
- `404 Not Found`: only if the approved contract intentionally uses non-disclosing dependency/resource
  behavior; do not reveal whether another user's account exists.
- `409 Conflict`: approved duplicate/idempotency or integrity conflict that cannot be safely retrieved.
- `429 Too Many Requests`: only if the approved Gateway policy applies to the selected public route.
- `500 Internal Server Error`: unexpected failure with safe message and correlation ID.
- `503 Service Unavailable`: Identity/database/dependency unavailable where retryability is approved.

## Backend Behavior

- **Controller:** accepts only the approved request DTO, applies boundary validation, obtains the
  authenticated subject/caller context, and delegates to the service layer.
- **Service:** enforces ownership and eligibility, selects create/retrieve behavior, owns the
  transaction, initializes zero balances, handles duplicate/concurrency outcomes, and invokes the
  approved audit boundary.
- **Repository:** performs bounded account/wallet lookup and persistence only. It does not perform
  authorization, business validation, or state transitions.
- **Mapper:** maps approved DTOs/results without exposing JPA entities or internal persistence fields.
- **Error handling:** the existing central exception handler maps stable safe errors and preserves
  correlation, timestamp, status, and retryability conventions.
- **Transactions:** account, wallet, uniqueness outcome, and required audit write succeed or fail as
  one unit. No partial account-wallet state is reported successful.

## Data and Migrations

### Current baseline

The checked-in Portfolio service is a persistence-ready scaffold. `V1__initialize_portfolio_schema.sql`
creates only the owned `portfolio` schema; the existing audit migration creates the append-only audit
boundary. No account or wallet domain tables currently exist.

### Required approved data model

- `portfolio.portfolio_account`: one row per logical Identity `user_id`, with a primary key, unique
  constraint on `user_id`, unique UUID `idempotency_key`, `ACTIVE` status, and UTC timestamps.
- `portfolio.wallet`: one row per portfolio account,
  with a primary key, unique portfolio reference, decimal-safe `available_balance` and
  `locked_balance`, configured `INR` currency, `HEALTHY` status, and UTC timestamps.
- Balances use `NUMERIC(19,2)` and have non-negative constraints.
- Account-to-wallet must be one-to-one through an owner-schema foreign key and uniqueness constraint.
- Indexes must support unique user lookup and account-to-wallet lookup without unbounded scans.
- No cross-schema foreign key to Identity; `user_id` remains a logical identifier.

### Migration and rollback

- Add the versioned Flyway migration using the approved schema, names, precision, statuses, and
  constraints recorded above.
- Do not modify applied migrations or create cross-schema objects.
- Validate clean installation and upgrade from the current scaffold/audit migrations.
- Repository rollback uses an approved forward corrective migration or database backup/snapshot; do
  not manually delete audit history or edit Flyway history in a shared database.
- Representative fixtures must use synthetic identifiers and zero balances only; no personal data.

## Integrations and Dependency Behavior

- **Identity:** supplies/validates the investor identity and account state through the approved contract;
  Portfolio does not read Identity tables. The `ID-US-001` registration response is not itself a
  Portfolio creation trigger unless that behavior is approved in the Identity/Portfolio contract.
- **API Gateway:** sole public entry point; forwards correlation and applies approved routing/security
  policy.
- **Internal authentication:** authenticated service identity is required for internal calls, with
  allowed caller and audience configuration supplied externally.
- **Events/outbox:** no new event is approved for this story. If PF-SPEC-001 selects an Identity
  trigger or Portfolio outbox, producer ownership, schema version, delivery, deduplication, replay, and
  failure semantics must be approved before use.
- **Retries:** only safe idempotent retries are allowed. Timeout ambiguity requires lookup or
  reconciliation before another mutation.
- **Notifications:** no notification is required by PF-US-001.

## Security, Privacy, and Audit

- Do not trust client-supplied user IDs, roles, account IDs, balances, or currency.
- Do not log credentials, tokens, raw personal data, full financial payloads, or database details.
- Enforce authenticated ownership at the Portfolio boundary and in the service layer.
- Store only the minimum logical Identity reference needed by Portfolio; Identity remains owner of
  credentials, account status, KYC state, and consent.
- Record the required service-local state-changing audit event with actor type/id where permitted,
  approved logical action and target, outcome, reason classification, correlation/trace/request
  identifiers, and schema version.
- Until `audit-event-v1` is finally approved, use the current PLAT-011 implementation alignment as a
  constraint only; do not invent a new audit action or field outside that contract.
- Audit metadata must pass the shared redaction policy and its allowlists. Audit failure must not be
  hidden behind a successful financial mutation.

## Observability and Operations

- Propagate or safely generate `X-Correlation-Id`, trace ID, and request ID across Gateway, Portfolio,
  Identity/internal calls, and audit records.
- Emit structured success, duplicate/retrieval, validation, authorization, dependency, and persistence
  failure logs without sensitive payloads.
- Provide metrics for create attempts, successful creates, retrieves, duplicate races, conflicts,
  dependency failures, and transaction failures.
- Expose existing health/readiness evidence; database readiness must be distinguishable from a healthy
  local scaffold profile.
- Surface unresolved account-without-wallet or conflicting-wallet integrity states for operator
  reconciliation without automatically changing balances.

## Acceptance Criteria

### AC-001 — One account and wallet per investor

**Given** an authenticated valid investor identity with no Portfolio records,
**when** the approved PF-US-001 create/retrieve operation is completed,
**then** exactly one Portfolio account and exactly one wallet are durably created for that logical
`userId`, and a repeat of the operation returns the same authoritative result without another wallet.

### AC-002 — Safe initial balances and currency

**Given** a new Portfolio account creation,
**when** Portfolio initializes its wallet,
**then** available and locked balances are zero, the currency is the configured service currency, and
the caller cannot provide or override either balance or currency.

### AC-003 — Transactional and ownership-protected creation

**Given** a request with missing, invalid, unauthorized, or mismatched identity, or a persistence
failure during creation,
**when** Portfolio handles the request,
**then** it returns the approved safe error and creates no unauthorized or partial account-wallet state.

### AC-004 — Concurrent duplicate protection

**Given** two or more valid concurrent create/retrieve operations for the same investor,
**when** they commit against the Portfolio database,
**then** database and service controls produce one account-wallet pair, return safe equivalent results
or the approved duplicate response, and never create a second wallet or duplicate financial effect.

### AC-005 — Dependency and ambiguous-outcome recovery

**Given** Identity, database, or the approved contract boundary is unavailable or a mutation response
times out,
**when** the operation is retried or reconciled,
**then** Portfolio does not blindly repeat an unsafe mutation, exposes a correlation-linked safe
failure/degraded result, and returns the authoritative existing outcome when it can be determined.

## Verification

Evidence must map to AC-001 through AC-005:

- Unit tests for request validation, ownership, configured currency, zero-balance initialization, and
  duplicate-result rules.
- Repository/integration tests for unique user/account and one-to-one account/wallet constraints,
  transaction rollback, clean migration, and upgrade migration.
- Concurrency tests proving one account-wallet pair under simultaneous requests.
- Contract tests for the approved Gateway or internal contract, including correlation, safe response,
  duplicate behavior, authentication, authorization, and dependency errors.
- Security tests proving arbitrary user/account identifiers cannot bypass ownership.
- Audit and redaction tests proving the state change is recorded with safe metadata and correlation.
- Failure/recovery tests for timeout ambiguity, dependency unavailability, duplicate races, and the
  existing-account-without-wallet integrity condition.
- Frontend evidence for this story is conditional on the schema/Gateway gate defined in the Frontend and
  Experience Boundary. While the gate is closed, evidence must prove the existing protected route remains
  gated, no wallet request is made, no internal endpoint is called, and no unsupported response field or
  browser mutation exists. If the gate opens, evidence must cover Gateway-only routing, all applicable UX
  states, safe read retry, redaction/privacy clearing, keyboard and focus behavior, accessible status/error
  announcements, 320 CSS pixel reflow, 200% zoom, and non-persistence.
- Manual evidence: inspect migration output and database constraints using synthetic identifiers only.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

- `userId` is a stable logical Identity identifier and is not a cross-schema foreign key.
- Portfolio v1 is INR-only, with the currency injected from Portfolio configuration and never
  accepted from the request.
- The account and wallet are created/retrieved as one business operation.
- Existing scaffold code is not evidence that PF-US-001 behavior is implemented.

### Dependencies

- `ID-US-001` registration contract and Identity-owned account state.
- `PF-SPEC-001` for Portfolio domain decisions and approved boundary.
- `PLAT-005` common REST/error/correlation conventions.
- `PLAT-006` Portfolio API conventions and ownership contract.
- Portfolio-owned PostgreSQL schema and Flyway migration conventions.
- `PLAT-011` and the `audit-event-v1`/redaction contract alignment recorded in the approved feature
  contract profile.

### Environment configuration

- `OWNED_SCHEMA=portfolio` must remain fixed for the service.
- Database URL, username, and password are environment/secret-store inputs; no credentials are
  committed or placed in fixtures.
- `FLYWAY_ENABLED=true` and the database profile are required for migration verification.
- Gateway-only, JWT, internal-auth, issuer, audience, and allowed-caller settings follow the service
  configuration and approved deployment environment.
- Currency configuration is the approved INR-only v1 service currency. It must be injected from
  configuration, not from a client request.
- Local development may use the repository's local Portfolio profile and synthetic data; it must not
  use real credentials or personal data.

## Risks, Decisions, and Clarifications

| Item | Status / owner | Impact and required decision |
| --- | --- | --- |
| Identity-triggered account-wallet boundary | Resolved in the feature contract profile | `POST /internal/v1/portfolio/account-wallet`, Identity-only caller, UUID idempotency, and safe replay semantics. |
| Portfolio account/wallet table and field names | Resolved in the feature contract profile | `portfolio_account` and `wallet`, with approved constraints and indexes. |
| v1 currency model and configured currency value | Resolved in the feature contract profile | INR-only v1, injected by Portfolio configuration. |
| Existing account without wallet repair | Resolved in the feature contract profile | Integrity conflict plus reconciliation evidence; no automatic repair. |
| Audit action naming for initial account/wallet creation | Resolved in the feature contract profile | `account-wallet.created`, `account-wallet.retrieved`, and `account-wallet.reconciliation-required`. |
| Current implementation gap | Accepted baseline | Service is a scaffold with schema/audit foundation only; PF-US-001 implementation must not be represented as complete before specification, plan, tasks, and tests. |

## Readiness and Completion

### Definition of Ready

- The PF-US-001 feature contract profile is approved and linked.
- The Identity dependency contract is confirmed, including the authoritative `userId` and account
  eligibility behavior.
- The create/retrieve boundary, request/response shape, duplicate semantics, idempotency, currency
  model, audit action, and repair behavior are resolved in the feature contract profile.
- Portfolio schema ownership, migration constraints, precision, indexes, rollback approach, and test
  evidence are agreed.
- Security, correlation, error, observability, and ownership rules are traceable to approved contracts.

### Definition of Done

- Approved specification, clarification, plan, checklist, tasks, implementation, and verification
  artifacts are linked to PF-US-001 before release.
- Portfolio account and wallet behavior satisfies AC-001 through AC-005 with passing mapped evidence.
- Only the `portfolio` schema is changed; no cross-schema foreign keys or writes are introduced.
- Clean-install and upgrade migration checks pass, with rollback/backout evidence recorded.
- Gateway/internal contract, authorization, correlation, audit, redaction, concurrency, and failure
  tests pass.
- No secrets, credentials, personal data, or unsafe payloads appear in source, fixtures, logs, or
  evidence.
- The shared tracker records status, owners, commit IDs, review, and verification evidence.

## Implementation Notes

- This document is the requirements baseline; implementation follows the approved feature contract
  profile and repository tasks.
- Follow the repository workflow `specify -> clarify -> plan -> checklist -> tasks -> analyze ->
  implement -> converge`.
- Use this completed story document and the linked feature contract as the requirements source for
  implementation and verification.
- Treat the frontend section as a downstream integration contract only; do not add frontend code or
  a browser route unless a separate approved story authorizes it.
