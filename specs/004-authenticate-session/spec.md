# Feature Specification: Authenticate and Create a Session

**Feature Branch**: `feature/ID-US-002-authenticate-and-create-session`
**Created**: 2026-09-23
**Status**: Draft
**Input**: User story ID-US-002 — Authenticate and create a session.

## Feature Overview and Business Objective

Enable a registered, active Stockastic user to sign in securely and begin an authenticated session. The feature must provide a consistent public login experience, create the approved protected refresh session, return the approved short-lived access context, route the user safely after authentication, and avoid revealing whether an identifier or account state exists.

ID-US-002 is the primary behavioral source of truth. The backend and frontend guidance documents supply mandatory delivery constraints. No direct conflict was found: the user story defines the approved login response and protected refresh-session outcome, while the guidance requires Gateway-only access, service ownership, safe browser-session boundaries, and accessible UI. If a later conflict occurs, the constitution takes precedence, followed by the approved user story, with guidance applied as an implementation constraint.

## Clarifications

### Session 2026-09-23

- Q: Which protected refresh-cookie policy must the initial session use? → A: A host-only `HttpOnly`, `Secure`, `SameSite=Lax` cookie scoped to Identity auth paths; `Secure=false` is permitted only for documented local development.
- Q: What concurrent-session policy applies to successful sign-in? → A: Allow multiple active sessions per user, with each refresh session independently revocable.
- Q: What public login throttle policy applies? → A: Allow five failed attempts per normalized identifier and client source in 15 minutes, then require a 15-minute retry window.
- Q: Which default route applies when sign-in has no safe authorized return destination? → A: Investors go to `/market/discovery`, administrators go to `/admin/kyc`, and unsupported roles fall back to `/market/discovery`.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Sign in as an active registered user (Priority: P1)

A registered user with an active account enters the approved identifier and password, receives an authenticated session, and continues to a safe destination appropriate to the server-issued role.

**Why this priority**: Authentication is the entry point to every protected Identity, Portfolio, and Trading workflow.

**Independent Test**: With a known active registered account, submit valid credentials and verify the approved access context, protected refresh-session behavior, and safe post-sign-in navigation.

**Acceptance Scenarios**:

1. **Given** an active registered user and valid credentials, **When** the user submits the sign-in form, **Then** the platform returns the approved short-lived access context, establishes the protected refresh session, and navigates to a safe authorized destination: `/market/discovery` for an investor and `/admin/kyc` for an administrator when no safe authorized return destination was requested.
2. **Given** an active registered user, **When** a sign-in request succeeds, **Then** the returned user context contains the server-issued user identity, role, and active status and does not include a refresh-token value.
3. **Given** an already authenticated user opens the public sign-in route, **When** the existing session is valid, **Then** the user is redirected to a safe authorized destination instead of seeing a second sign-in form.

---

### User Story 2 - Receive a safe failed sign-in outcome (Priority: P1)

A visitor who enters an unknown identifier, incorrect password, or credentials for a blocked, deleted, or inactive account receives one safe, non-disclosing response and can correct the form without exposing account information.

**Why this priority**: Non-disclosure prevents account enumeration and protects lifecycle-status information.

**Independent Test**: Submit each rejected credential and account-state condition and verify that the external status, stable error code, message, and visible user guidance are indistinguishable and that no session is created.

**Acceptance Scenarios**:

1. **Given** an unknown identifier, **When** sign-in is submitted, **Then** the user receives the generic unauthorized outcome and no account-existence information.
2. **Given** a known identifier with an incorrect password, or a blocked, deleted, or inactive account, **When** sign-in is submitted, **Then** the externally observable outcome matches the unknown-identifier outcome and no usable session is created.
3. **Given** a rejected sign-in outcome, **When** the user returns to the form, **Then** the password has been cleared and only the non-sensitive identifier may remain for correction.

---

### User Story 3 - Navigate between registration and sign-in safely (Priority: P2)

A visitor without an account can reach registration from sign-in, and a newly registered user can return to sign-in without credentials or session data being transferred through navigation.

**Why this priority**: Registration and authentication are a single onboarding journey, but they must remain separate, safe capabilities.

**Independent Test**: Start at sign-in, choose account creation, complete the existing registration success journey, and verify the return to sign-in with no credential, token, or unsafe URL state.

**Acceptance Scenarios**:

