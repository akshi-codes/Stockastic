# Implementation Plan: ID-US-002 Authenticate and Create a Session

**Branch**: `feature/ID-US-002-authenticate-and-create-session` | **Date**: 2026-09-23 | **Spec**: [spec.md](spec.md)

**Input**: Clarified feature specification at `specs/004-authenticate-session/spec.md`

## Summary

Deliver the Identity-owned login and initial protected-session flow. Replace the existing development-fixture login mapping with the approved database-backed contract; verify credentials and active status; create an opaque, independently revocable refresh session; issue the current short-lived access JWT; and expose the result through the Gateway-only route. Add the public `/sign-in` experience using the existing Identity feature, Gateway client, session state, route registry, and shared accessible controls.

The delivery includes the limited Gateway work needed to supply a trusted client-source signal and retain the public edge boundary. It does not add a service, direct browser-to-service path, alternate authentication provider, browser credential persistence, or unrelated UI refactor.

## Technical Context

**Language/Version**: Java 21 LTS and Spring Boot 4.x for Identity/Gateway; JavaScript, React 18, Vite 5, and React Router 6 for the frontend.

**Primary Dependencies**: Spring Security, OAuth2 JOSE JWT support, Spring MVC/WebFlux, Spring Data JPA, Flyway, PostgreSQL, Caffeine (existing Gateway edge policy), Axios, Redux Toolkit, Vitest, and existing shared UI primitives.

**Storage**: Identity-owned PostgreSQL schema. Existing `user_account` and `user_credential` records plus new Identity-only refresh-session and failed-login-attempt records. No other service schema is accessed.

**Testing**: JUnit/MockMvc, Spring Boot integration and PostgreSQL migration tests, Gateway WebFlux contract tests, frontend Vitest integration/accessibility/responsive tests, and manual Gateway cookie/session validation.

**Target Platform**: Browser frontend through Spring Cloud Gateway; Identity and Gateway service deployments registered through existing discovery configuration; local development uses documented non-production configuration.

**Project Type**: Stockastic monorepo with Spring domain services, a WebFlux Gateway, and one React/Vite frontend.

**Performance Goals**: No additional feature-specific latency or throughput SLA is approved. The feature must retain configured request timeouts, return rate-limited or dependency-unavailable outcomes safely, and avoid automatic credential replay.

**Constraints**:

- `POST /api/v1/identity/auth/login` remains Gateway-only, public, and rate limited.
- The access context remains short lived (`expiresIn: 900`); the refresh credential is an opaque browser cookie, never JSON or persistent browser state.
- The refresh cookie is host-only, `HttpOnly`, `Secure`, `SameSite=Lax`, and scoped to Identity authentication paths; only documented local development may set `Secure=false`.
- Five failed attempts per normalized identifier and trusted client source within 15 minutes produce a 15-minute generic retry window.
- Multiple sessions may exist for one user, but are independently revocable.
- `401 INVALID_CREDENTIALS` must be externally indistinguishable for unknown identifier, wrong password, blocked, deleted, and inactive accounts.

**Scale/Scope**: One public login endpoint, one Identity session model, one Gateway trusted-client-source bridge, one public sign-in screen, and focused tests across Identity, Gateway, and frontend.

## Constitution Check

### Pre-design Gate — Pass

- **Traceability**: Spec, clarified decisions, data model, API contract, validation guide, and later tasks are tied to ID-US-002.
- **Ownership**: Identity owns credentials, account eligibility, refresh sessions, failed-attempt records, migration, and audit facts. Gateway owns public routing, correlation, edge controls, and trusted client-source propagation. No cross-service database access is planned.
- **Security**: Gateway-only public access, protected refresh cookie, opaque token storage, safe generic login failure, externalized signing/session configuration, redaction, and audit evidence are required.
- **Correctness/recovery**: Session creation is atomic from the caller's perspective. One submit cannot create duplicate sessions; separate successful sign-ins create independent sessions. Login is not a financial workflow, so financial idempotency/outbox work is not applicable.
- **Quality**: Backend unit/integration/contract/security/migration tests, Gateway route/security tests, frontend integration/accessibility/responsive tests, correlation/redaction checks, and manual cookie behavior are planned.
- **Runtime**: Backend work remains Java 21 LTS.

