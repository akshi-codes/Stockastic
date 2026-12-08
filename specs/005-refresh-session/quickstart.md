# Quickstart: ID-US-003 Refresh and Restore User Session

## Purpose

Use this guide after implementation to verify the Identity rotation model, Gateway boundary, frontend recovery lifecycle, and the security/accessibility acceptance criteria. Run focused tests first, then the integrated browser scenarios.

## Prerequisites

- Java 21 and the repository Maven wrapper/tooling convention.
- Node dependencies already installed for `frontend`.
- PostgreSQL available for database-profile migration and concurrency tests.
- Identity JWT signing/verification configuration and secrets supplied through the established local environment, never committed.
- Gateway and Identity running through the existing discovery/local-stack configuration for browser checks.
- A browser secure context; `localhost` is suitable for local Web Locks and Broadcast Channel validation.

## Static artifact checks

```powershell
Set-Location -LiteralPath "C:\Stockastic"
rg -n "NEEDS CLARIFICATION|\[FEATURE|\[DATE|TODO" "specs/005-refresh-session"
git diff --check
```

Expected: no unresolved template placeholders and no whitespace errors.

## Focused automated validation

Identity unit, security, contract, migration, and concurrency tests:

```powershell
Set-Location -LiteralPath "C:\Stockastic\services\identity-service"
mvn.cmd -Djacoco.skip=true test
```

Run the repository’s PostgreSQL integration-test profile/property with disposable or approved local credentials. Do not point destructive migration tests at shared data.

Gateway route and security tests:

```powershell
Set-Location -LiteralPath "C:\Stockastic\services\api-gateway"
mvn.cmd -Djacoco.skip=true test
```

Frontend checks:

```powershell
Set-Location -LiteralPath "C:\Stockastic\frontend"
npm.cmd run lint
npm.cmd test
npm.cmd run build
```

If Vitest/Vite reports Windows `spawn EPERM`, rerun only the failed frontend command with the required local process permission and record it separately from application test failures.

## Database verification

1. Migrate a clean PostgreSQL schema through all Identity migrations and confirm the new lineage columns, constraints, and indexes exist.
2. Restore a schema at V4 with at least one active and one revoked refresh row, then run the new migration.
3. Confirm each old row has `family_id = session_id`, with null predecessor/successor/rotation fields and unchanged token hash, expiry, owner, and revocation state.
4. Confirm migration rollback is handled through a new corrective forward migration; do not edit an applied migration.

## API verification through Gateway

Use the existing sign-in UI or approved API tooling to obtain the protected cookie; never paste a refresh cookie into source, logs, or evidence. Confirm:

1. Login still returns its existing response and cookie behavior.
2. `GET /api/v1/identity/me` with the issued bearer returns current user data and no `Set-Cookie`.
3. After access expiry, `POST /api/v1/identity/auth/refresh` with the browser cookie returns one login-compatible access response and one replacement cookie.
4. The replacement retains the original family expiry; repeated rotations do not extend it.
5. Presenting the predecessor again returns generic `401` only after family revocation and mandatory replay audit evidence commit. Verify directly in PostgreSQL that the family remains revoked after the response and the current successor can no longer renew. Inject revocation/audit persistence failure and verify rollback plus `503`, with no credential issued and no false revocation claim.
6. Two concurrent server-side presentations yield at most one successor.
7. A blocked/inactive account cannot refresh. A still-valid bearer for a currently denied account receives `403` from `/me`.
8. An `ADMIN` receives the stable `/me` shape with investor-only fields set to null.
9. Untrusted Origin/Referer refresh requests are denied and never rotate state.
10. Successful and failure responses include correlation and no-store behavior; refresh and `/me` produce the versioned audit actions and bounded metric names/tags from the API contract, with no credentials, token hashes, identifiers, correlation values, or unbounded text in metric labels.

## Browser verification