1. **Given** an anonymous visitor on the sign-in route, **When** the visitor chooses account creation, **Then** the visitor is taken to the canonical registration route.
2. **Given** a registration has succeeded, **When** the user chooses to continue, **Then** the existing registration journey returns the user to the canonical sign-in route without automatic authentication.
3. **Given** a sign-in route contains a requested return destination, **When** it is invalid or unauthorized for the authenticated role, **Then** the platform uses the defined safe fallback instead of navigating to the requested destination.

### Edge Cases

- Missing, blank, malformed, or unsupported request fields are rejected with safe validation guidance and no sign-in attempt is treated as successful.
- Repeated clicks, Enter-key submission, or concurrent attempts from the same form do not create duplicate session effects for one submission. Separate successful logins may create multiple active sessions for the same user; each is independently revocable.
- Five failed attempts per normalized identifier and client source within 15 minutes trigger a 15-minute retry window. The rate-limited response remains generic and does not disclose account existence or lifecycle state.
- An unavailable persistence, signing, or protected-session dependency produces a retryable availability outcome, never a partial successful session.
- A stale, expired, revoked, or invalid existing session is not accepted as a reason to render protected content; it follows the existing session-recovery path.
- The protected refresh credential is unavailable to client-side scripts where browser protections support that boundary and is never included in a JSON response, URL, log, diagnostic, or UI receipt.

## Scope

### In Scope

- Public, rate-limited authentication of registered active users through the approved Identity login boundary.
- Credential verification, account-lifecycle eligibility checks, creation of the initial protected refresh session, and issuance of the approved short-lived access context.
- Identity-owned session persistence needed for expiry and later revocation/refresh workflows.
- A public sign-in experience with form validation, safe status feedback, Gateway integration, role-aware navigation, protected session handling, and a bidirectional registration link.
- Required audit, correlation, redaction, error, security, accessibility, responsive, and acceptance evidence for this feature.

### Out of Scope

- Account registration, consent policy retrieval, and registration-status recovery (ID-US-001).
- Refresh-session rotation, renewal, replay handling, and refresh-interceptor behavior (ID-US-003).
- Logout and session revocation user experience (ID-US-004).
- Password reset or change, profile management, KYC, portfolio, wallet, trading, notifications, external single sign-on, social sign-in, and remembered-device functionality.
- Browser-persistent passwords, access tokens, refresh credentials, or arbitrary authorization data.

## Requirements *(mandatory)*

### Functional Requirements

#### Backend and API Requirements

- **FR-001**: The platform MUST expose `POST /api/v1/identity/auth/login` as the single approved public login operation through the API Gateway. Direct browser access to Identity or any database is not permitted.
- **FR-002**: The login request MUST accept only the required `identifier` and `password` fields. Missing, blank, malformed, or unsupported fields MUST receive safe request-validation behavior before authentication is considered.
- **FR-003**: A successful login for an active user MUST return `200 OK` with `accessToken`, `tokenType`, `expiresIn`, and a `user` object containing `userId`, `role`, and `status`. The current approved access lifetime representation is `expiresIn: 900` seconds.
- **FR-004**: A successful login MUST establish a protected, revocable refresh session using a host-only `HttpOnly`, `Secure`, `SameSite=Lax` cookie scoped to Identity authentication paths. The refresh-token value MUST NOT be returned in the login response body. `Secure=false` is permitted only for documented local development.
- **FR-005**: The platform MUST authenticate by validating the submitted credential against the Identity-owned credential record and by evaluating the Identity-owned account lifecycle state. Client-supplied user IDs, roles, account status, or ownership claims MUST NOT influence this decision.
- **FR-006**: Only an `ACTIVE` account with valid credentials MUST receive an access context and protected refresh session.
- **FR-007**: Unknown identifiers, invalid passwords, blocked accounts, deleted accounts, and inactive accounts MUST receive the same externally observable `401 Unauthorized` response: code `INVALID_CREDENTIALS`, message `The credentials are invalid or this account cannot sign in.`, no account-specific details, and `retryable: false`.
- **FR-008**: Request-shape validation MUST return `400 Bad Request` with stable code `VALIDATION_ERROR` and actionable non-sensitive field guidance. Validation feedback MUST NOT indicate whether an identifier exists.
- **FR-009**: Public login throttling MUST permit no more than five failed attempts per normalized identifier and client source in a rolling 15-minute period. A further attempt during the resulting 15-minute retry window MUST return `429 Too Many Requests` with stable code `RATE_LIMITED` and safe retry guidance, without disclosing whether the identifier exists.
- **FR-010**: Persistence, signing, or protected-session unavailability MUST return `503 Service Unavailable` with stable code `AUTHENTICATION_UNAVAILABLE` and `retryable: true`; it MUST NOT return an access context or claim that a session exists.
- **FR-011**: All login errors MUST use the established safe error envelope with timestamp, HTTP status, stable code, safe message, optional field errors, correlation ID, retryability, and approved non-sensitive details. Stack traces, database details, internal class names, credentials, and token values MUST NOT be exposed.
- **FR-012**: The complete successful authentication operation—validating eligibility, creating the protected refresh session, and issuing the access context—MUST be atomic from the caller's perspective. A failure at any point MUST leave no newly usable partial session or successful access response.
- **FR-013**: Identity MUST own all credential reads, account-status evaluation, access-context issuance, refresh-session records, expiry, and later revocation capability. No other service schema may be read or written for this feature.
- **FR-014**: The refresh-session record MUST support the approved protected credential representation, user association, independent session identity, expiry, per-session revocation status, and safe lookup needed by ID-US-003 and ID-US-004. Multiple active sessions for one user are permitted, and one session's logout or revocation MUST NOT revoke another active session unless a later approved capability explicitly requires it. Refresh-token values MUST be stored only in the approved protected form and never as client-visible raw values.
- **FR-015**: The platform MUST create a new Identity-owned schema migration only if the existing schema cannot safely support the required refresh-session behavior. Any migration must contain only Identity-owned records, appropriate constraints/indexes, and documented forward/backout considerations.
- **FR-016**: The public login operation MUST propagate or create the approved correlation ID, record safe structured authentication outcome evidence, and create required redacted audit evidence without credential or token payloads.
- **FR-017**: No cross-service write, outbox event, external identity-provider call, or domain-specific business operation is required for successful login.

