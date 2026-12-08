# Feature Specification: Shared Frontend Integration and UX Normalization Contract

**Feature Branch**: `001-frontend-integration-contract`

**Created**: 2026-08-24

**Status**: Approved

**Input**: User description: "FE-SPEC-001: Define the shared frontend integration and UX-normalization contract for Stockastic. Specify the handoff requirements for the Identity, Market Data, Trading, and Portfolio demos; Gateway API and version mapping; route ownership; Redux slice versus local-state boundaries; authentication/session behavior; loading, success, empty, validation, denied, unavailable, and failure states; shared design tokens; responsive behavior; WCAG 2.1 AA accessibility requirements; testing evidence; and explicit exclusions from implementation."

## Clarifications

### Session 2026-08-24

- Q: Which browser session credential boundary should the shared frontend contract require? → A: Use an HttpOnly, Secure, SameSite cookie-based session and refresh model; the frontend stores only non-sensitive session status.
- Q: Which canonical Gateway path structure should the shared frontend contract require? → A: Use domain-prefixed paths under `/api/v1`, with `/identity/...`, `/market/...`, `/trading/...`, and `/portfolio/...` route groups.
- Q: Which Redux persistence boundary should the shared frontend contract require? → A: Persist only non-sensitive preferences and session status; keep domain data, request metadata, form drafts, and caches in memory.
- Q: Which responsive breakpoint convention should the shared frontend contract use? → A: Use desktop at ≥1024 CSS pixels, tablet at 768–1023 CSS pixels, and mobile at 320–767 CSS pixels; only intentionally scrollable data widgets may scroll horizontally.
- Q: Which timestamp and timezone convention should the shared frontend contract use? → A: Services provide UTC timestamps; the frontend displays them in the user’s configured or browser timezone and labels the timezone wherever freshness or transaction timing matters.
- Q: Who approves final Gateway resource details and compatibility changes? → A: The owning service approves resource schemas and details; the Frontend/Platform Architecture Review approves Gateway compatibility and migration changes.
- Q: Which upstream dependencies and baselines must be named explicitly? → A: Identity/Gateway Security owns cookie and session security; support current major Chrome, Edge, Firefox, and Safari versions; use the UTC-to-user-timezone convention; and use English as the baseline content language.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Accept service-demo handoffs (Priority: P1)

As a shared frontend team member, I need each Identity, Market Data, Trading, and Portfolio demo to arrive with a consistent handoff package so that I can integrate the demos without reverse-engineering service behavior or inventing UI conventions.

**Why this priority**: The main frontend consolidation is gated on all four demos being demonstrable, contract-based, and reviewable.

**Independent Test**: Review four submitted handoff packages against the required checklist and run each demo through its documented Gateway route using its documented test data and account.

**Acceptance Scenarios**:

1. **Given** a demo handoff is submitted, **When** a reviewer opens its handoff note, **Then** the note identifies the owning service, user journeys, Gateway routes and versions, request/response examples, auth requirements, states, test account or fixtures, local run command, screenshots, test evidence, and known limitations.
2. **Given** one demo is unavailable, **When** the remaining handoffs are reviewed, **Then** the missing demo is explicitly marked as a gate blocker and no unapproved substitute route or database access is accepted.
3. **Given** a demo uses sample data, **When** a reviewer exercises it, **Then** sample data is visibly identified and cannot be mistaken for a production financial outcome.

### User Story 2 - Navigate a unified application (Priority: P1)

As a visitor or authenticated investor, I want predictable routes and ownership across identity, market, trading, and portfolio journeys so that navigation, browser refresh, deep links, and authorization behave consistently.

**Why this priority**: Route ambiguity and service-specific navigation are the highest-risk integration failures during consolidation.

**Independent Test**: Start from a clean browser session, visit each public and protected canonical route directly, refresh it, use keyboard navigation, and verify the expected redirect or page state.

**Acceptance Scenarios**:

