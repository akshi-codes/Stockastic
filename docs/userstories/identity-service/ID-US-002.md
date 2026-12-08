# ID-US-002 - Authenticate and create a session

## Story Metadata and Traceability

- Epic/capability: Investor Registration and Authentication
- Sprint/status: Sprint 2 / To Do
- Priority/estimate: Medium / 5 points
- Owner(s): Akshay, Naveen
- Owning service: Identity
- Backlog source: [ID-US-002 in backlog.md](../../planning/backlog.md#id-us-002--authenticate-and-create-a-session)
- Requirements source: [Project requirements](../../../Docs/requirements/PROJECT-REQUIREMENTS.md#61-registration-authentication-and-account-lifecycle)
- Contract source: [Identity Service contract](../../../contracts/services/identity-service.md) and [consolidated API contracts](../../../contracts/consolidated-api-contracts-v1.md)
- Template source: [userstory-template.md](../../templates/userstory-template.md)
- Last reviewed: 2026-09-23
- Additional developer requirements: Follow the Stockastic specification-first workflow; keep Identity data service-owned; expose public authentication only through the approved Gateway boundary; do not start production implementation until the specification, contracts, plan, and tasks are reviewed and approved.

## User Story

As a registered user,
I want the platform to authenticate and create a session,
so that this capability works consistently across its owning service and dependent workflows.

## Scope

Repository: Stockastic
Module: Identity Service
Frontend: Public login form, approved transient session state, role-based routing, and accessible loading, validation, unauthorized, degraded, success, and recoverable-error states through the Gateway.
Backend: Identity login endpoint, generic credential verification, account-lifecycle eligibility checks, short-lived access-token issuance, and protected refresh-session creation.
Database: Identity-owned credential and account-state reads plus a refresh-session migration, constraints, indexes, repository queries, and representative fixtures.
External Services: API Gateway. No Portfolio, Trading, Market Data, Notification, or external identity-provider call is in scope.

## Functional Flow

1. A registered user submits an `identifier` and password to the public Gateway login route.
2. The Gateway applies the approved public route, rate limit, correlation handling, and forwards the versioned request to Identity.
3. Identity validates the request shape, normalizes and resolves the identifier, verifies the stored password credential, and evaluates the account lifecycle state.
4. Missing or incorrect credentials, and blocked, deleted, or inactive accounts, receive the same safe generic failure outcome; no response, log, or UI message reveals whether the identifier exists.
5. For an active eligible user, Identity creates a protected, revocable refresh session and returns a short-lived Bearer access token with the authenticated user's ID, role, and active status context.
6. The refresh credential is delivered only through the protected cookie/session mechanism; it is never returned in JSON or persisted in client-side script-readable storage.
7. The frontend retains only approved transient session state, routes by the returned role, and presents an accessible, recoverable state for validation, authentication, rate-limit, or dependency failures.
8. A user without an account can navigate from `/sign-in` to the canonical registration route, `/identity/register`; a completed registration already returns the user to `/sign-in` without carrying credentials or session data in navigation state.

## Preconditions and Postconditions

### Preconditions

- ID-US-001 has created the registered Identity account and its credential record.
- The user has an active account and a valid password credential.
- The approved Gateway route, public rate-limit policy, token-signing configuration, and protected cookie/session configuration are available.
- Identity persistence is available for credential verification and refresh-session creation.

### Postconditions

- On success, Identity creates one protected refresh session and returns only the approved short-lived access-token response.
- The refresh token value is never included in JSON, logs, browser persistent state, or diagnostics.
- An invalid, blocked, deleted, or inactive login leaves no usable access token or refresh session.
- A transient failure is communicated without claiming a session was created; retry behavior is bounded and does not create duplicate active sessions beyond approved policy.

## Business Rules and Invariants

- Only active users with valid credentials can authenticate.
- Invalid credentials must not reveal whether the submitted email or identifier exists.
- Blocked, deleted, and inactive users cannot log in and receive the same non-disclosing authentication failure behavior as invalid credentials.
- Successful login returns a short-lived access token containing role context and creates a protected refresh session.
- Refresh-token values are never returned in JSON; the browser must not expose them to client-side scripts where protected cookies are supported.
- Identity owns users, credentials, roles, account lifecycle status, and refresh sessions. No other service schema is read or written.
- The frontend must not make user-supplied role or persisted token state authoritative; server-issued role context controls post-login routing.

## API Contract

### Endpoint

POST /api/v1/identity/auth/login

Access: Public and rate limited through the Gateway.

### Request

```json
{
  "identifier": "investor@example.com",
  "password": "<password>"
}
```

Request requirements:

- `identifier` and `password` are required; unknown fields are rejected according to the shared DTO contract.
- Password material is accepted only for the active request and must not be logged, returned, or retained in frontend state after the request completes.
- The Gateway creates or propagates the correlation ID; the browser does not select a user ID, role, or account status.

### Success Response

```json
{
  "accessToken": "<short-lived-token>",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "user": {
    "userId": "uuid",
    "role": "INVESTOR",
    "status": "ACTIVE"
  }
}
```

HTTP status: `200 OK`.

The response establishes a protected refresh session through the approved cookie/session mechanism. The refresh token is never returned in this JSON response.

### Error Response

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "status": 401,
  "code": "INVALID_CREDENTIALS",
  "message": "The credentials are invalid or this account cannot sign in.",
  "fieldErrors": [],
  "correlationId": "correlation-id",
  "retryable": false,
  "details": {}
}
```

Error response requirements:

- `timestamp`: UTC time when the error was generated.
- `status`: HTTP status code.
- `code`: Stable, machine-readable error code.
- `message`: Safe, human-readable message with no credential, account-existence, or internal details.
- `fieldErrors`: Optional field-level validation errors only; it must not identify whether an account exists.
- `correlationId`: Identifier for support and diagnostics.
- `retryable`: Whether the client may safely offer a retry.
- `details`: Optional non-sensitive, contract-approved context only.

### Error Cases

- `400 Bad Request`: Missing, malformed, or unsupported request fields. Code: `VALIDATION_ERROR`; `retryable: false`.
- `401 Unauthorized`: Invalid credentials, unknown identifier, blocked account, deleted account, or inactive account. Code: `INVALID_CREDENTIALS`; `retryable: false`. These conditions must have indistinguishable external behavior.
- `403 Forbidden`: N/A for the public login operation; authorization occurs after successful authentication.
- `404 Not Found`: N/A; the endpoint must not disclose identifier existence.
- `409 Conflict`: N/A unless an approved refresh-session state conflict is defined during planning; do not invent alternate login semantics.
- `429 Too Many Requests`: The public login rate limit is exceeded. Code: `RATE_LIMITED`; `retryable: true` only after the indicated retry window.
- `503 Service Unavailable`: Identity persistence, signing, or protected-session dependency is unavailable. Code: `AUTHENTICATION_UNAVAILABLE`; `retryable: true`.

## Frontend and Experience

### Entry Points, Routing, and Registration Connection

- Implement the login page as the canonical public `/sign-in` route. Reuse the Identity feature, shared UI primitives, Gateway client, route registry, and `PublicShell`; do not create a competing authentication route or a direct Identity-service URL.
- Add a prominent React Router `Link` from `/sign-in` to `/identity/register` with clear copy such as “New to Stockastic? Create an investor account.” The registration page already links back to `/sign-in` for existing users and sends a newly registered user there after success; retain that bidirectional journey.
- Support a `returnTo` query only through the existing `safeReturnDestination` policy. After successful authentication, permit it only when the server-issued role is authorized for that route; otherwise use the approved role landing route, with `/market/discovery` as the safe fallback.
- If a valid session is already established when `/sign-in` loads, redirect to the same safe authorized destination rather than rendering a second login form. A protected-route redirect must preserve only the safe internal destination, never credentials, token values, account state, or error details in the URL.
- Resolve the definitive role-to-landing-page map during T1 and keep it in the centralized route/authorization configuration. React must never infer a role from user-entered data or unverified persisted state.

### Login Form and Interaction Requirements

- Provide a labelled `identifier` field for the registered email or approved login identifier, with `name="identifier"`, `autoComplete="username"`, and a password field with `name="password"`, `type="password"`, and `autoComplete="current-password"`.
- Require both fields locally before submission, but leave credential validity, account lifecycle status, rate limits, and session creation entirely server-authoritative. Local validation must never imply that an identifier is registered.
- Focus the identifier field on initial load. On a validation or request error, focus an error summary and associate it with the affected controls using `aria-invalid` and `aria-describedby`.
- Include an accessible password visibility toggle that is hidden by default, has an explicit accessible name and pressed state, and changes only the display of the in-memory field; it must not persist or log the password.
- Submit by button and Enter key. During an in-flight request, prevent duplicate submissions, disable the submit action, retain only the identifier as needed to correct the form, and announce progress with a non-disruptive live status.
- Clear the password immediately after every completed request, including generic authentication failure, rate-limit, unavailable, and success outcomes. Do not prefill it after navigation or browser refresh.
- Do not add “remember me,” client-side token persistence, social sign-in, or a password-recovery link without a separately approved contract and story. A dead recovery link is not an acceptable substitute for a supported recovery flow.

### State, Error, and Security Requirements

- The login screen reaches Identity only through the approved Gateway client and `POST /api/v1/identity/auth/login`; request bodies, access tokens, refresh cookies, and authorization headers must not be captured in analytics, logs, error reporting, URLs, screenshots, or telemetry.
- Keep identifier, password, submit state, safe errors, and an optional safe `returnTo` value transient. The frontend may store only the approved authenticated user/claims state required by the existing session store; it must not persist raw access tokens, refresh credentials, or password material in local storage, session storage, Redux persistence, or route state.
- Accept the access token only through the approved session transport and let the protected refresh-cookie/session mechanism remain browser-inaccessible where supported. The login component must never read, display, copy, or manually attach a refresh credential.
- On generic `401 INVALID_CREDENTIALS`, show one identical non-disclosing message for unknown identifier, incorrect password, blocked account, deleted account, and inactive account. Clear the password, preserve only the identifier, and provide no account-state-specific call to action.
- Render distinct but safe states for local validation, loading, generic unauthorized, rate limiting (including server-provided retry guidance when approved), unavailable/retryable failure, unexpected failure, and successful authenticated navigation. Do not retry credential submission automatically.
- For retryable availability failures, provide one explicit retry control that resubmits only after the user selects it. Preserve or show the safe correlation ID only when supplied by the approved error contract; never expose internal diagnostics.
- Use the shared `Alert`, `FormError`, `Button`, `Input`, `Label`, and feedback components. The page must be keyboard complete, have visible focus, semantic labels, live status/error announcements, non-color cues, a 320 CSS pixel layout, and support 200% zoom.

### Frontend Acceptance Evidence

- Integration tests cover the Gateway login request shape, no direct-service URL, required local fields, duplicate-submit prevention, password clearing, generic `401` parity, rate-limit/unavailable recovery, and no automatic credential retry.
- Navigation tests cover `/sign-in` to `/identity/register`, the existing registration-success return to `/sign-in`, safe `returnTo` filtering, already-authenticated redirect, authorized role landing, and fallback for an unauthorized/invalid return route.
- Session/security tests prove that passwords, raw access tokens, refresh credentials, and authorization headers are absent from browser persistence, route state, UI receipts, logs, and test diagnostics; they also prove the component never reads a refresh cookie.
- Accessibility and responsive tests cover labels, autocomplete semantics, password-toggle state/name, error focus and association, live announcements, keyboard-only submit/navigation, visible focus, 320 CSS pixels, and 200% zoom.

## Database Changes

- Migration: Add the Identity-owned refresh-session schema required by the approved authentication design, with forward and rollback/backout notes.
- Tables: Identity credential/account-state reads and an Identity refresh-session record. Store refresh-token material only in the approved protected form; never persist a client-visible raw token value.
- Indexes: Add only approved lookup, expiry, revocation, and user-session indexes needed to validate and revoke refresh sessions safely.
- Seed data: Representative test fixtures for active, blocked, deleted, inactive, and invalid-credential scenarios; no production credential or token seeds.

## Backend Behavior

- Controller boundary: Accept the public request, apply request-shape validation, correlation, rate-limit integration, safe error mapping, protected refresh-cookie/session handling, and the approved `200 OK` response.
- Service behavior: Normalize the identifier, verify credentials using the configured adaptive password mechanism, evaluate lifecycle status, create the refresh session atomically, and issue the access token only after all checks succeed.
- Repository behavior: Read and write only Identity-owned account, credential, and refresh-session records. Durable session storage supports expiry and revocation for ID-US-003 and ID-US-004.
- Transaction behavior: A credential or lifecycle rejection, session-write failure, or signing failure must not leave a usable new refresh session or return an access token.
- Error behavior: Use the shared safe error envelope. Never expose account existence, password material, token values, stack traces, database details, or internal authorization decisions.

## Integrations and Dependency Behavior

- Public traffic enters through the API Gateway and uses the approved versioned login contract.
- No cross-service write, outbox event, or external identity-provider integration is required by this story.
- Persist and protect the refresh session before returning a successful access response. If that dependency fails, return a safe retryable availability result rather than a partial success.
- Login retries are safe only when they do not reuse or disclose credentials; duplicate-submit behavior and any concurrent-session policy must be defined in the specification before implementation.

## Observability and Operations

- Propagate a safe correlation ID through Gateway and Identity and include it in error responses and diagnostic evidence.
- Record structured authentication outcome category, account-state category where safe internally, rate-limit result, dependency outcome, and latency without identifiers beyond approved safe fields.
- Never log passwords, access-token values, refresh-token values, cookies, or raw authorization headers.
- Expose health/readiness evidence sufficient to distinguish an unavailable Identity or session dependency from an invalid login.
- Record audit events only through the approved Identity audit contract, with redacted metadata and no authentication secrets.

## Security

- Token or session type: Short-lived Bearer access token with server-issued user/role/status context plus a protected, revocable refresh session.
- Required permissions: None before authentication; successful sessions carry the server-issued role context used by later protected routes.
- Ownership rules: Identity exclusively owns credential verification, account-status eligibility, token issuance, and refresh-session lifecycle.

### Authentication and Authorization

- Access classification: Public and rate limited.
- Authentication behavior: Identity validates submitted credentials and lifecycle eligibility, then issues an access token only for an active user and establishes the protected refresh session.
- Authorization behavior: No caller role is required to invoke login. The returned role is server-issued context for downstream authorization and role-based routing.
- Unauthorized behavior: Return the generic `401 INVALID_CREDENTIALS` result for unknown, invalid, blocked, deleted, or inactive accounts without revealing which condition applied.
- Forbidden behavior: Not applicable before authentication; protected routes evaluate the issued access token and role under their own contract.

## Acceptance Criteria

- [ ] **AC-001**: Given valid credentials for an active user, when login succeeds, then the user receives the approved short-lived access token with role context and exactly the protected refresh-session behavior defined by the contract.
- [ ] **AC-002**: Given an unknown identifier, incorrect password, blocked account, deleted account, or inactive account, when login is attempted, then no session is created and the externally observable result does not reveal whether the identifier exists or which account state applied.
- [ ] **AC-003**: Given the login UI receives a success or failure result, when it updates client state, then it stores only approved session state, routes by the server-issued role, and does not expose refresh credentials to client-side scripts where supported.
- [ ] **AC-004**: Given malformed, rate-limited, unavailable, or interrupted login attempts, when the outcome is shown, then the user receives an accessible safe state with correlation-aware support context where applicable and no password, token, or account-existence disclosure.
- [ ] **AC-005**: Given concurrent or repeated submissions, when the operation completes or fails, then no partial protected session is presented as successful and retry behavior remains bounded and safe under the approved session policy.
- [ ] **AC-006**: Given a visitor is on `/sign-in` without an account, when they choose to register, then they can navigate through the canonical React Router link to `/identity/register`; after registration succeeds, they can return to `/sign-in` without credentials, tokens, or unsafe navigation state being carried between pages.

## Tests

- Unit tests: Identifier/request validation, credential-verification result mapping, lifecycle-state matrix, token-claim construction, refresh-session creation, safe error mapping, and redaction.
- Integration tests: Active-user login; unknown identifier, wrong password, blocked, deleted, and inactive rejection parity; protected refresh-cookie/session behavior; atomic failure of session creation; rate-limit and dependency-unavailable paths.
- Contract tests: `POST /api/v1/identity/auth/login` request/response, stable `401` non-disclosure behavior, shared error envelope, correlation ID, Gateway-only routing, and no refresh token in JSON.
- Security tests: Password and token log redaction, no client-readable refresh credential, forged role/subject prevention, expiry/claim constraints, and direct-service access rejection where Gateway-only policy applies.
- Frontend/accessibility tests: Canonical login-to-registration navigation, loading, required-field validation, password visibility semantics and clearing, generic unauthorized feedback, role routing, safe return destinations, rate-limited and unavailable recovery, keyboard/focus behavior, responsive layout, and no persistent browser-session secrets.
- Acceptance evidence: Map all automated or manual results to AC-001 through AC-006, including concurrency/session, redaction, Gateway, migration, navigation, and role-routing evidence.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

- The approved login contract accepts an `identifier` and password and returns the documented `accessToken`, `tokenType`, `expiresIn`, and user context.
- `ACTIVE` is the only account state eligible for this login flow; exact lifecycle enum ownership remains with Identity.
- The protected refresh mechanism uses browser protections available to the deployed environment and is never a JSON response field.

### Dependencies

- ID-US-001 registration and Identity-owned credential/account-state contract.
- PLAT-007 authentication/security infrastructure and PLAT-008 frontend/Gateway session integration.
- Approved Gateway public login route, rate-limit policy, shared error envelope, correlation, audit/redaction, token-signing, and protected cookie/session configuration.
- ID-US-003 refresh and ID-US-004 logout must reuse this story's approved refresh-session contract rather than introduce a second session model.

### Environment Configuration

- Variable or setting: Identity database connection and refresh-session persistence configuration.
- Required value/source: Environment-specific Identity configuration and approved secret store.
- Local development behavior: Use the repository's local Identity profile and deterministic active/ineligible account fixtures; never use production credentials or token material.
- Variable or setting: Access-token signing/verification configuration, expiry policy, and protected refresh-cookie/session settings.
- Required value/source: Approved deployment configuration and secret-management mechanism; values must not be committed.
- Local development behavior: Use non-production secrets and local secure-cookie/session settings only as documented by the approved Identity configuration contract.
- Secret handling: Never commit passwords, signing keys, access tokens, refresh tokens, cookies, private environment files, or full authorization headers.

## Out of Scope

- Registration, registration-policy retrieval, or registration-status recovery; see ID-US-001.
- Refresh-token rotation or renewal; see ID-US-003.
- Logout/revocation UX and replay handling; see ID-US-004.
- Password reset/change, profile, KYC, portfolio, wallet, trading, notifications, and external single-sign-on.
- Persisting passwords, refresh tokens, or arbitrary authorization data in browser script-readable storage.

## Risks, Decisions, and Clarifications

- Risk: Differing error codes, timing, or UI messages can disclose identifier existence or account status. Mitigation: test generic `401` behavior across all rejected-account cases and avoid sensitive logging.
- Risk: A token response before protected-session persistence can create a partial authentication result. Mitigation: establish the approved refresh session before committing a successful login response.
- Risk: Browser persistence can expose session secrets. Mitigation: refresh credentials use the approved protected cookie/session mechanism and the frontend retains only approved transient state.
- Decision: The public API is `POST /api/v1/identity/auth/login`; it returns the documented short-lived access-token shape and never returns a refresh token in JSON.
- Decision: Exact refresh-session rotation/replay semantics belong to ID-US-003, and explicit logout/revocation behavior belongs to ID-US-004; this story only creates the initial protected session.
- Clarification required before implementation: Define the approved concurrent-session, device/session limit, cookie attributes for each environment, and login rate-limit thresholds in the specification/contracts.

## Readiness and Completion

### Definition of Ready

- Backlog owner, sprint, priority, dependencies, owning service, and acceptance outcomes are identified.
- Login request/response, generic failure semantics, account lifecycle states, session model, Gateway policy, and frontend storage boundary are approved or explicitly marked for specification resolution.
- The session migration, token-signing/key-management approach, protected cookie/session settings, rate-limit policy, and role-routing map are reviewed.

### Definition of Done

- All AC-001 through AC-006 have linked passing evidence.
- Identity-owned credential verification, lifecycle checks, protected refresh-session creation, token issuance, generic error handling, correlation, redaction, and failure atomicity are verified.
- Login UI accessibility, responsiveness, role routing, session-storage restrictions, and safe recovery states are verified.
- Migration/backout, contract compatibility, security/audit impact, and known limitations are documented.

## Implementation Notes

- T1 — Define and approve the login/session boundary, request and response shapes, generic error codes, lifecycle states, ownership, exclusions, concurrent-session policy, and protected cookie/session attributes.
- T2 — Add the Identity-owned refresh-session migration, constraints, indexes, repository queries, forward/rollback notes, and active/ineligible representative fixtures.
- T3 — Implement credential verification, active-account gating, short-lived role-aware access-token issuance, protected refresh-session creation, and non-disclosing failure behavior.
- T4 — Integrate through the approved Gateway contract with public rate limiting, correlation, safe retry/degraded behavior, security, and redacted audit/operational evidence.
- T5 — Implement the `/sign-in` screen and approved login adapter using project UI primitives; connect it bidirectionally with `/identity/register`; add safe return handling, authenticated redirect, server-role routing, transient secret cleanup, accessible password visibility, and loading, validation, generic unauthorized, rate-limited, unavailable, success, and recoverable-error states.
- T6 — Link unit, integration, contract, security, concurrency/session, frontend/accessibility, and end-to-end evidence to every acceptance criterion.
