# Implementation Plan: ID-US-003 Refresh and Restore User Session

**Branch**: `feature/ID-US-003-refresh-session` | **Date**: 2026-09-25 | **Spec**: [spec.md](spec.md)

**Input**: Clarified feature specification at `specs/005-refresh-session/spec.md`

## Summary

Complete the Identity-owned browser session lifecycle after ID-US-002. Add strict single-use refresh rotation with retained family lineage and replay detection, preserve the original absolute expiry, and issue a replacement access token plus protected refresh cookie only after one atomic Identity transaction succeeds. Add the authenticated current-user read that resolves the verified bearer subject against current Identity account and KYC state without issuing or extending credentials.

Complete frontend recovery around those contracts: authoritative startup hydration through `/me`, one bounded refresh-and-retry on `401`, fresh Authorization replacement, no automatic mutation replay, fail-closed handling of ambiguous refresh outcomes, no persisted authentication status, and cross-tab coordination using same-origin transient communication. Gateway remains the sole browser entry point and receives only focused route/security contract coverage.

## Technical Context

**Language/Version**: Java 21 LTS with Spring Boot 4.x for Identity and Gateway; JavaScript with React 18 and Vite 5 for the frontend.

**Primary Dependencies**: Existing Spring Security resource-server/JWT support, Spring MVC, Spring Data JPA, Flyway, PostgreSQL, Micrometer/Actuator, Axios, Redux Toolkit, React Router, redux-persist, Vitest, Web Locks API, and Broadcast Channel API. No new application dependency is planned.

**Storage**: Identity-owned PostgreSQL schema. Extend `refresh_session` through a new forward-only migration with family/rotation lineage; reuse `user_account` as the authoritative role, account-status, and KYC source. Browser access tokens and cross-tab renewal messages remain transient; refresh credentials remain protected cookies and hashes at rest.

**Testing**: JUnit, MockMvc, Spring Security tests, Spring Boot/PostgreSQL integration and migration tests, Gateway WebFlux contract/security tests, frontend Vitest unit/integration/accessibility/responsive tests, and manual browser/Gateway validation across two tabs.

**Target Platform**: Modern browser frontend through Spring Cloud Gateway; independently deployable Identity service registered through existing discovery. Web Locks requires a secure context, with localhost treated as the documented local-development context.

**Project Type**: Stockastic monorepo with Spring domain services, a WebFlux API Gateway, and one React/Vite frontend.

**Performance Goals**: After 10 unmeasured warm-up attempts with healthy Gateway and Identity dependencies and no injected network delay, at least 95 of 100 measured reload recoveries reach authenticated or safely signed-out state within two seconds from initial `/me` dispatch. A tested burst of 2–50 concurrent same-session failures, including multiple tabs, produces one renewal attempt and at most one replay per eligible read.

**Constraints**:

- Browser traffic uses only Gateway `/api/v1/**` routes; no direct Identity URL or cross-schema access.
- Refresh uses a host-only `HttpOnly`, `Secure`, `SameSite=Lax` cookie scoped to `/api/v1/identity/auth`; only documented local configuration may disable `Secure`.
- Every successful refresh rotates the opaque credential, retains family lineage, preserves the initial absolute expiry, and invalidates the presented credential.
- Reuse invalidates the active family. Lost or timed-out refresh responses fail closed and require sign-in; there is no grace reuse or reconciliation.
- `/me` requires a valid bearer access token, returns one stable response shape, uses null investor-only fields for non-investor roles, sets no credential, and does not mutate session state.
- Only `401` for absent/invalid/expired bearer authentication can initiate refresh. `403`, `404`, malformed data, rate limits, and `5xx` do not.
- Automatic replay is limited to safe reads and occurs once with a freshly attached token; writes require their own approved idempotency/reconciliation contract.
- Access tokens, refresh tokens, Authorization values, passwords, and private session data are not persisted or logged.
- Only `ACTIVE` accounts renew. Current supported credential-bearing roles are `INVESTOR`, `ADMIN`, and `REVIEWER`; unsupported or malformed identity state fails closed.
- The server clock is authoritative for refresh expiry and `now >= expiresAt` is expired.
- Terminal refresh outcomes clear the protected cookie where a response can safely do so; existing accounts with `accountStatus=BLOCKED`, `accountStatus=INACTIVE`, or `accountStatus=DELETED` are `403` on `/me`, while a subject with no account row is `401`.
- Numeric throttling remains owned by the approved Gateway policy. No exact record-lifecycle duration is approved, so this story adds no automated purge, archive, export, or deletion and retains minimum necessary lineage and audit/correlation evidence append-only pending separate approval.
- Access-token expiry uses the existing Spring Security JWT timestamp validation with no feature-specific clock-skew override; the frontend does not interpret or extend `exp`.