1. **Given** a visitor opens a public route, **When** the page loads, **Then** the visitor sees the permitted public content and no private account data is requested.
2. **Given** an unauthenticated user opens a protected route, **When** route access is evaluated, **Then** the user is sent to sign-in with a return destination that is safe and preserves no sensitive query data.
3. **Given** an authenticated user opens a route owned by a different domain, **When** the page requests data, **Then** it uses the shared Gateway mapping and the route remains owned by the declared domain rather than by a generic catch-all page.
4. **Given** a user refreshes a deep link, **When** the application restarts the page state, **Then** the same authorized route is restored or the user receives the applicable sign-in, denied, unavailable, or not-found outcome.

### User Story 3 - Complete a normalized domain flow (Priority: P1)

As an investor, I want the Identity, Market Data, Trading, and Portfolio screens to use the same interaction language so that I can understand what is loading, what succeeded, what is empty, what I can fix, and what is temporarily unavailable.

**Why this priority**: Consistent state communication reduces incorrect financial actions and makes the four demos usable as one product.

**Independent Test**: Exercise one read flow and one mutation or form flow in each domain with success, empty, validation, denied, unavailable, and failure fixtures; verify text, focus, recovery, and data masking.

**Acceptance Scenarios**:

1. **Given** a domain request is pending, **When** the user views the owning screen, **Then** a non-blocking progress indicator or skeleton identifies the region in progress and does not announce misleading values.
2. **Given** a request succeeds with records, **When** the response is rendered, **Then** the page shows the data, freshness or timestamp where relevant, and a clear next action.
3. **Given** a request succeeds with no records, **When** the response is rendered, **Then** the page shows an informative empty state with an appropriate next action and does not show an error treatment.
4. **Given** submitted input is invalid, **When** validation runs, **Then** the invalid fields have associated, specific messages, focus can reach the first invalid field, and no mutation is sent until required corrections are made.
5. **Given** the user is authenticated but lacks permission or KYC eligibility, **When** a protected action is attempted, **Then** the interface explains the restriction, does not expose protected data, and provides the permitted next step.
6. **Given** a service or market provider is unavailable, **When** the response indicates temporary unavailability or stale data, **Then** the screen labels the limitation, preserves safe already-known content where applicable, and offers retry without presenting stale or unavailable values as current.
7. **Given** an unexpected request failure occurs, **When** the screen handles it, **Then** the user sees a safe human-readable message, a retry or support path, and no credentials, tokens, internal URLs, stack traces, or sensitive payloads.

### User Story 4 - Verify the shared contract (Priority: P2)

As a reviewer, I need repeatable evidence for integration, state handling, responsive behavior, and accessibility so that acceptance is based on observable outcomes rather than screenshots alone.

**Why this priority**: The contract governs several independently developed demos and must remain enforceable as the application grows.

**Independent Test**: Inspect the evidence bundle and rerun the documented checks against a clean environment with deterministic fixtures.

**Acceptance Scenarios**:

1. **Given** a feature is marked ready for handoff, **When** its evidence is reviewed, **Then** the bundle includes automated tests for route/auth/state behavior and a recorded manual or automated keyboard and responsive check.
2. **Given** a contract version changes compatibly, **When** a previous supported fixture is used, **Then** the frontend continues to render or provides a documented migration result before the old version is retired.

### Edge Cases