### Post-design Gate — Pass

The Phase 0 and Phase 1 artifacts resolve the prior session-cookie, concurrent-session, throttle, and role-landing decisions. The existing development login route and generic Gateway limiter are documented compatibility gaps to be reconciled within this feature; no constitution exception is required.

## Research Decisions

See [research.md](research.md) for the rationale, alternatives, and implementation boundaries for database authentication, opaque refresh sessions, trusted client-source throttling, role compatibility, JWT issuance, and frontend session integration.

## Project Structure

### Documentation (this feature)

```text
specs/004-authenticate-session/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── contracts/
    └── id-auth-002-login.md
```

### Planned Source Scope

```text
services/
├── identity-service/
│   ├── src/main/java/com/stockastic/identity/
│   │   ├── controller/          # database-backed login boundary; preserve JWKS/internal-token boundary
│   │   ├── dto/request|response/# explicit login API representations
│   │   ├── entity/              # refresh session and failed-attempt persistence
│   │   ├── exception/           # safe authentication/unavailability exceptions
│   │   ├── repository/          # Identity-only credential, session, and attempt queries
│   │   ├── service/impl/        # login orchestration and transaction boundary
│   │   └── config/              # externalized issuer/session/attempt settings only
│   ├── src/main/resources/db/migration/
│   └── src/test/java/com/stockastic/identity/
├── api-gateway/
│   ├── src/main/java/com/stockastic/gateway/filter/ # trusted source propagation and existing edge policy
│   └── src/test/java/com/stockastic/gateway/
└── frontend/
    ├── src/features/identity/   # login screen, API adapter, public route
    ├── src/routes/              # existing route and redirect policy integration
    ├── src/store/               # approved safe session-state integration
    └── tests/{integration,accessibility,responsive}/
```

**Structure Decision**: Keep domain behavior inside `services/identity-service` and feature presentation inside `frontend/src/features/identity`. Reuse the existing Gateway filter/configuration boundary, Identity audit/error conventions, shared frontend controls, route registry, redirect policy, and session store. Do not introduce another auth service, a shared domain model, or a browser token store.

## Delivery Approach

1. Reconcile the approved API contract with the existing development login fixture. Keep public JWKS and internal service-token responsibilities separate, remove the conflicting development login mapping, and add the database-profile login boundary with explicit request/response DTOs.
2. Add Identity-owned persistence for opaque refresh sessions and failed-login-attempt windows, including the minimal role-constraint migration required to permit the approved administrator route. Never modify applied migrations.
3. Implement service-layer credential verification, active-status gating, generic failure mapping, attempt-window enforcement, atomic session creation, JWT issuance, redacted audit evidence, and protected cookie behavior.
4. Update Gateway only where required: retain the public route and generic edge limiter, strip untrusted client-source input, attach Gateway-derived client source to the Identity login request, and preserve correlation/rate-limit/error behavior.
5. Build the `/sign-in` route and screen in the Identity feature. Use the existing Gateway client and safe session store; connect bidirectionally with registration; support safe return destinations and approved role defaults; never persist secrets.
6. Validate all acceptance paths, including migration/transaction boundaries, no-account-disclosure parity, cookie flags, multiple independent sessions, throttle window, JWT claims, Gateway-only access, role routing, accessibility, and responsive behavior.

## Artifact References

- [Research decisions](research.md)
- [Identity data model](data-model.md)
- [Login API and browser-session contract](contracts/id-auth-002-login.md)
- [Quickstart and validation guide](quickstart.md)

## Complexity Tracking

No constitution violations or exceptions are required.