#### Frontend Requirements

- **FR-018**: The platform MUST provide the public canonical sign-in route `/sign-in` and use the existing Gateway client and Identity-domain API boundary for the login request.
- **FR-019**: The sign-in screen MUST provide labelled identifier and password inputs, an explicit submit action, keyboard submission, and local required-field guidance. The identifier uses the approved username autocomplete intent and the password uses the approved current-password autocomplete intent.
- **FR-020**: The sign-in screen MUST provide an accessible password-visibility control that is hidden by default, has an explicit accessible name and state, and only changes visual disclosure of the in-memory password value.
- **FR-021**: The sign-in screen MUST prevent duplicate submissions while a request is in progress, announce progress, and clear the password after every completed request. It MUST NOT prefill or persist a password after navigation or refresh.
- **FR-022**: The sign-in screen MUST show the same generic unauthorized message for every `INVALID_CREDENTIALS` condition and MUST NOT create account-state-specific messages, recovery actions, or client-side authorization decisions.
- **FR-023**: The sign-in screen MUST present distinct, safe local-validation, loading, anonymous/empty, unauthorized, rate-limited, unavailable/retryable, unexpected-failure, and successful-navigation states. A retryable failure may be retried only after explicit user action; credential submission must not be retried automatically.
- **FR-024**: The sign-in screen MUST link to `/identity/register` using the application's canonical navigation. The existing registration success journey MUST continue to return to `/sign-in` without transferring credentials, token values, account state, or error details.
- **FR-025**: A requested post-sign-in return destination MUST be limited to a safe internal route and re-evaluated against the server-issued role. When there is no safe authorized return destination, an investor MUST go to `/market/discovery`, an administrator MUST go to `/admin/kyc`, and an unsupported role MUST fall back to `/market/discovery`. Protected-route authorization remains authoritative after navigation.
- **FR-026**: When a valid session already exists, the public sign-in route MUST redirect to a safe authorized destination instead of rendering another login form.
- **FR-027**: The frontend MUST retain only approved non-sensitive session identity/claim state needed across routes. Passwords, raw access tokens, refresh credentials, authorization headers, and private error payloads MUST NOT be persisted in browser storage, route state, logs, analytics, screenshots, or telemetry.
- **FR-028**: The sign-in experience MUST use the project-standard controls and feedback treatment, remain keyboard operable, associate errors to inputs, move focus to an error summary on failure, provide live announcements and non-color cues, support 320 CSS pixel layouts and 200% zoom, and expose visible focus.
- **FR-029**: The frontend MUST not introduce a remembered-device control, persistent client token storage, social sign-in, or password-recovery link until an approved contract and separate story exist.

#### Backend-to-Frontend Integration Requirements