- The session expires while a user is viewing data, submitting a form, or waiting for an order result; the application must preserve no secret and must not silently repeat a financial mutation.
- A refresh token is rejected, revoked, malformed, or absent; the user must be signed out safely and redirected without a redirect loop.
- A response is delayed, duplicated, out of order, partially populated, stale, or missing optional fields; the UI must distinguish unavailable data from a legitimate zero value.
- A double click, browser retry, back navigation, or network retry occurs during an order, wallet, KYC, or other mutation; the UI must prevent accidental duplicate submission and surface the authoritative result.
- A user opens two tabs and signs out or changes account state in one tab; the other tab must not continue presenting private data after the session is invalidated.
- A viewport is between supported breakpoints, text is zoomed to 200%, or a long localized-looking label wraps; content must remain usable without horizontal scrolling in normal page regions.
- A chart, table, or live-price channel has no data, delayed data, or an unavailable visual; the same meaning must be available in text.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The project MUST provide one handoff note per Identity, Market Data, Trading, and Portfolio demo before main-frontend consolidation begins.
- **FR-002**: Each handoff note MUST include owner and scope, primary journeys, local run command, prerequisites, test account or deterministic fixtures, Gateway route map, contract/version references, auth and authorization behavior, request/response examples, all applicable UX states, screenshots, automated test results, accessibility and responsive evidence, known limitations, and a named contact for contract questions.
- **FR-003**: Each demo MUST call only the API Gateway as its public HTTP or display WebSocket entry point; it MUST NOT call a domain service directly, access a database, or introduce a monolith fallback.
- **FR-004**: The frontend MUST maintain a version mapping for every consumed capability containing domain owner, canonical frontend route, Gateway path, contract version, supported compatibility window, deprecation or replacement path, and correlation/error behavior. The owning service approves resource schemas and details; the Frontend/Platform Architecture Review approves Gateway compatibility and migration changes.
- **FR-005**: The initial public Gateway mapping MUST use `/api/v1` with domain-prefixed route groups and the approved service contracts: Identity owns `/identity/auth`, `/identity/me`, `/identity/profile`, `/identity/kyc`, and `/admin/kyc`; Market Data owns `/market/indices`, `/market/overview`, `/market/stocks`, `/market/quotes`, `/market/history`, `/market/indicators`, and `/market/stream`; Trading owns `/trading/orders`, `/trading/watchlists`, `/trading/alerts`, and `/trading/automations`; Portfolio owns `/portfolio`, `/portfolio/allocation`, `/portfolio/performance`, `/portfolio/holdings`, `/portfolio/wallet`, `/portfolio/bank-accounts`, and `/portfolio/wallet/ledger`. Final resource details MUST follow the approved service contract artifacts.
- **FR-006**: The route registry MUST assign one owner to every canonical route, distinguish public, authenticated, KYC-gated, and admin-only access, and define behavior for unauthorized, forbidden, unavailable, and not-found routes.
- **FR-007**: Canonical user-facing routes MUST be domain-oriented and stable across demo consolidation, including identity/sign-in and profile/KYC, market discovery and stock detail, trading/order activity, and portfolio/holdings/wallet views. Service-demo routes MAY remain temporary aliases only during the documented migration window.
- **FR-008**: Shared Redux state MUST be limited to session/authentication status, current user and authorization claims, normalized cross-route entities that are reused by multiple screens, request metadata needed across routes, user preferences, and explicitly approved cross-domain caches. Only non-sensitive session status and user preferences MAY be persisted; domain data, request metadata, form drafts, and caches MUST remain in memory. Domain mutation results MUST be reconciled with the authoritative service response.
- **FR-009**: Local component or route state MUST own transient form drafts, field validation, disclosure/accordion state, modal and dialog visibility, tabs, hover/focus presentation, pagination or sorting used by one screen, temporary chart controls, and one-off request state that has no cross-route consumer.
- **FR-010**: Sensitive credentials, access tokens, refresh tokens, KYC documents, bank details, and unapproved personal or financial payloads MUST NOT be persisted in client state, browser storage, URLs, analytics, screenshots, or diagnostic output. Session and refresh credentials MUST use HttpOnly, Secure, SameSite cookies; the frontend MUST store only non-sensitive session status and support revocation.
- **FR-011**: The application MUST establish session state before protected content is rendered, show a non-confusing session bootstrap state, send requests through the shared Gateway boundary with the approved cookie session, and handle sign-in, sign-out, expiry, revocation, and refresh consistently.
- **FR-012**: A successful sign-in MUST restore only a safe, previously requested destination or the default authenticated landing page; sign-out or session invalidation MUST clear private cached data and protected route access.
- **FR-013**: A retry after a session-expiry response MUST require a safe session recovery path and MUST NOT automatically replay a non-idempotent financial or identity mutation.
- **FR-014**: Every applicable screen MUST define and test loading, success, empty, validation, denied, unavailable, and failure states. State treatments MUST use plain-language messages, a clear recovery or next action where one exists, and non-color cues.
- **FR-015**: The UI MUST distinguish zero, unavailable, delayed, stale, and not-yet-loaded values for market, wallet, holdings, and performance data. Services MUST provide UTC timestamps; the frontend MUST display them in the user’s configured or browser timezone and label the timezone wherever freshness or transaction timing matters.
- **FR-016**: Shared design tokens MUST define at least color roles with contrast pairs, typography hierarchy, spacing scale, sizing, border/radius, elevation, focus indicator, motion preference, status semantics, and responsive breakpoints. Domain demos MUST consume the shared roles rather than inventing conflicting values.
- **FR-017**: Responsive layouts MUST support desktop and mobile-width screens, reflow content at the approved breakpoints of desktop ≥1024 CSS pixels, tablet 768–1023 CSS pixels, and mobile 320–767 CSS pixels, keep primary actions reachable, preserve table/chart meaning through an accessible alternative or controlled transformation, and avoid horizontal scrolling for normal page regions at 320 CSS pixels wide. Intentionally scrollable data widgets are the exception.
- **FR-018**: Core flows MUST meet WCAG 2.1 AA expectations: keyboard-complete operation, logical focus order, visible and non-color focus indication, semantic headings and landmarks, accessible names and roles, associated form errors and instructions, sufficient text and non-text contrast, status announcements for meaningful async changes, usable zoom/reflow, reduced-motion respect, and text alternatives for charts and live data.
- **FR-019**: Destructive, financial, or irreversible actions MUST provide an understandable review or confirmation step, identify the target and material effect, expose the authoritative result, and prevent duplicate submission while pending.
- **FR-020**: The contract MUST define test evidence for route ownership and deep links, Gateway-only request routing, contract/version compatibility, authentication and authorization, Redux/local-state boundaries, all seven UX states, session transitions, responsive layouts, keyboard/focus behavior, contrast and screen-reader-relevant semantics, and safe failure/redaction behavior.
- **FR-021**: A handoff MUST be rejected or returned for correction when it lacks a reproducible run path, approved Gateway mapping, contract/version reference, required state coverage, test evidence, or explicit known limitations.