**Scale/Scope**: One refresh route, one current-user route, one Identity rotation family model, focused Gateway security/routing evidence, shared frontend session/bootstrap changes, cross-tab coordination, and tests. Registration/login layout, logout implementation, new session-management screens, unrelated services, and additional libraries are out of scope.

## Constitution Check

### Pre-design Gate — Pass

- **Traceability**: ID-US-003 story, clarified spec, this plan, research, data model, contracts, quickstart, later tasks, tests, and implementation remain under `specs/005-refresh-session`.
- **Ownership**: Identity alone owns accounts, KYC state, refresh families, rotation rules, migration, and session audit facts. Gateway owns edge routing/authentication and frontend owns presentation/transient coordination. No service reads or writes another schema.
- **Secure boundary**: Browser calls remain Gateway-only. JWT issuer/audience/expiry are validated at the boundary; refresh values remain cookie-protected and hashed; current-user and token responses are non-cacheable; secrets remain externalized and redacted.
- **Correctness and recovery**: Row-locked transactional rotation permits one successor, retains replay lineage, revokes a reused family, preserves absolute expiry, and fails closed on ambiguous browser outcomes. Financial mutation replay is explicitly prohibited.
- **Contracts and observability**: Refresh/current-user DTOs, status/error semantics, cookie behavior, compatibility, correlation, audit actions, metrics, and safe logs are explicitly designed and tested.
- **Inclusive quality**: Backend unit/security/contract/concurrency/PostgreSQL tests, Gateway tests, frontend lifecycle/concurrency/accessibility/responsive tests, and manual two-tab evidence are planned.
- **Runtime**: All backend work remains Java 21 LTS and Spring Boot 4.x.

### Post-design Gate — Pass

Phase 0 and Phase 1 artifacts resolve refresh lineage, absolute expiry, replay handling, stable role-aware `/me` shape, `401`/`403` separation, cross-tab coordination, stale-header removal, startup races, audit/metrics, migration, and rollback. No constitution exception is required. Browser coordination is limited to same-origin transient state and does not make the client authoritative.

## Project Structure

### Documentation (this feature)

```text
specs/005-refresh-session/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/
│   └── requirements.md
└── contracts/
    ├── id-auth-003-session.md
    └── frontend-session-recovery.md
```

### Planned Source Scope

