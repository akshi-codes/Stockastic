# Feature Specification: Refresh and Restore User Session

**Feature Branch**: `feature/ID-US-003-refresh-session`

**Created**: 2026-09-25

**Status**: Ready for Implementation

**Input**: User description: "Use ID-US-003 to refresh an expired access session, complete the current-user recovery flow, and include required frontend behavior."

## Clarifications

### Session 2026-09-25

- Q: How should concurrent refresh across browser tabs behave? → A: Coordinate across tabs so only one renewal occurs; waiting tabs then revalidate the shared session.
- Q: How should the current-user response represent non-investor roles? → A: Keep one stable response shape and set investor-only eligibility fields to null when they do not apply.
- Q: What happens when refresh rotation may succeed but its response is lost? → A: Treat the outcome as unrecoverable and require a fresh sign-in.
- Q: How should the current-user capability distinguish authentication failure from an ineligible account? → A: Use 401 for missing, invalid, or expired access credentials and 403 for a verified subject whose current account state denies access.
- Q: How should startup describe a valid in-memory access credential when a hard reload clears memory? → A: A hard reload always begins without an access credential; the no-refresh path applies only to an application startup/remount where a valid credential is already present in memory.
- Q: How should `/me` classify an account with `accountStatus=DELETED` versus a missing account? → A: Return 403 when the verified subject still maps to an existing `BLOCKED`, `INACTIVE`, or `DELETED` account; return 401 when no account record exists for the verified subject.
- Q: What navigation follows terminal recovery outcomes? → A: Invalid or expired refresh on a protected route redirects once to sign-in with a validated internal return path; verified account denial uses the existing denied/revoked state; public pages remain usable without redirect.
- Q: Which account, role, and KYC values are supported? → A: Refresh requires `ACTIVE`; current supported credential-bearing roles are `INVESTOR`, `ADMIN`, and `REVIEWER`; investor eligibility is true only for `ACTIVE` plus `APPROVED`, review is required only for `PENDING`, and unsupported values fail closed.
- Q: What happens when a coordinating tab closes or browser coordination is unavailable? → A: Waiting tabs use a bounded wait; leader closure, timeout, ambiguity, or unavailable coordination clears transient state and requires fresh sign-in in every affected tab.
- Q: What is the exact refresh-expiry boundary? → A: The server clock is authoritative and a refresh session is expired when `now >= expiresAt`; rotation preserves that timestamp.
- Q: What happens when browser policy prevents the refresh cookie from being sent? → A: Treat it as a missing credential, return the generic 401 outcome, clear local authentication state, and require sign-in.
- Q: Does this story define new rate-limit and retention durations? → A: Numeric throttling remains owned by the existing approved Gateway policy. No exact retention duration is currently approved, so this story adds no automated purge, archive, or deletion; minimum necessary refresh lineage and audit/correlation evidence remain append-only until a separately approved policy defines lifecycle handling.
- Q: How can replay revocation remain durable when the client receives `401`? → A: Identity commits the family revocation and mandatory audit evidence as a transactional replay-rejection result, then maps that committed result to the generic `401`; a persistence or audit failure rolls back and returns `503`, never `401` or success.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Continue After Access Expiry (Priority: P1)

As an authenticated user whose short-lived access credential has expired, I can continue an eligible read-only workflow without signing in again while my protected refresh session remains valid.

**Why this priority**: Access expiry is expected during normal use. Recovering transparently prevents unnecessary interruption while preserving the security boundary of the longer-lived session.

**Independent Test**: Start with an eligible user, a valid refresh session, and an expired access credential. Attempt a protected read and verify that one session renewal occurs, the read completes once with current authorization, and the user remains authenticated.

**Acceptance Scenarios**:

1. **Given** an eligible user with an expired access credential and a valid refresh session, **When** the user requests protected read-only information, **Then** the session is renewed once and the original read succeeds using the replacement access credential.
2. **Given** several eligible reads fail together because the same access credential expired, **When** recovery begins, **Then** they share one renewal attempt and each read is retried no more than once.
3. **Given** eligible reads fail in multiple tabs that share one session, **When** renewal begins, **Then** one tab performs the renewal while the others wait and revalidate the resulting shared session before retrying.
4. **Given** a refresh session is missing, expired, revoked, invalid, previously used, or belongs to a currently ineligible account, **When** renewal is attempted, **Then** no usable credential is issued and the user is returned safely to sign-in.
5. **Given** a protected write fails because access expired, **When** the failure is handled, **Then** the write is not automatically replayed unless that business operation has a separately approved safe-replay contract.
6. **Given** renewal may have rotated the credential but the response is lost, **When** the browser cannot confirm the replacement, **Then** it does not reuse the old credential or attempt reconciliation and requires the user to sign in again.

---

### User Story 2 - Restore Identity After Reload (Priority: P1)

As a returning authenticated user, I can reload or reopen the application and have my identity and current access restored from my protected session without seeing protected content based on stale browser state.

**Why this priority**: Access credentials are intentionally kept out of persistent browser storage. Without startup recovery, every reload would incorrectly appear signed out or rely on untrusted stale state.

**Independent Test**: Sign in, remove the in-memory access credential by reloading while retaining a valid protected refresh session, and verify that the application renews once, confirms the current user, and restores the correct authorized destination.

**Acceptance Scenarios**:

1. **Given** an application startup or remount where a valid access credential is already present in memory, **When** startup recovery checks the current user, **Then** authoritative identity, role, account state, and applicable eligibility are restored without renewing the session; a hard browser reload is handled by the no-credential scenario because transient memory does not survive it.
2. **Given** a reload with no in-memory access credential and a valid refresh session, **When** the initial current-user check is unauthorized, **Then** one renewal occurs, the current-user check is retried once, and the application restores the verified user.
3. **Given** renewal succeeded but the repeated current-user check is unauthorized, **When** recovery completes, **Then** the new credential and user state are cleared and no further renewal loop starts.
4. **Given** current-user recovery is still pending, **When** routing is evaluated, **Then** protected content remains unavailable until authoritative user context is confirmed.
5. **Given** a supported non-investor role signs in, **When** current-user context is restored, **Then** the stable current-user shape is returned with common identity and account fields populated and investor-only eligibility fields set to null.

---

### User Story 3 - Recover Safely From Session Failure (Priority: P2)

As a user whose session cannot be renewed or whose current-user state cannot be confirmed, I receive a clear, accessible recovery path without loops, leaked credentials, or misleading authentication state.

**Why this priority**: Failure is less frequent than valid recovery but must be safe and understandable because it controls access to protected financial workflows.

**Independent Test**: Exercise terminal session rejection and temporary current-user unavailability from both public and protected pages, then verify bounded behavior, accurate state, accessible feedback, and safe sign-in navigation.

**Acceptance Scenarios**:

1. **Given** a terminal invalid or expired renewal result on a protected page, **When** recovery fails, **Then** authentication state is cleared and the user is redirected once to sign-in with only an approved internal return destination; a verified account denial instead uses the existing denied/revoked state.
2. **Given** a terminal renewal rejection on a public page, **When** recovery fails, **Then** the public page remains usable and no redirect or repeated error cycle occurs.
3. **Given** the current-user check is forbidden, missing, malformed, or temporarily unavailable, **When** startup recovery handles the result, **Then** it does not issue another renewal attempt or grant protected access, and it distinguishes access denial from temporary unavailability.
4. **Given** the user signs out while recovery is in progress, **When** an older recovery result arrives, **Then** that result cannot restore the invalidated session.
5. **Given** the access credential is valid but the authoritative account has status `BLOCKED`, `INACTIVE`, `DELETED`, or is otherwise denied, **When** current-user recovery runs, **Then** access is denied as forbidden and no renewal attempt is made.

### Edge Cases

