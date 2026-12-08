# Research: ID-US-002 Authenticate and Create a Session

## Decision: Replace the development-fixture login mapping with the approved database-backed contract

**Decision**: The existing development login mapping accepts `username` and returns snake-case token fields without Identity account/session persistence. The implementation will remove that conflicting public login mapping and place the approved `identifier`/`password` database login behavior behind the Identity database profile. Public JWKS publication and authenticated internal service-token issuance remain separate responsibilities.

**Rationale**: Only one public route can own `/api/v1/identity/auth/login`. The approved contract requires Identity account lifecycle evaluation, a `user` context, a protected refresh session, and the existing safe error envelope; the fixture does not supply these requirements.

**Alternatives considered**:

- Keep both mappings: rejected because overlapping route mappings make behavior profile-dependent and untestable.
- Extend the fixture with database behavior: rejected because credential, lifecycle, transaction, and session rules belong in the Identity service layer, not the development issuer controller.

## Decision: Use opaque, hashed Identity-owned refresh sessions

**Decision**: Login creates a random opaque refresh credential, persists only its protected hash with a per-session identity, and sends the raw value only through the configured host-only `HttpOnly`, `Secure`, `SameSite=Lax` cookie scoped to Identity authentication paths. Documented local development alone may set `Secure=false`.

**Rationale**: Opaque hashed records provide per-session expiry and independent revocation for ID-US-003 and ID-US-004 without exposing a refresh value to the browser runtime or ordinary diagnostics.

**Alternatives considered**:

- Return a refresh JWT in the JSON response: rejected by the story and browser-security boundary.
- Store a raw opaque token: rejected because database compromise would make active credentials reusable.
- Reuse the access JWT as refresh credential: rejected because it cannot safely implement independent revocation and rotation.

## Decision: Persist failed login attempts in the Identity schema

**Decision**: Record only failed attempts for the 15-minute policy using normalized-identifier and client-source fingerprints, timestamp, and expiry/query indexes. Do not store raw passwords, raw tokens, raw source addresses, or unbounded history. The service evaluates five failed attempts in the rolling window before verifying another credential and returns the generic rate-limited result.

**Rationale**: The clarified policy is credential-aware and must survive a service restart. Identity owns the authentication decision and can apply the same non-disclosure behavior for known and unknown identifiers.

**Alternatives considered**:

- Reuse the Gateway's generic per-IP request limiter alone: rejected because it cannot count failed attempts by normalized identifier plus client source.
- Keep the failure window only in application memory: rejected because restarts would silently reset the security control.
- Store the raw identifier or IP address: rejected because it unnecessarily persists personal/network data.

## Decision: Trust client source only when derived and forwarded by Gateway

**Decision**: Gateway removes any caller-provided client-source header on the public login route, derives the source from its trusted request context, and forwards a dedicated trusted value to Identity. Identity accepts that value only after its existing Gateway-only boundary accepts the request.

**Rationale**: A browser-supplied forwarding header would allow rate-limit-key spoofing. Gateway is already the only public entry point and is the appropriate source of trusted edge metadata.

**Alternatives considered**:

- Let Identity read browser-supplied forwarding headers: rejected as spoofable.
- Add another public Gateway endpoint: rejected because the existing versioned login route already owns the operation.

## Decision: Preserve generic Gateway limits and add login-specific failure enforcement

**Decision**: Keep the existing Gateway request limiter for broad edge protection. Add the credential-aware failed-attempt policy in Identity, using the Gateway-provided source signal and the approved 5/15-minute rule.

**Rationale**: The two controls protect different risks: generic edge abuse versus authentication failures. Neither replaces the other.

**Alternatives considered**:

- Move all rate limiting into Identity: rejected because Gateway still owns edge-wide throttling.
- Parse login request bodies in Gateway to count identifiers: rejected because it complicates the reactive proxy and duplicates Identity authentication behavior.

## Decision: Expand Identity role compatibility without adding account-provisioning scope

**Decision**: The migration may widen the existing account-role constraint from investor-only to the approved roles required by the Gateway/route contract, at minimum `ADMIN` alongside `INVESTOR`. It does not add administrator creation, role-management UI, or a new provisioning workflow.

**Rationale**: The clarified administrator landing cannot be reached by a legitimate persisted role while the current Identity constraint permits only `INVESTOR`. Role-aware authentication must not depend on an impossible database state.

**Alternatives considered**:

- Leave the constraint investor-only: rejected because it contradicts the administrator routing requirement.
- Add administrator registration to this feature: rejected as out of scope.

## Decision: Use existing frontend session and navigation boundaries

**Decision**: The login screen uses the Identity feature API adapter, existing Gateway client with credentials enabled, existing session slice/effects, route registry, redirect policy, public shell, and shared accessible controls. It stores only approved user/claim session state; the raw access token remains non-persistent and the refresh credential is never read by frontend code.

**Rationale**: The project already has the route/session primitives required for protected-route recovery and refresh. A dedicated client auth store or parallel router would duplicate existing behavior and risk secret persistence.

**Alternatives considered**:

- Use browser local/session storage for token values: rejected by the story and frontend guidance.
- Add a separate authentication application or route family: rejected because Identity owns the current public route and registration journey.
