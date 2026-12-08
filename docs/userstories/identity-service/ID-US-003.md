# ID-US-003 - Refresh an expired access session

## Story Metadata and Traceability

- Sprint / status: Sprint 2 / To Do
- Owner(s): Akshay, Naveen
- Owning service: Identity
- Priority / estimate: Medium / 5 points
- Dependency: [ID-US-002 - Authenticate and create a session](ID-US-002.md)
- Backlog source: [ID-US-003](../../planning/backlog.md#id-us-003--refresh-an-expired-access-session)
- Requirements traceability: PRD 6.1–6.2, 7–9, 11.4, 12, as recorded in the backlog.
- Contract sources: [Identity Service contract](../../../contracts/services/identity-service.md) and [consolidated API contracts](../../../contracts/consolidated-api-contracts-v1.md).
- Template source: [userstory-template.md](../../templates/userstory-template.md)
- Document status: Clarified, planned, tasked, and analyzed; ready for implementation. The approved behavior is detailed in `specs/005-refresh-session/`.
- Approved story scope extension: Include the read-only `/identity/me` endpoint and the frontend session-restoration flow, as requested alongside refresh. This edit documents implementation requirements only.

## User Story

As an authenticated user,
I want the platform to refresh an expired access session and restore my current identity when I reload or reopen the application,
so that I can continue authorized workflows without signing in again while my refresh session remains valid, with current account and eligibility information.

## Scope

Repository: Stockastic.
Module: Identity Service and shared frontend session integration.
Frontend: Existing Axios/Gateway client, transient access-token state, single-flight refresh coordination, bounded safe request replay, `/me` bootstrap and response normalization, protected-route readiness, and accessible sign-in recovery.
Backend: Protected refresh endpoint, read-only `GET /api/v1/identity/me`, strict single-use refresh-family rotation, authoritative current-user/account/eligibility reads, token issuance, and safe operational evidence.
Database: Existing Identity-owned refresh-session and user-account records plus the approved forward migration for refresh-family lineage and replay detection.
External Services: API Gateway for browser access. No Portfolio, Trading, Market Data, Notification, or external identity-provider calls are required to refresh a session.

## Functional Flow

### Access Expiry and Refresh

1. A protected request fails because its access session is no longer valid. The frontend applies the approved refresh eligibility policy; an ordinary authorization denial must not become a refresh loop.
2. The Axios integration coordinates concurrent eligible failures into one in-flight refresh operation for the failed-request burst. Refresh calls themselves bypass the refresh interceptor.
3. The browser sends `POST /api/v1/identity/auth/refresh` through the Gateway with the existing protected refresh cookie. A valid access token must not be required to renew an expired access session.
4. Identity resolves the protected refresh credential against its stored hash and verifies expiry, revocation, reuse state, session ownership, and current user eligibility.
5. Missing, unsent, invalid, expired, reused, revoked, or user-ineligible credentials fail without issuing usable tokens. Only `ACTIVE` accounts can refresh; terminal failures expire the configured cookie where a response can safely do so. Reuse revokes only the affected family and writes mandatory replay audit evidence in one transaction; the controller returns generic `401` only after that replay-rejection result commits. Revocation or audit persistence failure rolls back and returns `503`, never `401` or success.
6. For a valid session, Identity atomically rotates the credential once, links the successor to the same family, preserves the original absolute expiry, and returns the documented short-lived access-token response. Any replacement refresh credential is delivered only through the protected cookie mechanism.
7. The frontend replaces its in-memory access token and updates only approved session context. Eligible safe requests are replayed at most once using the new token, not the stale Authorization header.
8. Mutating requests are not automatically replayed without an explicitly approved idempotency/recovery contract. Refresh must not duplicate orders, transfers, registration, or other side effects.
9. If refresh is invalid, expired, or ambiguous on a protected route, the frontend clears unusable authentication state and redirects once to `/sign-in` without repeated refresh attempts. Preserve only a normalized relative application return path; forbidden account state uses the existing denied/revoked UI, and public pages remain usable without redirect.

### Application Startup, Reload, and Current-User Recovery

1. On application startup or reload, enter the existing bootstrapping state. A hard reload has no access token because tokens are memory-only; the pre-existing-token path applies only to a startup/remount in the same JavaScript lifetime. Persisted frontend status is never proof of authentication.
2. Send one coordinated `GET /api/v1/identity/me` through the Gateway. Attach the current in-memory Bearer token if available. A refresh cookie alone does not authorize this read, and the browser must not try to inspect an HttpOnly cookie.
3. Identity validates the access token and resolves its verified subject against current Identity-owned user/account/eligibility data. Return only the approved current-user DTO. This read does not issue credentials, rotate cookies, or extend session expiry.
4. If the initial read receives `401`, join the existing single-flight refresh operation. A valid cookie allows refresh even though the access token is missing or expired. Store the returned access token only in memory, then retry `/me` once using that new token.
5. Normalize the flat `/me` response into the existing frontend session model, including the documented `accountStatus` versus login `user.status` distinction. Preserve the refreshed token: a `/me` response has no `accessToken` field and must not clear it.
6. Mark startup recovery authenticated only after a valid `/me` result. Apply the existing authorized route/role mapping and approved safe return destination; downstream APIs remain responsible for authorization.
7. If refresh or the retried `/me` returns a terminal authentication failure, clear token and user/claims state, stop recovery, and route a protected-page visitor to `/sign-in`. A signed-out visitor on a public page may remain there without a redirect loop or repeated error notices.
8. Do not refresh on `/me` `403`, `404`, timeout, or `5xx`. Forbidden results deny protected access; a missing route or malformed response is an integration failure, not evidence of an ordinary signed-out user. Transient `/me` failures show a bounded accessible unavailable/retry state without granting protected access or falsely claiming credential revocation.
9. Deduplicate repeated bootstrap invocations and coordinate them with refresh. Ignore late recovery responses after sign-out/invalidation or a newer session attempt so that stale requests cannot restore an invalidated session.

### Login and Ongoing Use

- Preserve ID-US-002 login behavior and its token response. Reuse the same current-user adapter whenever `/me` hydrates or revalidates account context; do not introduce a second login flow or persist tokens.
- `/me` supplies current account context at read time, not a permanent authorization grant. Map eligibility only from approved server fields; do not infer trading approval from login success or a role alone.
- When an ordinary protected read expires during use, use the bounded refresh flow above. No new polling interval, background timer, or refresh-on-every-navigation behavior is introduced.

## API Contract

### Endpoint

`POST /api/v1/identity/auth/refresh`

Access: Protected refresh cookie through the Gateway; not anonymous authorization and not dependent on an unexpired Bearer access token. If browser policy prevents the cookie from being sent, the request follows the generic missing-credential `401` path.

### Request

The current frontend sends no JSON body and includes browser credentials (`withCredentials: true`). The refresh credential is supplied by the protected cookie, never by script-readable JSON, query parameters, or a user-selected subject/role.

Request-body handling, cookie attributes, CSRF/origin controls, and Gateway policy must be confirmed in the approved implementation contract before coding. No new request fields are introduced by this story draft.

### Success Response

HTTP status: `200 OK`.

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

This is the existing consolidated login/refresh response example. `expiresIn` reflects the configured access lifetime. User and role context comes from authoritative Identity state. Refresh values are never included in JSON. The cookie is replaced only after committed rotation and every successor retains the original refresh-family expiry; the server treats `now >= expiresAt` as expired.

### Error Response

Shared-envelope shape; stable error codes are finalized in the feature contract and must remain non-enumerating for invalid refresh state:

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "code": "SESSION_INVALID",
  "message": "Your session could not be renewed. Please sign in again.",
  "fieldErrors": [],
  "correlationId": "correlation-id",
  "retryable": false
}
```

Error response requirements:

- `timestamp`: UTC time when the error was generated.
- `code`: Stable machine-readable code; invalid credential states share `SESSION_INVALID` rather than exposing replay/session detail.
- `message`: Safe user-facing explanation with no token, account-enumeration, or internal implementation details.
- `fieldErrors`: Optional approved request validation information; never echo cookie or credential values.
- `correlationId`: Support and diagnostic correlation identifier.
- `retryable`: Contract-approved safe recovery meaning, not permission to blindly replay a rotating refresh request.

### Error Cases

- `400 Bad Request`: Malformed or unsupported request input, including a body where none is supported.
- `401 Unauthorized`: Missing/unsent, invalid, expired, reused, revoked, or user-ineligible refresh session. No usable access or replacement refresh tokens are issued; clear the cookie where safe.
- `403 Forbidden`: Trusted-origin or Gateway-only security policy rejection. No refresh-on-403 loop.
- `404 Not Found`: N/A for session lookup; do not expose whether a session or user exists.
- `409 Conflict`: N/A unless the approved concurrency contract defines it. Do not invent a retryable conflict response for reused credentials.
- `429 Too Many Requests`: The approved Gateway authentication-throttling policy was exceeded. Numeric thresholds remain owned by that policy; do not refresh or automatically retry.
- `503 Service Unavailable`: Use `AUTHENTICATION_UNAVAILABLE` for a safe dependency, persistence, signing, or required-audit failure. Do not claim successful rotation or automatically replay an ambiguously completed refresh.

### Current-User Endpoint

`GET /api/v1/identity/me`

Access: Authenticated Bearer access token through the Gateway. No JSON body, user ID parameter, role override, or refresh credential in the request payload.

Success: `200 OK`, using the existing Identity Current User / Eligibility Response:

```json
{
  "userId": "uuid",
  "role": "INVESTOR",
  "accountStatus": "ACTIVE",
  "kycStatus": "APPROVED",
  "tradingEligible": true,
  "reviewRequired": false
}
```

- The example is not a default response. Read authoritative Identity-owned state; never hard-code KYC approval or eligibility to make bootstrap succeed.
- Derive identity from the verified token subject. Reject invalid signatures, expiry, issuer/audience violations under the configured token contract, and an absent/ineligible authoritative user.
- Support `INVESTOR`, `ADMIN`, and `REVIEWER`. Investor mapping is: `APPROVED` → eligible true/review false; `PENDING` → eligible false/review true; `NOT_SUBMITTED` or `REJECTED` → both false. `ADMIN` and `REVIEWER` receive null investor-only fields; unsupported values fail closed.
- Return no access token, refresh token, password, credential hash, unnecessary personal data, or internal diagnostics. Apply `Cache-Control: no-store` to current-user and token responses and prevent shared caching.
- Reading `/me` does not update refresh-session records, change account state, rotate credentials, or prolong expiry. It records versioned redacted success/denial audit evidence and the bounded `identity.current_user.read` metric defined by the feature contract.
- Use `401` for missing/invalid/expired credentials or a verified subject with no account row. Use `403` for a verified subject whose existing account has `accountStatus=BLOCKED`, `accountStatus=INACTIVE`, `accountStatus=DELETED`, or is otherwise denied. Keep frontend handling consistent.
- `404` is not a user/session-existence response; an unavailable endpoint is an integration defect. `409` is not applicable to this read. Map dependency failures to the approved safe unavailable response (normally `503`); no refresh-on-unavailable behavior. Gateway `429` handling, if configured, respects the advertised retry window.
- Do not expose the internal service eligibility endpoint to browsers as a substitute for `/me`; reuse approved Identity domain reads behind the public controller boundary.

## Frontend Implementation Requirements

- Reuse `frontend/src/features/identity/api.js`, `frontend/src/api/gatewayClient.js`, `frontend/src/store/sessionEffects.js`, `frontend/src/store/sessionSlice.js`, and the existing route guards/UI feedback components where required. Limit changes to session recovery and strictly necessary supporting tests.
- Separate credential updates from current-user hydration. The existing `recoverSession` path reads `session.accessToken` and expects a nested `user`; do not pass the flat `/me` DTO through unchanged or clear a valid token because that read omits credentials.
- Normalize `/me` into the approved session shape and translate role/eligibility into existing authorization checks only through an explicit reviewed mapping. Do not fabricate a `claims` API field or trust stale persisted claims.
- Replace a failed request's stale Authorization header when replaying with the fresh token; spreading the original request configuration must not preserve the expired credential.
- Ensure `onRecovered` from a bootstrap refresh does not prematurely render authenticated protected content before the subsequent `/me` validation completes. Distinguish this from the existing successful-login flow.
- Coordinate one bootstrap and one refresh per eligible failure burst, including delayed failures belonging to the same expired-token generation. Mark each replay so a second `401` cannot start another refresh loop.
- Exclude refresh itself and public authentication failures from recursive recovery; honor `skipSessionRefresh`. Never refresh on `403` or automatically replay a business mutation.
- Distinguish anonymous, bootstrapping, authenticated, denied, and temporarily unavailable outcomes using existing state patterns; extend only as needed. A `/me` `404` must not silently masquerade as successful anonymous detection.
- Keep tokens and current-user sensitive data out of Redux persistence and browser storage. Invalidation must clear the in-memory token as well as user/claims state; late responses and existing cross-tab invalidation must not restore it.
- Preserve current registration/sign-in layout, links, animations, validation, and password behavior. Reuse existing loading/status/error primitives with keyboard access, visible focus, appropriate live announcements, stable layout, responsive behavior, and safe sign-in return navigation. No new screen, dependency, or design system is required.

## Database Changes

- Migration: Reuse `V4__create_identity_login_sessions.sql` as the existing baseline; do not edit it. Add the planned forward migration for family, predecessor/successor, and rotation lineage, backfilling each V4 row as its own family.
- Tables: Identity owns `refresh_session` and `user_account`. Existing refresh fields include `session_id`, `user_id`, `token_hash`, `issued_at`, `expires_at`, and `revoked_at`; store no raw refresh credential.
- Indexes: Reuse the existing unique token-hash constraint and user/expiry index. Add lookup, lineage, or concurrency constraints only when justified by the approved policy.
- Seed data: Synthetic valid, expired, revoked, reused, and user-ineligible fixtures; no production credentials or session records.
- `/me`: Read existing Identity-owned user and eligibility data; no new session table or migration solely for this endpoint. Resolve missing authoritative eligibility sources during planning rather than adding fabricated defaults or cross-schema reads.

## Security

- Token or session type: Short-lived Bearer access token and protected opaque refresh credential established by ID-US-002; refresh credentials remain hashed at rest and unavailable to browser scripts.
- Required permissions: Possession of a valid eligible refresh session owned by an `ACTIVE` account. No KYC approval is required merely to refresh.
- Ownership rules: Resolve the user from the server-owned session, not client-supplied IDs or roles; read/write only Identity-owned data.

### Authentication and Authorization

- Access classification: Refresh authenticates by protected refresh credential, including when the access token has expired; `/me` authenticates by a valid Bearer access token.
- Authentication behavior: Validate the session and current account eligibility before returning token material; apply atomic policy-approved session changes.
- Authorization behavior: Preserve authoritative role context and downstream permission/KYC checks. Refresh must not grant new permissions or bypass account restrictions.
- Unauthorized behavior: Fail safely without tokens, invalidate unusable frontend session state, and return the user to sign-in without an infinite loop.
- Forbidden behavior: Honor approved request security controls without refreshing or replaying a forbidden request.
- Protect cookie-based refresh with reviewed HttpOnly, Secure, SameSite, path, expiry, CORS/credentials, and CSRF/origin rules appropriate to deployment. Never weaken production settings for local convenience.
- Exclude tokens, cookies, passwords, Authorization headers, and raw request bodies from logs, audit, metrics, URLs, and persisted frontend state.
- Use only the contract-defined `identity.session.refresh` and `identity.current_user.read` counters with bounded `outcome`/`reason` values; never place identifiers, correlation values, token material, exception text, or other unbounded data in metric labels.
- Use existing Spring Security JWT timestamp validation with no feature-specific clock-skew override. The frontend must not interpret or extend `exp` with a local grace period.

## Acceptance Criteria

- [ ] **AC-001 (backlog 1):** A valid, unrevoked refresh session for an `ACTIVE` user rotates exactly once, preserves the family absolute expiry, and returns the documented response.
- [ ] **AC-002 (backlog 2):** Expired, reused, revoked, invalid, missing, or user-ineligible refresh attempts fail without issuing usable tokens.
- [ ] **AC-003 (backlog 3):** Concurrent eligible Axios failures share one refresh attempt per failed-request burst; refresh failure redirects to sign-in, and neither refresh nor request replay enters an infinite loop.
- [ ] **AC-004:** A successful refresh updates transient session state and every eligible replay uses the newly issued token; each original request is replayed at most once.
- [ ] **AC-005:** Concurrent refresh submissions cannot bypass reuse rejection or create multiple unauthorized successor credentials; replay-family revocation and mandatory replay audit evidence remain committed after the generic `401`, while a revocation/audit persistence failure rolls back and returns `503`.
- [ ] **AC-006:** Refresh credentials remain cookie-protected and hashed at rest, and no credentials appear in response JSON, logs, audit payloads, URLs, or browser persistent storage.
- [ ] **AC-007:** Refresh does not automatically replay mutations without their explicit safe-replay contract, bypass authorization/KYC gates, or issue tokens to currently ineligible users.
- [ ] **AC-008:** Timeout, dependency, rejected refresh, and repeated-401 paths produce bounded safe recovery with accessible feedback and safe return navigation; no partial or ambiguous renewal is reported as successful.
- [ ] **AC-009:** `/me` resolves the verified token subject and returns the approved authoritative current-user DTO for supported roles, without tokens, cookie rotation, account mutation, or expiry extension, while producing versioned redacted audit evidence and bounded current-user metrics.
- [ ] **AC-010:** Reloading with no in-memory token but a valid refresh cookie completes `/me` → `401` → one refresh → one successful `/me` retry, restoring the current user and preserving the new access token.
- [ ] **AC-011:** Missing or invalid refresh credentials leave a visitor signed out without loops; protected routes redirect safely to sign-in while public routes remain usable. A second `/me` `401` after refresh terminates recovery.
- [ ] **AC-012:** The flat `/me` response is normalized correctly, including account status and approved role/eligibility mapping, without clearing credentials, inventing claims, or prematurely unlocking protected content.
- [ ] **AC-013:** `/me` forbidden, missing-route, malformed-response, timeout, and unavailable outcomes remain distinct from successful authentication; no refresh-on-403/404/5xx, stale authorization, or sensitive cached response is permitted.
- [ ] **AC-014:** Duplicate bootstrap triggers and concurrent failures remain bounded; late responses cannot restore state after invalidation. Session-recovery feedback remains accessible and does not change unrelated page layout or business flows.

## Tests

- Unit tests: Expiry boundaries, revocation/reuse detection, account eligibility, authoritative claims, safe error mapping, token redaction, and approved rotation/renewal state transitions.
- Integration tests: Real Identity persistence for valid renewal and all rejection cases; concurrent use of the same credential; durable replay-family revocation after returned `401`; rollback plus `503` on revocation/audit persistence failure; protected cookie replacement; Gateway routing and security policy.
- Contract tests: Approved refresh request, `200` response, shared errors, correlation, cookie-only refresh credential, no refresh value in JSON, and no requirement for a valid access token.
- Frontend tests: Single-flight failed-request burst; stale Authorization replacement; retry marker; refresh endpoint exclusion; no refresh-on-403; bounded repeated-401 behavior; failure sign-in redirect; no unsafe mutation replay; no persistent token storage.
- Accessibility/smoke tests: Session-expiry announcement, keyboard/focus behavior, safe return destination, and login → access expiry → refresh → continued authorized use; failed refresh → sign-in.
- `/me` backend/contract tests: Verified-subject lookup; expired/forged/missing token; missing/ineligible current account; supported investor/admin/reviewer contexts; authoritative eligibility; exact flat DTO; no-store headers; no token/cookie issuance or expiry-extension writes; versioned audit/bounded metrics; Gateway-only routing and safe error envelopes.
- Bootstrap integration tests: Valid-token `/me` success without refresh; missing-token valid-cookie recovery; invalid-cookie rejection; exactly one refresh and `/me` replay; fresh Authorization header; flat DTO normalization; token preservation; no protected-content flash; public versus protected navigation; `/me` 403/404/503 and malformed response; manual bounded retry; sign-out race and cross-tab invalidation.
- Browser evidence: Login, reload, close/reopen while cookie remains valid, access expiry during concurrent reads, and rejected-refresh sign-in recovery. Verify supported-role routing, preserved downstream authorization after `/me`, no unintended replay of mutations, and 10 warm-up plus 100 measured recoveries with at least 95 completing within two seconds.
- Evidence: Link results to AC-001 through AC-014; include actual database concurrency and browser/session checks rather than relying solely on source-text assertions.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

- ID-US-002 supplies the existing protected refresh-session model; this story must not create a competing authentication system.
- The endpoint and success shape exist in repository contracts; strict single-use family rotation, absolute expiry, generic terminal errors, and lost-response fail-closed behavior are approved in the feature package.
- The current frontend contains `refreshInFlight`, `skipSessionRefresh`, and a safe-method retry guard. Reuse and verify this behavior rather than assuming it fully satisfies this story.
- `/me` is documented and called by existing frontend bootstrap code, but no implementing Identity controller was found during story preparation. Implement and verify the public read rather than treating frontend wiring as completed backend support.

### Dependencies

- ID-US-002 login/session creation, current Identity account/role state, token signing, and Identity persistence.
- Gateway refresh access policy, correlation, rate limiting where approved, browser credential forwarding, and reviewed cookie/CSRF/CORS configuration.
- Existing frontend Gateway client and session lifecycle callbacks; existing audit/redaction conventions.
- Implement the approved strict family rotation, preserved absolute expiry, family-scoped replay revocation, one cross-tab renewal, and lost-response fail-closed behavior. Do not introduce a reuse grace period.
- Apply the approved request validation, generic error/status mapping, cookie clearing/replacement, no-store controls, and Gateway-owned throttling policy from the feature contracts.
- Apply the approved `/me` authoritative sources, `INVESTOR`/`ADMIN`/`REVIEWER` semantics, exact 401/403 mapping, DTO normalization, and safe route mapping.
- No exact Identity/platform retention duration is approved. Introduce no automated purge, archive, export, or deletion; retain minimum necessary refresh lineage and audit/correlation evidence append-only until a separately approved lifecycle policy defines bounded handling.

### Environment Configuration

- Variable or setting: Existing `LOGIN_REFRESH_COOKIE_NAME`, `LOGIN_REFRESH_COOKIE_PATH`, `LOGIN_SECURE_COOKIE`, and `LOGIN_REFRESH_TOKEN_TTL`; Identity database and token-signing settings; Gateway/browser origin policy.
- Required value/source: Approved environment configuration and secret store. Current defaults include `stockastic_refresh`, `/api/v1/identity/auth`, secure cookies enabled, and a 30-day refresh TTL; these are existing defaults, not approval of a new rotation or sliding-expiry policy.
- Local development behavior: Use documented local profiles and synthetic sessions; explicitly review any local cookie exception. Keep the browser on the Gateway boundary, not direct service URLs.
- Secret handling: Commit only placeholders/documented non-secret settings; never commit keys, tokens, cookies, passwords, or local environment files.

## Out of Scope

- Registration or login redesign and replacement of ID-US-002 session creation.
- Explicit logout/revocation UX (ID-US-004); this story still enforces existing revocation and refresh-reuse rejection.
- Password reset/change, KYC workflows, profile updates, portfolio/wallet/trading behavior, notifications, and external SSO.
- Automatic replay of business mutations without approved idempotency semantics.
- Proactive background refresh timers, new session-management screens, or additional libraries unless separately approved.

## Implementation Notes

- T1 — Implement against the approved refresh and `/me` contracts, supported-role decision matrix, frontend recovery transitions, ownership, rotation/reuse/concurrency policy, security controls, failure recovery, and exclusions in `specs/005-refresh-session/`.
- T2 — Assess existing Identity session persistence; add only necessary migration/constraints/indexes, representative fixtures, and forward/backout notes.
- T3 — Implement valid-session renewal/rotation and reject expired, reused, revoked, or ineligible attempts without issuing tokens. Implement read-only `/me` using verified-subject and authoritative Identity data, the existing DTO, safe errors, and no-store responses.
- T4 — Integrate through approved Gateway and Axios boundaries with authorization, correlation, single-flight refresh, bounded safe replay, sign-in recovery, and dependency-degraded behavior. Complete frontend `/me` bootstrap, response normalization, token preservation/header replacement, protected-route readiness, invalidation-race handling, and accessible recovery without redesigning existing pages.
- T5 — Provide versioned redacted audit evidence for refresh and `/me`, and use only the contract-defined bounded metric names/tags for successful and rejected renewal, reuse, failure, current-user reads, and bounded recovery.
- T6 — Map unit, repository, contract, security, concurrency, frontend, and end-to-end evidence to FR-001 through FR-043 and every acceptance/success criterion.
- Follow the repository specification workflow: specify → clarify → plan → checklist → tasks → analyze → implement → converge. This file is the user-story input, not a completed specification, implementation, or acceptance record.