1. Reload a protected route with valid access state: the app shows stable bootstrapping feedback and restores the same safe route after `/me`.
2. Reload with an expired access token and valid cookie: exactly one refresh occurs, the retried `/me` uses the replacement bearer, and protected content appears only after `/me` succeeds.
3. Open two same-origin tabs, expire access, and trigger protected reads together: one refresh request occurs; both tabs validate `/me` and recover.
4. Trigger 2–50 simultaneous safe reads in one tab: one same-tab renewal occurs and each request is replayed no more than once.
5. Inspect the replayed request: it carries the fresh Authorization value, not the stale value from the failed request.
6. Return `403`, `404`, `429`, malformed JSON, network failure, and `5xx`: none initiates refresh.
7. Cause `401` on a mutation: it is not replayed.
8. Simulate a lost refresh response after server commit: the app clears session state and requires sign-in without retrying refresh.
9. Sign out while refresh is in flight: the late result does not restore authentication in either tab.
10. Inspect localStorage, sessionStorage, IndexedDB, persisted Redux state, URLs, and console/network logging: no access token, refresh credential, or persisted authenticated status exists.
11. Close or sign out the leader while another tab waits, disable a required coordination capability, and allow the wait to time out: every affected tab fails closed without issuing a replacement refresh.
12. Exercise `/me` for `INVESTOR`, `ADMIN`, and `REVIEWER`, plus unsupported role/account/KYC values: supported values follow the decision matrix and unsupported values fail closed.
13. Exercise an existing account with `accountStatus=DELETED` and a JWT subject with no account row: the former is `403`, the latter is `401`.
14. Evaluate refresh immediately before and exactly at `expiresAt`: only the former can rotate, and the successor retains the same absolute expiry.
15. After successful `/me` hydration, call representative protected endpoints with insufficient role, account, KYC, and resource authorization; verify each downstream denial remains enforced and does not trigger refresh.

## Accessibility and responsive verification

- Keyboard through loading, expired, revoked, denied, and sign-in recovery paths.
- Confirm focus is not moved unexpectedly and dynamic messages use the established live-region behavior.
- Confirm protected content never flashes before authoritative `/me` success.
- Check 375 px, 768 px, and 1440 px widths for stable recovery/loading dimensions and perform keyboard plus screen-reader review at each recovery state.

For the two-second target, perform 10 unmeasured warm-up attempts, then 100 measured recovery attempts with healthy Gateway and Identity dependencies and no injected network delay. Measure each attempt from initial `/me` dispatch until authenticated state or completed sign-in/denied routing; at least 95 measured attempts must complete within 2 seconds. Record the sample count, durations, count within threshold, and 95th percentile. For concurrency evidence, use one shared user session, 2–50 simultaneous eligible reads, at least two tabs, the frontend-supported browser matrix, and the Gateway network trace as the renewal observation point.

## Acceptance evidence matrix

| Area | Required evidence |
|---|---|
| Rotation | PostgreSQL integration test proving one successor, predecessor invalidation, unchanged absolute expiry, durable family revocation after replay `401`, and rollback plus `503` when mandatory replay revocation/audit work fails. |
| Current user | MockMvc/security contract tests for investor, admin/null eligibility, invalid bearer `401`, current denial `403`, versioned audit evidence, and bounded `identity.current_user.read` metrics. |
| Gateway | WebFlux tests proving refresh routing/cookie forwarding and authenticated `/me` boundary. |
| Frontend | Vitest tests for bootstrap deduplication, safe replay, fresh header, terminal statuses, races, storage boundaries, and preserved downstream authorization after `/me`. |
| Cross-tab | Automated abstraction tests plus a two-tab browser trace showing one network refresh. |
| Quality | Identity/Gateway tests, frontend lint/test/build, accessibility checks, and `git diff --check`. |

The implementation author records this matrix and attaches the evidence to the merge request. The reviewing engineer confirms every category before approval. Numeric throttling is evidenced against the approved Gateway policy. Retention evidence proves that this feature introduced no automated purge, archive, export, or deletion and that minimum necessary lineage and audit/correlation records remain append-only pending a separately approved lifecycle policy.

## Rollback and incident behavior

- Disable frontend automatic recovery through the existing deployment/configuration mechanism only if one is already approved; otherwise deploy a corrective change. Do not re-enable predecessor reuse.
- If replay alarms rise unexpectedly, preserve redacted correlation/audit evidence, revoke affected families, and require fresh sign-in.
- Database corrections use a new forward migration. Never rewrite or delete an applied migration.

## Implementation evidence — 2026-09-25

### Automated results