- Multiple browser tabs or simultaneous protected reads detect the same expired credential at nearly the same time; the tabs coordinate one renewal and waiting tabs revalidate before retrying.
- The old refresh credential is presented again after successful rotation, including concurrent reuse attempts; family invalidation has the same outcome regardless of request ordering.
- Renewal succeeds but its response is lost, making the browser uncertain whether rotation completed; the outcome fails closed and requires a fresh sign-in.
- The account status becomes `BLOCKED`, `DELETED`, `INACTIVE`, `PENDING`, or otherwise ineligible after login but before renewal or current-user lookup; a verified subject is denied as forbidden rather than treated as an expired credential.
- Current-user data changes between renewal and the following current-user check.
- A current-user response is structurally incomplete, contradictory, or contains an unsupported role or status.
- A stale request still carries the expired authorization value after renewal.
- Startup recovery is invoked more than once by application lifecycle behavior.
- Sign-out or cross-tab invalidation races with renewal or current-user recovery.
- The current-user capability is unavailable while the refresh session may still be valid.
- A protected write receives an expiry response and has no approved idempotency or reconciliation behavior.
- Browser protections prevent the protected refresh credential from being sent in the current environment; this is treated as a missing credential rather than temporary availability.
- The coordinating tab closes, signs out, or loses the refresh response while other tabs are waiting; every waiting tab reaches the same bounded fail-closed sign-in outcome.
- The server evaluates a refresh credential exactly at its absolute expiry timestamp; equality is expired.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST allow a user with a valid, unrevoked refresh session and currently eligible account to obtain a replacement short-lived access credential after access expiry.
- **FR-002**: Every successful renewal MUST rotate the refresh credential; the credential used for that renewal MUST become unusable immediately.
- **FR-003**: Rotation MUST NOT extend the approved absolute lifetime of the refresh session unless a future approved policy explicitly introduces sliding expiry.
- **FR-004**: The system MUST reject missing, malformed, unknown, expired, revoked, or previously used refresh credentials without issuing any usable access or refresh credential.
- **FR-005**: The system MUST reject renewal when the owning user no longer satisfies the approved account eligibility policy.
- **FR-006**: A detected reuse of a rotated refresh credential MUST invalidate the related active refresh-session chain and require the user to sign in again. Family revocation and mandatory replay audit evidence MUST commit before the generic client rejection is produced; a persistence or audit failure MUST roll back and return an unavailable outcome without issuing credentials.
- **FR-007**: Credential validation, current-user eligibility validation, rotation, replay-family revocation, and successful credential issuance MUST each have one authoritative outcome; a failed operation MUST NOT be represented to the user as a successful renewal, and a rollback MUST NOT be represented as a completed replay revocation.
- **FR-008**: The system MUST derive the renewed user's identity and role from authoritative server-owned session and account data, never from user-supplied identity or stale browser state.
- **FR-009**: Refresh credentials MUST remain protected from browser scripts and MUST never appear in ordinary response data, URLs, logs, audit payloads, diagnostics, or browser-persisted application state.
- **FR-010**: Stored refresh credentials MUST be represented by non-reversible verification material rather than raw credential values.
- **FR-011**: Session renewal and current-user results MUST prevent shared or browser caching of sensitive authentication state.
- **FR-012**: The system MUST produce safe, correlation-linked operational evidence for successful renewal, rejection, reuse detection, and technical failure without recording credential material.
- **FR-013**: The system MUST provide a read-only current-user capability that resolves the verified access subject to authoritative identity, role, account state, and role-applicable eligibility information.
- **FR-014**: The current-user capability MUST NOT issue or rotate credentials, extend session expiry, alter account state, or expose credentials, sensitive authentication material, or unnecessary personal information.
- **FR-015**: The current-user capability MUST support the current credential-bearing roles `INVESTOR`, `ADMIN`, and `REVIEWER` using one stable response shape; common identity, role, and account fields MUST be populated, while investor-only eligibility fields MUST be null for roles to which they do not apply. Unsupported roles MUST fail closed.
- **FR-016**: The current-user capability MUST classify missing, invalid, expired, or forged access credentials and a verified subject with no corresponding account record as unauthenticated. It MUST classify a verified subject whose existing account has `accountStatus=BLOCKED`, `accountStatus=INACTIVE`, `accountStatus=DELETED`, or is otherwise denied as forbidden.
- **FR-017**: A missing, malformed, contradictory, or temporarily unavailable current-user result MUST be treated as an integration or availability failure, not as proof of an ordinary anonymous session.
- **FR-018**: On application startup or reload, the system MUST remain in a non-authoritative recovery state until current-user identity is confirmed or recovery reaches a terminal outcome.
- **FR-019**: Startup recovery MUST first attempt to confirm the current user with any available in-memory access credential. A hard browser reload MUST be treated as having no access credential because transient memory does not survive reload.
- **FR-020**: If the startup current-user check fails specifically because access is unauthenticated, the system MUST perform at most one renewal and at most one repeated current-user check.
- **FR-021**: The system MUST store replacement access credentials only in transient memory and MUST preserve them while incorporating a current-user result that contains no credential.
- **FR-022**: The system MUST normalize current-user account and eligibility information into one consistent authenticated-session representation before enabling protected routes.
- **FR-023**: Concurrent eligible failures caused by one expired access credential, including failures across browser tabs sharing the session, MUST coordinate one in-progress renewal attempt; waiting tabs MUST revalidate the resulting session before retrying. If safe coordination is unavailable, the leader closes, or the wait times out or becomes ambiguous, affected tabs MUST fail closed without starting independent refresh attempts.
- **FR-024**: Each eligible failed read MUST be replayed at most once after renewal and MUST use the replacement credential rather than retaining the expired authorization value.
- **FR-025**: A second unauthorized outcome after renewal MUST terminate recovery, clear unusable authentication state, and MUST NOT start another renewal cycle.
- **FR-026**: Only an unauthenticated result caused by missing, invalid, or expired access credentials MAY trigger session renewal. Forbidden account or security denials, missing capabilities, malformed responses, rate limits, and temporary service failures MUST NOT trigger renewal.
- **FR-027**: Protected writes MUST NOT be automatically replayed unless their owning business contract explicitly authorizes safe retry or reconciliation.
- **FR-028**: Terminal missing, invalid, expired, revoked, reused, ambiguous, or unsent-cookie renewal failure MUST clear transient credentials and authenticated user state and require fresh sign-in. A protected route MUST redirect once to sign-in; a public page MUST remain usable without redirect.
- **FR-029**: Recovery failure on a public page MUST leave that page usable; invalid or expired recovery on a protected page MUST prevent protected content and preserve only a relative same-origin return path. A verified account denial MUST use the existing denied/revoked state and MUST NOT initiate refresh.
- **FR-030**: Session failure and temporary recovery unavailability MUST be communicated with accessible status or error feedback, keyboard-operable recovery actions, visible focus, and no reliance on color alone.
- **FR-031**: Duplicate startup invocations MUST be coordinated so they do not cause duplicate renewal attempts or conflicting authenticated-state updates.
- **FR-032**: Results from older recovery attempts MUST NOT restore a session after explicit sign-out, cross-tab invalidation, or a newer session attempt.
- **FR-033**: Other protected resources MUST continue to perform their own current authorization and eligibility checks; current-user recovery MUST NOT be treated as a permanent authorization grant.
- **FR-034**: The feature MUST preserve existing registration and sign-in content, navigation, validation, accessibility, responsive behavior, and visual design except for session-recovery feedback strictly required by this feature.
- **FR-035**: If the browser cannot confirm whether refresh rotation completed because the response was lost or timed out, it MUST NOT reuse the old refresh credential, reconcile the ambiguous rotation, or claim recovery; it MUST clear local authentication state and require a fresh sign-in.