- **FR-030**: The browser MUST send only the approved login request fields through the Gateway boundary and consume only the approved success response and shared error envelope.
- **FR-031**: The server-issued `userId`, role, and status in a successful response MUST be the only source for updating approved authenticated session state and choosing an authorized destination.
- **FR-032**: The browser MUST treat the protected refresh session as browser-managed and inaccessible to client-side scripts where supported; it must neither display, copy, attach, nor inspect the refresh credential.
- **FR-033**: A correlation ID supplied in a safe error response MAY be displayed or preserved for support only when approved; it MUST not be combined with credentials, token values, or internal diagnostics.

### API Contract

| Operation | Method and path | Access | Request | Successful result |
| --- | --- | --- | --- | --- |
| Authenticate and create session | `POST /api/v1/identity/auth/login` | Public, rate limited, Gateway only | Required `identifier`, `password` | `200 OK`, short-lived access context, protected refresh session |

**Request contract**

| Field | Required | Meaning | Restrictions |
| --- | --- | --- | --- |
| `identifier` | Yes | Registered email or approved login identifier | Never used to disclose account existence |
| `password` | Yes | Current account credential | Accepted for the active request only; never returned, logged, or persisted by the browser |

**Success contract**

| Field | Meaning | Restriction |
| --- | --- | --- |
| `accessToken` | Short-lived server-issued access context | May be used only through the approved session boundary; not persistently stored or displayed |
| `tokenType` | Access-context type | Approved value is `Bearer` |
| `expiresIn` | Access-context lifetime in seconds | Approved current value is `900` |
| `user.userId` | Authenticated Identity subject | Server-issued |
| `user.role` | Authenticated role context | Controls authorized routing; not user supplied |
| `user.status` | Current account status | Successful result is `ACTIVE` |
| Protected refresh session | Browser-managed continuation credential | Established outside JSON; refresh value never appears in the response body |

**Error contract**

| Condition | Status and code | User-visible behavior | Retryability |
| --- | --- | --- | --- |
| Malformed or incomplete request | `400 VALIDATION_ERROR` | Correct required fields without implying account existence | No |
| Unknown identifier, wrong password, blocked, deleted, or inactive account | `401 INVALID_CREDENTIALS` | One generic sign-in failure message | No |
| Rate limited after five failed attempts per normalized identifier and client source in 15 minutes | `429 RATE_LIMITED` | Generic safe guidance with a 15-minute retry window | Only after the indicated retry window |
| Identity, signing, or session dependency unavailable | `503 AUTHENTICATION_UNAVAILABLE` | Safe availability message and explicit retry action | Yes |
| Unexpected safe-mapped failure | Approved internal-error outcome | Generic failure message without internals | As classified by the shared error policy |

### Service, Persistence, Security, and Dependency Constraints

- Business authentication rules, lifecycle checks, authorization decisions based on loaded account data, orchestration, and transaction boundaries belong to the Identity service; request handling remains a thin boundary and persistence access remains persistence-focused.
- Incoming and outgoing API data are explicit contracts. Internal persistence records and sensitive credential/session fields are never exposed as API representations.
- Login validation is enforced server-side even when the sign-in form performs local required-field validation.
- Login is public before authentication and rate limited. Downstream authorization is based on the server-issued context; public sign-in does not grant a client-selected role.
- The protected refresh session must be revocable, expire according to approved policy, and be usable by the future refresh and logout stories without a parallel session model.
- Passwords, access-token values, refresh-token values, cookies, raw authorization headers, and secret configuration remain private in transport, storage, logs, diagnostics, audit metadata, browser state, and test artifacts.
- Gateway routing, CORS, correlation, and rate limiting remain edge concerns; Identity remains responsible for credential validation, lifecycle eligibility, session creation, token issuance, and safe domain errors.

### Key Entities *(include if feature involves data)*

- **Registered Identity Account**: The Identity-owned account that supplies the account lifecycle status and server-issued user/role context needed for sign-in eligibility.
- **Credential Record**: The Identity-owned protected credential representation used to verify a sign-in request; it is never returned to the browser or another service.
- **Protected Refresh Session**: The Identity-owned, revocable, expiring session record created after successful authentication and used by later refresh and logout capabilities.
- **Access Context**: The short-lived server-issued authentication result containing token type, expiry, and safe user identity/role/status context.
- **Safe Authentication Outcome**: The externally observable success, validation, generic unauthorized, rate-limited, unavailable, or safe failure result with correlation and retryability data where approved.

## Business Rules and Edge Conditions