### Key Entities

- **Demo Handoff Package**: The reviewable integration record for one domain demo, including ownership, journeys, run instructions, contracts, routes, state behavior, fixtures, evidence, and limitations.
- **Gateway Capability Mapping**: The versioned mapping between a frontend capability, its canonical route, Gateway path, owning service, contract version, compatibility window, and error behavior.
- **Route Registry Entry**: The declaration of route ownership, visibility, authorization gate, deep-link behavior, and fallback outcome.
- **Session State**: The user’s authenticated, anonymous, bootstrapping, expired, revoked, or signed-out status plus the minimum non-sensitive identity and authorization information required for navigation.
- **Shared Design Token Set**: The named visual and interaction roles used consistently across domains and responsive breakpoints.
- **UX State Contract**: The observable rules for pending, successful, empty, invalid, denied, unavailable, and failed outcomes for a screen or request.
- **Evidence Bundle**: Reproducible test output, accessibility and responsive checks, screenshots or recordings where useful, fixture/account details, and known limitations supporting handoff acceptance.

### Explicit Exclusions from Implementation

- Building or modifying the Identity, Market Data, Trading, Portfolio, Gateway, Eureka, database, event, or external-provider services.
- Defining or changing business rules, financial calculations, order execution, reservations, settlement, KYC review decisions, wallet mutations, or service-owned schemas.
- Implementing production authentication cryptography, token issuance, refresh-token storage, authorization policy, rate limiting, or secret management; this specification only defines frontend consumption and behavior at the approved boundary.
- Adding new product capabilities not present in the four demos, including social/copy trading, advanced charting or screeners, portfolio optimization, multi-currency settlement, or unrestricted Market AI behavior.
- Selecting a new third-party design system, analytics platform, market-data provider, or browser-support matrix.
- Replacing service contracts, adding direct service URLs, adding database fallbacks, or inventing undocumented mock responses for acceptance.
- Requiring native mobile applications, offline-first operation, or pixel-identical parity with temporary service-demo screens.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of the four required demos have accepted handoff packages with reproducible run instructions, Gateway mappings, version references, state coverage, and test evidence before consolidation is declared ready.
- **SC-002**: 100% of public frontend requests observed during the acceptance run use an approved Gateway route, and 0 requests use direct domain-service URLs or database access.
- **SC-003**: At least 95% of sampled canonical routes resolve to the declared owner and produce the expected public, authenticated, KYC-gated, admin-only, denied, not-found, or unavailable outcome after direct navigation and refresh.
- **SC-004**: In acceptance scenarios, 100% of applicable screens visibly distinguish the seven required UX states, including zero versus unavailable or stale data where relevant.
- **SC-005**: At least 95% of representative core-flow tasks are completed by keyboard-only users without a keyboard trap, and all critical form errors are discoverable through programmatic association and focus movement.
- **SC-006**: Representative desktop and 320 CSS pixel mobile-width checks pass without clipped primary actions, unreadable content, or horizontal scrolling in normal page regions; content remains usable at 200% zoom.
- **SC-007**: 100% of protected-data acceptance cases show no private data after sign-out, rejected refresh, revoked session, or cross-user fixture switch, and 0 sensitive values appear in captured diagnostics.
- **SC-008**: A reviewer can identify the owning service, route, contract version, state behavior, and test evidence for any integrated capability within 2 minutes using the route registry and handoff package.
- **SC-009**: All automated checks documented in the evidence bundle pass in a clean environment, with any known limitation linked to an owner and a follow-up decision before release.