#### Approved Decision Refinements

The following requirements make earlier security and recovery requirements objectively testable; they do not introduce separate feature scope.

- **FR-036**: Only an account with `accountStatus=ACTIVE` MAY renew. For an `INVESTOR`, `tradingEligible` MUST be true only when account status is `ACTIVE` and KYC status is `APPROVED`; `reviewRequired` MUST be true only for `PENDING`. `NOT_SUBMITTED` and `REJECTED` MUST produce both values false. Non-investor roles MUST receive null investor-only fields; unknown or malformed values MUST fail closed as an integration failure.
- **FR-037**: Refresh-family invalidation MUST be limited to the family containing the reused credential and MUST NOT revoke unrelated families for the same user unless a separate approved account-wide action requires it.
- **FR-038**: The server clock MUST be authoritative for refresh validity. A refresh credential is valid only while `now < expiresAt`; equality or a later time is expired, and every successor MUST preserve the original family expiry. Access-token expiry MUST use the existing Spring Security JWT timestamp validation with no feature-specific clock-skew override; the frontend MUST NOT interpret or extend `exp` with a local grace period.
- **FR-039**: Terminal refresh rejection MUST expire the configured refresh cookie using the same name, path, and security attributes whenever a response can safely do so; refresh success MUST replace it only after the authoritative transaction commits.
- **FR-040**: The refresh boundary MUST use the approved Gateway authentication-throttling policy. This story introduces no new numeric threshold; a `429` MUST never trigger another renewal or automatic retry.
- **FR-041**: Refresh lineage, audit evidence, and correlation data MUST contain only the minimum identifiers and state needed for replay detection and traceability. Because no exact lifecycle policy is currently approved, this story MUST NOT introduce automated purge, archive, export, or deletion; these records remain append-only until a separately approved Identity/platform policy defines lifecycle handling without weakening replay detection or audit evidence.
- **FR-042**: A return destination MUST be a normalized relative application path. Absolute URLs, protocol-relative values, alternate origins, unsafe schemes, and invalid paths MUST fall back to the default authenticated destination.
- **FR-043**: Refresh and current-user audit evidence MUST use the approved versioned audit envelope and include actor, action, target, timestamp, outcome, correlation, service, and schema version without credential material. Metrics MUST use the bounded names and tag sets defined by the session API contract and MUST NOT use identifiers, correlation values, token data, or unbounded text as labels.