- Valid credentials alone are insufficient: the account must also be active.
- Non-disclosure applies equally to response status, error code, message, field errors, UI treatment, and any other browser-observable outcome for rejected credential and lifecycle conditions.
- A session does not exist until all required session-creation steps succeed. A partial failure cannot be presented as authenticated.
- Login is not a financial mutation; it does not create orders, wallets, portfolio records, notifications, or cross-service events. It still requires duplicate-attempt and safe-retry handling because it creates security-sensitive session state.
- Rate limiting protects the public operation: five failed attempts per normalized identifier and client source in 15 minutes result in a 15-minute retry window. Multiple active sessions are permitted for a user and are independently revocable. The refresh cookie is host-only, `HttpOnly`, `Secure`, and `SameSite=Lax`, scoped to Identity authentication paths; documented local development may use `Secure=false`.
- The role-to-landing-page map must be centralized and use server-issued role context: investor to `/market/discovery`, administrator to `/admin/kyc`, and unsupported roles to `/market/discovery`. Protected-route authorization remains authoritative after navigation.

## Dependencies and Existing Boundaries

- **ID-US-001**: Provides the registered account, credential, and lifecycle data required to authenticate a user.
- **PLAT-007**: Provides authentication/security infrastructure, including the approved token and protected-session configuration.
- **PLAT-008**: Provides the frontend/Gateway session integration boundary and route/session infrastructure.
- **Identity contract**: Defines the public login, refresh, logout, and current-user boundaries and Identity ownership of credentials and refresh sessions.
- **Gateway contract**: Provides the sole public route, rate limit, correlation, CORS, and safe error boundary.
- **Existing registration journey**: Owns `/identity/register` and its success return to `/sign-in`; this feature connects to it but does not change registration behavior.
- **ID-US-003 and ID-US-004**: Depend on the initial protected refresh-session model created by this feature; they own refresh rotation and logout/revocation behavior respectively.

## Traceability

| Specification area | Primary source in ID-US-002.md |
| --- | --- |
| Objective, actor, and scope | User Story; Scope |
| Login journey and non-disclosure | Functional Flow; Business Rules and Invariants |
| Endpoint and payloads | API Contract |
| Session, error, transaction, and observability constraints | Backend Behavior; Integrations and Dependency Behavior; Observability and Operations; Security |
| Login screen, routing, registration link, session safety, accessibility | Frontend and Experience |
| Testable outcomes | Acceptance Criteria; Tests; Definition of Done |
| Story boundaries and dependencies | Out of Scope; Assumptions, Dependencies, and Environment Configuration; Risks, Decisions, and Clarifications |

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In acceptance testing, 100% of valid active-account sign-in attempts result in exactly one newly created approved authenticated session outcome with the documented access context and no refresh-token value in the response body; an existing active session remains independently usable.
- **SC-002**: In acceptance testing, 100% of unknown-identifier, incorrect-password, blocked, deleted, and inactive-account attempts produce the same externally observable generic unauthorized outcome and no usable session.
- **SC-003**: In acceptance testing, 100% of sign-in request, success, and failure flows keep passwords, refresh credentials, raw access tokens, and authorization headers out of persistent browser state, URLs, receipts, logs, and diagnostics.
- **SC-004**: A visitor can move from sign-in to registration and a newly registered user can return to sign-in using only canonical routes, with no credentials or session values transferred through navigation; a successful sign-in reaches the approved role default or a safe authorized return destination.
- **SC-005**: All sign-in acceptance scenarios are operable by keyboard, expose associated errors and visible focus, announce status changes without color-only meaning, and remain usable at 320 CSS pixels and 200% zoom.
- **SC-006**: Every defined validation, unauthorized, rate-limited, unavailable, unexpected-failure, and authenticated-navigation scenario has a documented, safe, user-actionable outcome.

## Assumptions

- ID-US-001 supplies a registered Identity account with a verifiable credential and an account lifecycle state.
- `ACTIVE` is the only lifecycle state eligible for the initial sign-in flow; other lifecycle states remain non-disclosing rejections.
- The approved login contract continues to use an identifier and password and the documented successful access-context fields.
- The protected refresh-session boundary uses a host-only `HttpOnly`, `Secure`, `SameSite=Lax` cookie scoped to Identity authentication paths and is never represented as a JSON field. Documented local development may use `Secure=false`.
- The existing route registry and safe return-destination policy remain the source for route validation and safe fallback behavior.
- When no safe authorized return destination exists, the approved default route is `/market/discovery` for an investor, `/admin/kyc` for an administrator, and `/market/discovery` for an unsupported role.
- Multiple concurrent active sessions are permitted for one user, and each session is independently revocable. The public login threshold is five failed attempts per normalized identifier and client source in 15 minutes, followed by a 15-minute retry window.
- No password-recovery, remembered-device, social sign-in, or external identity-provider capability is approved for this story.