## Assumptions

- The four service teams provide approved contracts or contract references, deterministic demo fixtures, test accounts with appropriate roles, and Gateway environments before frontend consolidation.
- `/api/v1` is the initial Gateway namespace and domain-prefixed route groups are the canonical structure; either may be replaced only by an approved version-mapping decision. Version compatibility and deprecation policy remain service-owned contract decisions.
- The API Gateway is the only public HTTP and display WebSocket entry point, and the frontend does not own business data or service schemas.
- The initial web target is a responsive single-page application supporting current major desktop Chrome, Edge, Firefox, and Safari versions; browser support is an explicit project baseline for this feature.
- Responsive acceptance uses desktop ≥1024 CSS pixels, tablet 768–1023 CSS pixels, and mobile 320–767 CSS pixels; normal page regions must reflow, while intentionally scrollable data widgets may retain controlled horizontal scrolling.
- Identity/Gateway Security owns issuance and revocation of HttpOnly, Secure, SameSite session and refresh cookies; this feature does not define their cryptographic contents or server-side session implementation.
- Session status and non-sensitive user preferences may survive a page reload; domain data, request metadata, form drafts, and caches are treated as in-memory state and are discarded on reload or session invalidation.
- Market data may be delayed, stale, simulated, or unavailable, and the frontend must label those conditions rather than infer live trading eligibility.
- Services provide UTC timestamps; the frontend displays them in the user’s configured or browser timezone and labels the timezone wherever freshness or transaction timing matters.
- English is the baseline content language for this contract; copy must still be written to tolerate wrapping and future localization.
- The shared frontend team may temporarily preserve demo aliases while migrating routes, provided ownership, redirect behavior, and removal criteria are recorded.
