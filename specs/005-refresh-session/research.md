# Research: ID-US-003 Refresh and Restore User Session

## Decision: Rotate opaque refresh credentials with retained family lineage

**Decision**: Every successful renewal creates a new opaque refresh credential, stores only its SHA-256 verification hash, invalidates the presented credential, and retains family/predecessor/successor lineage. Reuse of an already rotated credential revokes the active family and produces a terminal generic session failure.

**Rationale**: The existing ID-US-002 model already uses random opaque credentials and hashes at rest. [OAuth 2.0 Security BCP (RFC 9700)](https://datatracker.ietf.org/doc/html/rfc9700#section-4.14.2) requires public clients to use sender-constrained refresh tokens or rotation with retained relationship data for replay detection. Rotation fits the established cookie model without adding proof-of-possession infrastructure.

**Alternatives considered**:

- Keep one reusable credential until expiry: rejected because replay cannot be detected reliably.
- Use a refresh JWT without server state: rejected because strict reuse detection and family revocation need authoritative lineage.
- Add a reuse grace window: rejected by clarification; normal concurrency is coordinated in the browser instead.

## Decision: Serialize rotation with a database row lock and one transaction

**Decision**: Look up the token hash under a pessimistic write lock and evaluate its state in one transaction. A valid presentation inserts one successor, links the predecessor, and writes mandatory success audit evidence. A reused predecessor revokes its family and writes mandatory replay audit evidence, then returns a replay-rejection result from the transactional service; the controller converts that committed result to generic `401` only after transaction completion. Persistence or audit failure rolls back and becomes `503`, never `401` or success. A second concurrent presenter therefore observes the rotated state and cannot create a sibling successor.

**Rationale**: PostgreSQL row-level `FOR UPDATE` locking blocks competing writers/lockers until the first transaction completes and then exposes the updated row, which gives one authoritative rotation winner. See [PostgreSQL row-level lock behavior](https://www.postgresql.org/docs/17/explicit-locking.html#LOCKING-ROWS).

**Alternatives considered**:

- Check then update without locking: rejected because concurrent requests can create divergent valid branches.
- Rely only on a unique successor constraint and catch conflicts: rejected because explicit state/reuse handling is clearer and must revoke the active family safely.
- Global application lock: rejected because it would not coordinate multiple Identity instances and would serialize unrelated sessions.

## Decision: Preserve the original absolute refresh-session expiry

**Decision**: The first session row establishes the family expiry; every successor copies that timestamp. Rotation does not create a sliding lifetime.

**Rationale**: This matches the clarified specification and prevents indefinite renewal. The browser-based applications guidance in [RFC 10017](https://datatracker.ietf.org/doc/html/rfc10017) says a rotated refresh token must not extend a pre-established maximum lifetime beyond the initial token.

**Alternatives considered**:

- Reset the full lifetime at every rotation: rejected because a stolen long-lived session could continue indefinitely.
- Add both idle and absolute expiry in this story: deferred because no separate idle policy is approved; the existing absolute TTL remains authoritative.

## Decision: Fail closed when the refresh response is ambiguous

**Decision**: A timeout, connection loss, or unreadable response from renewal clears local access/session state and requires a fresh sign-in. The browser does not retry the old refresh credential, reconcile the result, or claim success.

**Rationale**: Rotation may already have committed and changed the shared cookie. Retrying the predecessor would look exactly like replay and must not receive special treatment. This follows the user's explicit clarification and avoids a security-weakening grace path.

**Alternatives considered**:

- Retry once: rejected because the server may have committed rotation.
- Add a reconciliation endpoint: rejected by clarification and unnecessary for the current scope.
- Accept the predecessor briefly: rejected because it weakens strict replay detection.

## Decision: Authenticate `/me` with the existing validated JWT and re-read Identity state

**Decision**: `/me` obtains the subject from Spring Security's validated JWT principal, parses the server-issued user identifier, and reads the current Identity account. It does not trust browser-supplied IDs or stale token role/status claims for the response. Missing/invalid/expired bearer authentication is `401`; a verified subject whose current account is denied is `403`.

**Rationale**: Spring Security's resource-server flow validates signature, expiry, issuer, and audience before placing a JWT authentication in the security context; see [Spring Security JWT resource-server documentation](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html). Re-reading Identity state allows blocking or lifecycle changes to take effect before protected UI is restored.

**Alternatives considered**:

- Return only token claims: rejected because account/KYC state may have changed since issuance.
- Authenticate `/me` directly from the refresh cookie: rejected because `/me` is read-only and must not become a second refresh path.
- Require both bearer and refresh cookie: rejected because a valid access token independently authenticates this read.

## Decision: Keep one current-user shape across supported roles

**Decision**: Return `userId`, `role`, and `accountStatus` for every supported role. For investors, return authoritative `kycStatus`, `tradingEligible`, and `reviewRequired`; for non-investor roles, return those three fields as JSON null.

**Rationale**: This is the clarified contract, keeps client parsing stable, and avoids inventing investor eligibility for administrators.

**Alternatives considered**:

- Omit non-applicable fields: rejected because response shape would vary by role.
- Use multiple role-specific DTOs: rejected as unnecessary contract complexity.
- Return false or a fabricated KYC state: rejected because false is a real investor decision, not “not applicable.”

## Decision: Protect cookie-based refresh with trusted-origin validation

**Decision**: Retain the existing host-only `HttpOnly`, `Secure`, `SameSite=Lax`, authentication-path cookie and credentialed CORS policy. In addition, accept browser refresh only when its Origin/Referer matches configured allowed browser origins; requests still must pass the existing Gateway-only marker. Terminal invalid-session responses clear the refresh cookie and all token/current-user responses use `Cache-Control: no-store`.

**Rationale**: The refresh route is permit-all only because its protected cookie is the credential. SameSite and CORS help, but a focused origin check makes the cookie-authenticated state-changing boundary explicit while leaving bearer APIs stateless.

**Alternatives considered**:

- Enable a framework-wide synchronizer CSRF token: rejected for now because most APIs use bearer headers and the feature has one cookie-authenticated route; a focused boundary is smaller and testable.
- Rely on SameSite alone: rejected because deployment/proxy/origin changes deserve an explicit contract check.
- Return refresh material in JSON: rejected by the security boundary.

## Decision: Coordinate tabs with Web Locks and Broadcast Channel, without persistence

**Decision**: Use one origin-scoped Web Lock for renewal leader election and one Broadcast Channel for short-lived completion/invalidation messages. The leader performs the only refresh. It broadcasts the replacement access token ephemerally; waiting tabs keep it in memory, call `/me`, and become authenticated only after validation. No token is written to localStorage, sessionStorage, IndexedDB, Redux persistence, or URL state.

**Rationale**: The [Web Locks API](https://developer.mozilla.org/en-US/docs/Web/API/Web_Locks_API) serializes same-origin work across tabs, while the [Broadcast Channel API](https://developer.mozilla.org/en-US/docs/Web/API/Broadcast_Channel_API) provides same-origin tab messaging. Together they satisfy the explicit one-renewal clarification without a third-party dependency or refresh-token exposure.

**Alternatives considered**:

- Per-tab refresh: rejected because strict rotation would classify the losing tab as replay and revoke the family.
- Store the access token in localStorage for tabs to read: rejected because credentials must remain non-persistent.
- Add a grace window on the server: rejected by clarification.
- Use only a localStorage lease: rejected because crash/race recovery is harder and storage events do not deliver to the writing tab.

## Decision: Bootstrap from authoritative `/me`, not persisted authentication status

**Decision**: Stop persisting `session.status`; every application load begins in `bootstrapping`. Separate “accept replacement access credential” from “hydrate verified current user.” A refresh success during bootstrap does not unlock routes until the retried `/me` succeeds. Duplicate startup effects share one attempt, and generation guards discard results that predate sign-out or a newer attempt.

**Rationale**: The current store persists status while user/token data are absent, and the current refresh callback marks the session authenticated before `/me`. That can create stale protected-state flashes and clears a valid token when a flat `/me` response is passed through the login-shaped helper.

**Alternatives considered**:

- Keep persisted status as authoritative: rejected because it is not proof of a valid server session.
- Decode the access token in the UI: rejected because current Identity state remains authoritative.
- Make refresh response alone complete bootstrap: rejected because the story explicitly requires `/me` confirmation.

## Decision: Replay one safe read with a freshly attached Authorization value

**Decision**: Automatic recovery applies only to GET/HEAD/OPTIONS. Before the one replay, remove any Authorization value from the failed request configuration so the request interceptor attaches the current in-memory token. Mark the request as replayed; a second `401` terminates recovery. `403`, `404`, `429`, malformed response, and `5xx` never trigger renewal.

**Rationale**: The current spread-copy replay can retain the stale Authorization header. Explicit removal and a retry marker satisfy the bounded-replay contract and prevent loops. Writes remain under their owning idempotency/reconciliation policies.

**Alternatives considered**:

- Replay all methods once: rejected because it can duplicate financial or identity mutations.
- Retry a safe read repeatedly: rejected because it masks terminal authentication failure.
- Refresh on `403`: rejected because clarified `403` means an authenticated but denied account/security state.

## Decision: Extend existing audit, metrics, and shared error conventions

**Decision**: Add stable Identity audit actions for refresh and `/me` success, denial/rejection, replay/family revocation, and technical failure. Use the bounded counters `identity.session.refresh` and `identity.current_user.read` with the fixed `outcome` and `reason` values documented in the API contract. Audit contains safe IDs/reason codes/correlation only, never credential values; metric labels contain no IDs, correlation values, token material, or unbounded text. External invalid-session failures use one safe non-enumerating `401` code; replay detail remains operational. Reuse the current shared error envelope.

**Rationale**: The constitution requires traceable, observable security operations without sensitive payloads. A generic client failure avoids revealing session state while audit/metrics retain operator value.

**Alternatives considered**:

- Return a distinct public replay code: rejected because it adds little recovery value and exposes unnecessary state.
- Log raw token hashes: rejected because even derived credential material is unnecessary diagnostic data.
- Add a new observability subsystem: rejected because the project already has audit, structured logging, correlation, Actuator, and metrics.

## Decision: Use a deterministic account, role, and KYC outcome matrix

**Decision**: Refresh requires an existing `ACTIVE` account. `/me` supports `INVESTOR`, `ADMIN`, and `REVIEWER`; existing denied accounts are `403`, while a verified subject with no account row is `401`. Investor eligibility is true only for `ACTIVE` plus `APPROVED`; `PENDING` alone sets `reviewRequired`; non-investors receive null eligibility fields; unknown values fail closed.

**Rationale**: A closed matrix prevents different controller, frontend, and downstream interpretations of open-ended “eligible” language while preserving one response shape and the clarified authentication-versus-denial boundary.

**Alternatives considered**:

- Treat both a missing account row and an existing `accountStatus=DELETED` row as `403`: rejected because a subject with no current Identity record no longer maps to a usable identity, while the existing `DELETED` row is an authoritative denial.
- Treat every denied account as `401`: rejected because it would misclassify a verified subject and could start a refresh loop.
- Infer eligibility from role alone: rejected because current account and KYC state remain authoritative.

## Decision: Reuse Gateway throttling and retain records until lifecycle approval

**Decision**: Numeric authentication throttling remains owned by the approved Gateway policy. No exact Identity/platform retention duration is currently approved, so this feature adds no purge, archive, export, or deletion job. Minimum necessary refresh lineage and versioned redacted audit/correlation evidence remain append-only until a separately approved lifecycle policy defines bounded handling without weakening replay detection or traceability.

**Rationale**: Gateway thresholds can change independently and should not diverge across service contracts. For retention, explicitly preserving records is safer and testable than claiming a policy that does not yet exist or inventing an unapproved duration.

**Alternatives considered**:

- Invent feature-local limits or retention durations: rejected because no product or security approval supplied values.
- Add an automated purge/archive flow now: rejected because its duration, export requirements, and audit-preservation behavior are not approved.
- Omit throttling and retention behavior entirely: rejected because the constitution requires those security and lifecycle concerns to be explicit.