### Session and Current-User Decision Matrix

| Condition | Refresh | `/me` | Frontend outcome |
|---|---|---|---|
| `ACTIVE` supported role with valid session/token | Allowed | `200` | Continue after authoritative hydration |
| Existing `BLOCKED`, `INACTIVE`, `DELETED`, or otherwise denied account | Generic `401`; no credential | `403` | Denied/revoked state; no refresh from `/me` |
| Verified subject has no account row | Generic `401`; no credential | `401` | One bounded refresh only when reached from an eligible safe read, then sign-in if repeated |
| Missing/unsent/invalid/expired/revoked/reused refresh credential | Generic `401`; clear cookie when possible | Not applicable | Clear transient state and require sign-in |
| Unsupported/malformed role, account state, or KYC state | No credential | Integration/availability failure | Fail closed without refresh loop |

| Role/KYC condition | `kycStatus` | `tradingEligible` | `reviewRequired` |
|---|---|---:|---:|
| `INVESTOR`, `APPROVED`, account `ACTIVE` | `APPROVED` | `true` | `false` |
| `INVESTOR`, `PENDING` | `PENDING` | `false` | `true` |
| `INVESTOR`, `NOT_SUBMITTED` or `REJECTED` | Current value | `false` | `false` |
| `ADMIN` or `REVIEWER` | `null` | `null` | `null` |

### Key Entities