```text
services/
├── identity-service/
│   ├── src/main/java/com/stockastic/identity/
│   │   ├── controller/          # refresh and authenticated current-user boundaries
│   │   ├── dto/response/        # refresh/login-compatible and current-user DTOs
│   │   ├── entity/              # refresh-family rotation lineage
│   │   ├── exception/           # safe invalid-session, denied, and unavailable mappings
│   │   ├── repository/          # locked token lookup and bounded family updates
│   │   ├── service/impl/        # rotation and current-user domain orchestration
│   │   ├── audit/               # redacted renewal/reuse outcomes
│   │   └── config/              # existing cookie/JWT/CORS properties and security rules
│   ├── src/main/resources/db/migration/ # new forward migration after V4
│   └── src/test/java/com/stockastic/identity/
├── api-gateway/
│   ├── src/main/java/com/stockastic/gateway/config/ # preserve refresh public and /me authenticated boundaries
│   └── src/test/java/com/stockastic/gateway/        # route/security/cookie forwarding evidence
└── frontend/
    ├── src/api/                 # token replacement and same-tab refresh single flight
    ├── src/app/                 # deduplicated authoritative bootstrap
    ├── src/store/               # normalized current-user state; no persisted auth status
    ├── src/routes/              # existing protected/denied/unavailable recovery states
    ├── src/features/identity/   # existing session adapter only
    └── tests/{unit,integration,contract,accessibility,responsive}/
```

**Structure Decision**: Extend the existing Identity controller/service/repository layers and existing shared frontend session boundaries. Reuse the current JWT encoder/decoder, audit service, Gateway security, Axios client, Redux store, route guards, and feedback primitives. Add no auth microservice, browser token store, third-party session library, or unrelated UI component.

## Delivery Approach

1. Reconcile the feature contracts with the current ID-US-002 implementation and publish the stable refresh/current-user and frontend recovery contracts before production changes.
2. Add a new Identity migration that backfills each V4 session as its own family and adds family, predecessor/successor, and rotation-state constraints/indexes without editing V4.
3. Refactor reusable token hashing/generation/access-token issuance behind Identity service boundaries. Add a transaction that locks the presented session, rejects invalid/revoked/expired state, creates one successor with the same absolute expiry for valid rotation, or revokes the reused family with mandatory replay audit evidence. Return replay as a committed service result so the controller maps it to generic `401` only after commit; persistence or audit failure rolls back and maps to `503` without issuing credentials.
4. Add refresh controller behavior for protected cookie extraction, trusted-origin validation, replacement/clearing cookie headers, no-store headers, correlation, safe errors, and login-compatible access response.
5. Add `/me` using the validated bearer subject and an authoritative Identity account lookup. Return common identity/account fields for all supported roles, investor eligibility only for investors, null investor-only fields otherwise, and `401` versus `403` according to the clarified contract. Record versioned redacted success/denial audit evidence and the bounded current-user metric contract.
6. Keep Gateway changes minimal: verify refresh remains public only because the cookie is its credential, `/me` remains bearer-authenticated, cookies and correlation pass through, and browser requests cannot bypass Gateway policy.
7. Replace frontend persisted authentication status with bootstrapping on every load. Separate access-token acceptance from current-user hydration; deduplicate bootstrap; replace stale Authorization before one safe-read replay; fail closed on ambiguous refresh and terminal repeated `401`.
8. Coordinate cross-tab expiry bursts using an origin-scoped Web Lock and Broadcast Channel. The leader renews once and broadcasts the short-lived access result ephemerally; waiting tabs store it only in memory and validate `/me` before becoming authenticated. Unsupported coordination fails closed rather than risking strict-reuse invalidation.
9. Add redacted metrics/audit/logging and comprehensive migration, contract, concurrency, security, lifecycle, accessibility, and browser evidence. Use `identity.session.refresh` with bounded `outcome`/`reason` tags and `identity.current_user.read` with bounded `outcome`/`reason` tags as defined by the API contract; never label metrics with identifiers or token/correlation data. Verify no mutation replay and no credential persistence.
10. Encode terminal navigation deterministically: protected invalid/expired sessions redirect once to sign-in with a normalized relative return path, verified denial uses the existing denied/revoked state, and public pages remain usable.

## Artifact References

- [Research decisions](research.md)
- [Identity session data model](data-model.md)
- [Refresh and current-user API contract](contracts/id-auth-003-session.md)
- [Frontend recovery contract](contracts/frontend-session-recovery.md)
- [Quickstart and validation guide](quickstart.md)

## Complexity Tracking

No constitution violations or approved exceptions are required.