| Check | Result | Evidence |
|---|---|---|
| Focused Identity session/current-user suite | Passed: 19 tests; 1 PostgreSQL-gated test skipped | `mvn.cmd '-Djacoco.skip=true' '-Dtest=IdentitySessionServiceTest,IdentityRefreshContractTest,CurrentUserServiceTest,IdentityCurrentUserContractTest,IdentityCurrentUserSecurityTest,IdentityRefreshAuditTest,IdentitySessionAuditTest,IdentityLoginContractTest,IdentityRefreshPostgresIntegrationTest' test` |
| Full Identity non-database suite | 68 tests reported: 60 passed, 8 explicitly gated PostgreSQL/integration tests skipped; 0 failures/errors | `mvn.cmd '-Djacoco.skip=true' '-Dsecurity.jwt.signing-jwk=' '-Dsecurity.jwt.allow-ephemeral-signing=true' test`. The two JWT overrides bypassed an invalid local `JWT_SIGNING_JWK` value for tests; no secret was recorded. |
| Full Gateway suite | Passed: 24 tests; 0 failures/errors | `mvn.cmd '-Djacoco.skip=true' test` from `services/api-gateway` |
| Frontend Vitest suite | Passed: 34 files and 95 tests; 0 failures | `npm.cmd test`; sandboxed attempts produced Windows `spawn EPERM`, and the permission-enabled rerun passed after the final timeout assertion was added. |
| Frontend lint | Passed | `npm.cmd run lint` |
| Frontend production build | Passed; 2,679 modules transformed | `npm.cmd run build`; the existing bundle-size warning reported a 769.61 kB chunk over Vite's 500 kB advisory threshold. |
| Whitespace validation | Passed after the final evidence edit; no whitespace errors | `git diff --check` |

### Requirement-to-evidence map

| Requirements | Concrete evidence | Status |
|---|---|---|
| FR-001–FR-012; AC-001, AC-002, AC-005–AC-007; SC-003, SC-007 | `IdentitySessionServiceTest`, `IdentityRefreshContractTest`, `IdentityRefreshAuditTest`, `IdentitySessionAuditTest`, `IdentitySessionFailureContractTest`, migration/repository tests, `IdentityRefreshRouteContractTest`, and the documented cookie/contract review | Automated evidence passed; disposable PostgreSQL execution remains pending. |
| FR-013–FR-017, FR-036, FR-043; AC-009, AC-012, AC-013; SC-005, SC-012 | `CurrentUserServiceTest`, `IdentityCurrentUserContractTest`, `IdentityCurrentUserSecurityTest`, `IdentitySessionAuditTest`, `IdentityCurrentUserRouteContractTest`, and bounded metric-label enforcement | Automated evidence passed. |
| FR-018–FR-035, FR-042; AC-003, AC-004, AC-008, AC-010, AC-011, AC-014; SC-001, SC-002, SC-008, SC-009, SC-011 | `gatewaySessionRecovery.test.js`, `sessionCoordinator.test.js`, `sessionState.test.js`, `sessionBootstrap.test.js`, `sessionFailureRecovery.test.js`, `sessionRecovery.a11y.test.js`, `sessionRecovery.responsive.test.js`, and updated login/route/state-boundary tests | Automated abstraction evidence passed; real two-tab, assistive-technology, race, and timing observations remain pending. |
| FR-037–FR-041; AC-005, AC-006, AC-013; SC-006 | Family-scoped repository/service tests, strict expiry checks, terminal cookie expiry, Gateway `429` route/policy tests, API contract review, and source/storage boundary tests | Automated evidence passed; runtime database, browser storage/network, and redacted log inspection remain pending. |
| SC-004, SC-010 | This quickstart defines the 10 warm-up plus 100 measured-run method and the full acceptance matrix | Pending measured runtime evidence and final release mapping. |

The implementation maps every FR and AC group to source and automated test evidence. Task T063 remains open until T062 supplies the required runtime evidence for the SC items that cannot be established by unit or contract tests alone.

### Remaining commands and manual evidence

Run the gated PostgreSQL tests only against a disposable or explicitly approved local database:

```powershell
Set-Location -LiteralPath "C:\Stockastic\services\identity-service"
mvn.cmd '-Djacoco.skip=true' '-Dpostgres.integration-tests=true' test
```

Then start the approved local Gateway, Identity, and frontend stack and execute the Browser verification section above. Capture a redacted two-tab network trace, lost-response/sign-out race results, browser storage and log inspection, and 10 warm-up plus 100 measured attempts. Record all 100 durations, the count at or below two seconds, and the 95th percentile. Do not include cookies, bearer values, token hashes, signing material, or other credentials in the evidence.