- **Refresh Session**: A protected, revocable server-owned session associated with one user. It has an issue time, absolute expiry, current validity state, and enough lineage to detect reuse after rotation without storing raw credentials.
- **Access Credential**: A short-lived proof of the authenticated subject and role used for protected requests. It is transient in the browser and replaced after valid renewal.
- **Current User Context**: The authoritative read-only view of the verified subject's identity, role, account state, and role-applicable eligibility used to hydrate the application safely. Its shape is stable across supported roles; investor-only eligibility attributes are null when not applicable.
- **Recovery Attempt**: A bounded startup or expiry-recovery operation with one current-user check, at most one shared renewal, at most one retry, and protection against stale completion after invalidation.
- **Session Family**: The related sequence of refresh credentials created by rotation for one logical session. Reuse of an older member invalidates the related active chain.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In acceptance testing, 100% of eligible users with valid refresh sessions continue an interrupted read-only workflow without manual sign-in and with no duplicate business action.
- **SC-002**: For every tested burst of 2 to 50 simultaneous expiry failures from one user session, including failures distributed across multiple browser tabs, exactly one renewal attempt occurs and each eligible read is retried no more than once after session revalidation.
- **SC-003**: In 100% of tested missing, expired, revoked, reused, invalid, and user-ineligible refresh cases, no usable replacement credential is issued and recovery terminates without a loop.
- **SC-004**: With healthy Gateway and Identity dependencies and no injected network delay, after 10 unmeasured warm-up attempts, at least 95 of 100 measured recovery attempts MUST complete within 2 seconds from the initial `/me` dispatch until authenticated state or completed sign-in/denied routing, without displaying protected content before identity confirmation.
- **SC-005**: All supported user roles restore the same current-user field set with correct authoritative role and account context in acceptance testing; non-investor cases contain null investor-only eligibility fields and zero fabricated eligibility values.
- **SC-006**: Across security, log, browser-storage, URL, response, and audit inspections, zero raw refresh credentials, passwords, full authorization values, or signing secrets are exposed.
- **SC-007**: Across all tested access-expiry scenarios, zero protected writes without an approved safe-replay contract are automatically repeated.
- **SC-008**: Every tested sign-out, cross-tab invalidation, and newer-session race prevents an older recovery result from restoring authenticated state.
- **SC-009**: Keyboard-only and assistive-technology checks can identify recovery progress, failure, and sign-in actions in 100% of tested session-recovery states at supported desktop and mobile widths.
- **SC-010**: All acceptance scenarios can be traced to passing functional, contract, security, concurrency, accessibility, and end-to-end evidence before release approval.
- **SC-011**: In 100% of tested lost-response and timeout-after-rotation scenarios, the browser performs no second renewal with the old credential, reports no successful recovery, and requires a fresh sign-in.
- **SC-012**: In 100% of tested current-user outcomes, missing, invalid, or expired access credentials produce an unauthenticated result eligible for bounded renewal, while verified accounts with status `BLOCKED`, `INACTIVE`, `DELETED`, or another denied state produce a forbidden result with zero renewal attempts.

## Assumptions

- ID-US-002 supplies the initial protected refresh session and short-lived access credential; this feature extends that established session model.
- Successful renewal uses single-use refresh rotation with strict reuse rejection and related-session invalidation; no reuse grace window is assumed.
- Browser tabs sharing one session coordinate renewal so ordinary multi-tab concurrency does not present the rotated credential twice; this coordination does not weaken strict rejection of genuine credential reuse.
- Rotation preserves the approved absolute refresh-session expiry rather than creating an indefinitely sliding session.
- An ambiguous refresh outcome caused by a lost or timed-out response is not reconciled and has no retry or grace path; the user must sign in again.
- A current-user read is required to confirm authoritative application identity after reload because access credentials are intentionally not persisted in browser storage.
- Investor eligibility is returned only from authoritative Identity-owned information. One stable current-user shape applies to all supported roles, with investor-only eligibility fields set to null for other roles rather than omitted or populated with invented values.
- Only read-only requests are eligible for automatic replay by default. Any write retry requires an independently approved business contract.
- Temporary current-user unavailability does not prove that credentials are revoked; the application denies protected access until recovery can be retried safely.
- Current-user recovery uses unauthenticated outcomes only for missing, invalid, expired, or forged access credentials; a verified user denied by current account or security policy receives a forbidden outcome and is not renewed.
- Existing sign-in and registration journeys remain unchanged except for accessible messaging and safe navigation required when recovery fails.
- The API Gateway remains the sole browser entry point, and Identity remains the owner of users, account lifecycle, roles, and refresh sessions.
- Numeric refresh throttling remains owned by the approved Gateway policy. Until a separate Identity/platform lifecycle policy is approved, this feature retains minimum necessary lineage and audit/correlation evidence append-only and introduces no automated purge, archive, export, or deletion.
- Acceptance evidence uses the frontend's supported browser matrix. Responsive accessibility evidence covers at least 375 px, 768 px, and 1440 px widths with keyboard and screen-reader review of every recovery state.
