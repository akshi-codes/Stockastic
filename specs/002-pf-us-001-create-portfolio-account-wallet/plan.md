# Implementation Plan: Create Portfolio Account and Wallet

**Branch**: `feature/PF-US-001-create-portfolio-account-wallet` | **Date**: 2026-09-18 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-pf-us-001-create-portfolio-account-wallet/spec.md`

## Summary

Implement the Portfolio-owned account and wallet foundation for PF-US-001 through the
approved authenticated Identity-triggered internal operation. Portfolio will validate
the authoritative investor identity, create or retrieve exactly one account-wallet pair,
initialize a configured INR wallet with zero available and locked balances, enforce
transactional and uniqueness invariants, and return safe correlation-linked outcomes.

The frontend scope is conditional and read-only. The existing `/portfolio/wallet` route
may consume `GET /api/v1/portfolio/wallet` only after Portfolio publishes an approved
versioned response schema and authorization/error semantics. Until then, the route stays
gated. No browser call to `/internal/v1/portfolio/account-wallet`, wallet creation,
repair, mutation, database access, client-owned financial state, or inferred response
field is planned.

## Technical Context

**Language/Version**: Java 21 LTS for Portfolio service; existing React/Vite frontend
architecture for the conditional wallet view.

**Primary Dependencies**: Existing Spring Boot 4.x Portfolio service, Spring Security,
Spring Data JPA, Bean Validation, Flyway, PostgreSQL, local audit/correlation components,
and the existing frontend Gateway client, route/state/accessibility primitives.

**Storage**: Portfolio-owned PostgreSQL `portfolio` schema for account and wallet data;
wallet presentation data remains ephemeral feature/screen state and is not persisted in
Redux or browser storage.

**Testing**: Maven/JUnit/Spring Boot tests and the repository PostgreSQL integration
profile for backend behavior; existing frontend contract, integration, accessibility,
responsive, and privacy-boundary tests for any enabled wallet view. Use synthetic
identifiers and approved fixtures only.

**Target Platform**: Independently deployable Portfolio Service behind the API Gateway;
authenticated browser frontend using Gateway `/api/v1/**` routes only.

**Project Type**: Multi-service web platform with a Java service, owned relational
persistence, API Gateway boundary, and React/Vite frontend.

**Performance Goals**: No new story-specific latency, throughput, or availability SLO.
Use bounded account/wallet lookups and preserve existing Gateway/service behavior.

**Constraints**: Identity-triggered internal access only for creation; Identity remains
authoritative for investor identity; Portfolio owns account, wallet, balances, statuses,
timestamps, duplicate/retrieved outcomes, and safe errors; INR-only v1; zero server-owned
initial balances; atomic creation; duplicate-safe retries and concurrency; no blind replay
of ambiguous mutations; no cross-schema writes; no public internal route; no invented
Gateway route, response schema, or frontend business rule. The wallet route is gated
until Portfolio publishes its approved versioned read schema.

**Scale/Scope**: One Portfolio account and one wallet per investor identity, with
concurrent-request evidence. Backend work is limited to Portfolio and its approved
contract/migration/tests. Frontend work is limited to the existing conditional wallet
route and its contract-bound state/accessibility/privacy evidence.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- [x] Specification and plan traceability: PF-US-001, its approved requirements,
  clarification decisions, this plan, and later tasks share one feature package.
- [x] Service/schema ownership: Portfolio owns account, wallet, balances, statuses,
  timestamps, and audit outcomes; Identity owns investor identity; the frontend owns
  presentation only.
- [x] Secure boundaries: creation uses the approved Identity-only internal contract;
  browser traffic, if enabled, uses Gateway only; tokens, credentials, internal URLs,
  and sensitive payloads remain redacted.
- [x] Financial correctness: transactionality, uniqueness, idempotency, authoritative
  retrieval/reconciliation, no automatic integrity repair, and no browser mutation are
  explicit.
- [x] Versioned contracts: Portfolio owns the wallet read schema; Gateway routes it
  without defining or reshaping business fields; the route remains gated until approved.
- [x] Inclusive UX: required loading, success, empty, validation, denied, unavailable,
  failure, zero, delayed, stale, and not-yet-loaded meanings plus WCAG 2.1 AA,
  keyboard/focus, announcement, non-color, reduced-motion, 320 CSS pixel, and 200%
  zoom evidence are identified for the conditional view.
- [x] Backend-affecting work targets Java 21 LTS.

No constitution violation or exception is identified. The schema gate is an explicit
release dependency, not an implementation assumption.

## Project Structure

### Documentation (this feature)

```text
specs/002-pf-us-001-create-portfolio-account-wallet/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── pf-us-001-internal-boundary.md
│   └── pf-us-001-frontend-wallet-gate.md
├── checklists/
│   ├── requirements.md
│   └── readiness.md
└── tasks.md                         # Existing artifact; not generated by this plan
```

### Source Code (repository root)

```text
services/portfolio-service/
├── src/main/java/com/stockastic/portfolio/
│   ├── controller/                  # approved internal boundary adapter
│   ├── dto/                         # explicit request/response DTOs
│   ├── entity/                      # Portfolio-owned account and wallet persistence
│   ├── exception/                   # safe error mapping
│   ├── mapper/                      # transport/domain mapping
│   ├── repository/                  # bounded owner-schema queries
│   └── service/                     # ownership, transaction, outcome logic
├── src/main/resources/db/migration/ # Portfolio-owned versioned migration
└── src/test/java/com/stockastic/portfolio/
    ├── controller/
    ├── service/
    ├── repository/
    ├── security/
    ├── concurrency/
    └── migration/

frontend/src/features/portfolio/
├── api.js                           # Gateway adapter; wallet read only if gated contract is approved
├── state.js                         # ephemeral presentation meanings only
├── routes.jsx                        # existing protected route; no new route
└── screens/WalletScreen.jsx          # read-only wallet presentation, schema-gated

frontend/tests/
├── contract/                        # Gateway-only and approved schema checks
├── integration/                     # state, privacy, mutation-boundary checks
├── accessibility/                   # semantic, keyboard, focus, announcement checks
└── responsive/                      # 320 CSS pixel and 200% zoom checks
```

**Structure Decision**: Extend the existing Portfolio Controller → Service → Repository
boundary and existing `features/portfolio` frontend lane. Keep business rules and
financial ownership in Portfolio, keep the Gateway as the only browser boundary, and
reuse existing frontend state, feedback, accessibility, design-token, and responsive
primitives. Do not add a public route or a client-owned wallet mutation.

## Implementation Sequence and Gates

### Phase 0 — Contract baseline and research

1. Reconcile the PF-US-001 internal boundary with the primary story, Portfolio service
   contract, API Gateway contract, and existing feature contract.
2. Record the clarified frontend decisions and the explicit Portfolio-owned wallet
   response-schema approval gate in `research.md` and the frontend gate contract.
3. Confirm that the existing `/api/v1/portfolio/wallet` mapping is a capability name,
   not permission to invent response fields or enable a browser workflow before schema
   approval.
4. **Gate**: no unresolved requirement is silently filled with a route, field,
   freshness rule, authorization rule, or mutation behavior.

### Phase 1 — Backend account/wallet design and approved internal contract

1. Implement the approved request validation, Identity-only authentication, ownership,
   eligibility, safe errors, correlation, and UUID idempotency behavior.
2. Add the Portfolio-owned migration for account and wallet records, uniqueness,
   one-to-one ownership, non-negative `NUMERIC(19,2)` balances, INR, statuses, UTC
   timestamps, and bounded lookup support.
3. Implement one transactional create/retrieve operation with safe uniqueness-race,
   repeat, timeout, dependency, and account-without-wallet reconciliation handling.
4. Integrate the existing local append-only audit boundary without exposing sensitive
   payloads and without reporting a successful mutation when audit persistence fails.
5. **Gate**: exactly one authoritative account-wallet pair can result; no direct
   Identity persistence access, cross-schema write, public internal route, automatic
   repair, or unsafe replay is introduced.

### Phase 2 — Conditional frontend wallet experience

1. Keep the existing protected `/portfolio/wallet` route and Gateway adapter conditional
   on Portfolio’s approved versioned read schema; do not add a create/retrieve mutation.
2. When the schema is approved, bind only to Portfolio-published fields and semantics.
   The Gateway must remain a routing boundary and the frontend must not calculate,
   repair, or reinterpret financial state.
3. Represent loading, success, empty, validation, denied, unavailable, failure, zero,
   delayed, stale, and not-yet-loaded outcomes using shared UX primitives and explicit
   text/non-color cues. Portfolio supplies availability/freshness meanings.
4. Keep wallet data, balances, identifiers, request metadata, credentials, and tokens
   ephemeral; verify no Redux or browser-storage persistence.
5. Apply existing Stockastic tokens and Stockastic brand rules, semantic structure, accessible
   names, keyboard operation, visible focus, announced errors/status, reduced motion,
   320 CSS pixel support, and 200% zoom support.
6. **Gate**: if the approved response schema is unavailable, leave the route gated and
   record the missing owner artifact; do not create substitute fixtures or field-level
   assumptions.

### Phase 3 — Verification and release evidence

1. Run backend unit, contract, security, repository, transaction, migration,
   concurrency/idempotency, dependency-failure, timeout-ambiguity, audit, redaction,
   and reconciliation evidence.
2. Run Gateway boundary evidence proving browsers cannot reach `/internal/v1/**` and
   the frontend uses only approved `/api/v1/**` paths.
3. If the wallet schema gate is open, run wallet state, privacy, accessibility,
   responsive, and no-mutation evidence against approved fixtures only. If closed,
   record these checks as gated rather than simulating them.
4. **Release gate**: all backend PF-US-001 acceptance scenarios pass; the wallet route
   is enabled only when its Portfolio-owned schema and authorization/error semantics are
   approved; no unapproved route, field, state derivation, storage, or mutation exists.

## Error and Recovery Design

- Validation, authentication, authorization, malformed payload, integrity, and
  unsupported-contract outcomes are safe and non-retryable unless the approved contract
  says otherwise.
- Dependency unavailability and timeout ambiguity remain correlation-linked and are
  retried or reconciled only according to the approved safe behavior.
- A timeout or lost acknowledgement is resolved through authoritative lookup or
  reconciliation before any further mutation; the browser never retries creation.
- Account-without-wallet and conflicting-wallet states produce safe integrity evidence;
  no frontend repair or automatic wallet creation is permitted.
- Never expose raw tokens, credentials, internal URLs, stack traces, SQL details, or
  restricted financial payloads.

## Traceability Matrix

| Requirement area | Planned evidence |
|---|---|
| FR-001–FR-007, AC-001–AC-005 | Portfolio service, transaction, ownership, concurrency, retry, and reconciliation tests |
| FR-008–FR-016 | Internal contract, DTO validation, auth, correlation, audit, migration, redaction, and safe-error tests |
| FR-017, FR-020–FR-022 | Gateway exclusion, no-mutation, privacy, UX-state, accessibility, responsive, and design-token evidence |
| FR-018 | `pf-us-001-frontend-wallet-gate.md`, Portfolio schema approval artifact, and Gateway capability check; no schema invention |
| FR-019, FR-019a | Approved Portfolio response/error semantics plus state and integrity-gap presentation tests |
| SC-001–SC-006 | Backend contract, persistence, concurrency, failure, audit, and ownership evidence |
| SC-007–SC-009 | Conditional frontend state/privacy/accessibility/responsive evidence, or explicit gated status until schema approval |

## Rollback and Recovery

- Use the approved forward corrective migration or database backup/snapshot path; never
  edit applied migration history or delete audit evidence.
- Disable the internal caller/feature configuration if verification fails while preserving
  existing records for reconciliation.
- Keep the wallet route gated if Portfolio’s schema, authorization, or safe-error contract
  is not approved; do not ship a guessed fallback.
- Recover ambiguous account-wallet outcomes through Portfolio lookup/reconciliation, not
  a compensating write from Identity, Gateway, or the frontend.

## Complexity Tracking

No constitution violations or unjustified complexity. The conditional frontend phase
reuses the existing route, Gateway client, state, design, accessibility, and responsive
foundations and adds no new public route, schema owner, persistence boundary, or runtime.
