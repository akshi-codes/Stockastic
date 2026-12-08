# Implementation Plan: TR-US-001 Order-Entry Eligibility Guard

**Branch**: `service/trading-service` | **Date**: 2026-09-16 | **Spec**: [spec.md](./spec.md)

**Plan revision**: 2026-09-17 — reconciled approved dependency field/freshness semantics and analysis findings.

**Input**: Feature specification from `/specs/003-tr-us-001-order-entry-eligibility/spec.md`

**Note**: This plan follows the approved TR-US-001 story, the v1 Trading/Identity/Market Data/Gateway contracts, and the repository-level contract conventions.

## Summary

Implement a read-only Trading eligibility guard in front of the existing OR-001 order-preview flow. The guard derives the subject from the verified request context, obtains the current Identity eligibility decision, validates the canonical `stockId` through Market Data, maps business rejection separately from dependency failure, and passes an authoritative eligible result into preview processing.

The change extends the Trading service and the existing Gateway-routed Trading UI. It introduces no order persistence, reservation, Portfolio call, outbox event, durable eligibility cache, database migration, or production seed data. Typed dependency adapters and contract-faithful local doubles isolate the current Identity and Market Data scaffold gaps. The same guard contract is designed for later OR-002 reuse without implementing order submission.

## Phase 1 Setup Baseline

Recorded during Phase 1 setup on 2026-09-16:

| Boundary | Verified repository baseline | Setup implication |
|---|---|---|
| Trading | `TradeOrderController` and `TradeOrderService` currently expose the existing submit path; no preview controller/service or canonical `stockId` preview DTO exists yet. | Preview work remains in later phases; existing submit behavior must remain separate. |
| API Gateway | `GatewayRoutes`, correlation, trusted-security-context, Gateway-only, and internal-service-authentication components exist. | T002 confirms the Gateway boundary and leaves preview-specific compatibility work to T052. |
| Identity | Registration, JWT issuer, and scaffold controllers exist; no complete business eligibility-read controller exists. | The internal route, six response fields, statuses, authentication, correlation, retry, freshness, and error behavior are approved; use named doubles until implementation verification completes. |
| Market Data | `StockController` and stock-master/import components exist; no complete internal eligibility-read controller exists. | The internal route, six response fields, boolean values, freshness, authentication, correlation, retry, and error behavior are approved; use named doubles until implementation verification completes. |
| Frontend | Trading `api.js`, `state.js`, `OrderScreen.jsx`, Gateway client, and route/capability registries exist; preview-specific API/state/tests do not yet exist. | Frontend preview work remains in US4 and must use the existing Gateway boundary. |
| Test fixtures | The Trading eligibility fixture directory did not exist before setup. | T004 adds test-only, contract-faithful Identity and Market Data fixtures without production seed data. |

The repository is a Git repository and the root `.gitignore` already covers Java/Maven build output, Node dependencies/build output, logs, environment files, secrets, and IDE files. No additional ignore file is required for Phase 1.

The Identity and Market Data internal eligibility boundary is recorded in [tr-001-eligibility-boundaries.md](./contracts/tr-001-eligibility-boundaries.md). Both internal routes, response fields, values, authentication, correlation, retry, freshness, and error behavior are approved. T003 records completion of the dependency approval gate.

## Technical Context

**Language/Version**: Java 21 LTS for Trading backend; JavaScript/JSX with React 18 and Vite for the existing frontend.

**Primary Dependencies**: Spring Boot 4.x MVC, Spring Security resource-server and internal-service authentication, Bean Validation, Spring HTTP client facilities, existing Gateway/correlation/error/audit components, React Router, Redux Toolkit, Axios, and shared UX-state components.

**Storage**: No new storage. The read-only preview path must not write the existing `trading` schema, create an order, emit an outbox event, or add a cache entry.

**Testing**: Maven/JUnit/Spring Security/REST-assured-compatible backend tests; contract-faithful dependency doubles; Vitest frontend unit, integration, contract, accessibility, and responsive tests; existing smoke and regression suites.

**Target Platform**: Independently deployable Trading Service behind API Gateway, with synchronous authenticated internal REST calls to Identity and Market Data; existing React frontend uses Gateway only.

**Project Type**: Full-stack vertical slice in a domain-oriented microservice monorepo: Spring MVC backend, Gateway integration, and bounded React order-preview UX.

**Performance Goals**: No new story-specific SLO is approved. Keep dependency calls bounded by configured connect/read timeouts and at most one retry for retryable read transport failures; do not retry validation, business rejection, malformed contracts, or mutations.

**Constraints**: Gateway is the only public entry point; Trading independently validates user authentication and internal caller identity; Identity owns account/KYC/trading eligibility; Market Data owns stock master/tradability; `stockId` is canonical; all cross-service IDs are logical; dependency failures fail closed; no sensitive data is logged; no frontend business-rule duplication; all backend environments target Java 21 LTS.

**Scale/Scope**: One preview request evaluates one authenticated subject and one canonical stock. The implementation is limited to the Trading eligibility/preview boundary, its typed dependency adapters and fixtures, the Gateway route compatibility check, and the existing Trading order-entry UI/handoff evidence. No dependent-service schema or business implementation is included.

## Post-Analysis Conformance Decisions

The following decisions are binding for the remaining implementation and verification work:

- The Identity and Market Data adapters must decode the approved wire fields only. `reasonCode` and `evaluatedAtUtc` may exist as optional internal metadata only when an owning contract explicitly supplies them; their absence must not make the approved minimum response malformed.
- Market Data freshness accepts both `LIVE` and `DELAYED` for an otherwise eligible stock. `STALE` and `UNAVAILABLE` fail closed as retryable dependency unavailability. This rule must be shared by the decision model, adapter, fixtures, and tests.
- Dependency failure classification and bounded retry behavior must have one shared policy. Transport timeout/connection/unavailable failures may receive at most one read retry; business rejections, malformed contracts, stale/contradictory decisions, and mutations must not be retried.
- Adapter contract tests must use a repository-supported in-memory HTTP test mechanism or an explicitly documented loopback prerequisite. Tests must verify path, headers, correlation, approved minimum fields, freshness values, and safe failure mapping.
- Gateway route compatibility and correlation propagation require explicit evidence in T052, even if the existing generic Trading route is ultimately sufficient.
- The implementation must emit the approved safe preview outcome counters and structured diagnostics for decision category, dependency outcome, duration, retry count, and final result. No raw dependency payload or secret may be recorded.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- [x] Specification and task traceability is complete: TR-US-001, the clarified spec, this plan, design artifacts, and downstream tasks share the feature directory.
- [x] Service and schema ownership are explicit: Trading owns preview orchestration; Identity owns identity/KYC/eligibility; Market Data owns stock/tradability; no cross-schema access or writes occur.
- [x] Gateway routing, boundary authentication, secret handling, and audit/redaction impact are addressed.
- [x] Financial idempotency and mutation safety are addressed by keeping this operation read-only and forbidding automatic mutation replay; OR-002 idempotency remains out of scope.
- [x] Migration, rollback, observability, compatibility, integration, security, accessibility, and failure evidence are identified.
- [x] Backend-affecting work targets Java 21 LTS across the service, build, and supported deployment environments.

No constitution violations or exceptions are identified. The dependency contract approval gate is recorded as complete; contract-faithful doubles may still be used in Sprint 1 while implementation verification proceeds.

## Phase 0: Research and Decisions

Research decisions are recorded in [research.md](./research.md). The important conclusions are:

1. Keep OR-001 as the only public Trading preview route and add the gate inside the Trading application service boundary.
2. Use typed, blocking request/response adapters for Identity and Market Data with service authentication, correlation propagation, bounded timeouts, and fail-closed mapping.
3. Treat the existing public `GET /api/v1/identity/me` DTO fields `userId`, `role`, `accountStatus`, `kycStatus`, `tradingEligible`, and `reviewRequired` as the approved logical Identity eligibility shape, and use the approved internal service-to-service route for Trading-to-Identity traffic without changing the public route.
4. Define a minimal read-only Market Data eligibility adapter around canonical `stockId` and the approved six-field response. Do not read Market Data PostgreSQL or Redis directly. Contract-faithful mocks remain valid for isolated implementation and tests.
5. Add no persistence model or migration. Preview processing must remain outside order-submit persistence and Portfolio reservation orchestration.
6. Extend the current Trading frontend order screen/API/state to consume the preview route and normalize server outcomes through the existing UX-state components.

## Phase 1: Design

### Backend flow

1. Validate the public OR-001 request DTO and reject unknown fields before dependency calls.
2. Resolve the authenticated subject from the verified security context; reject missing/invalid authentication and disregard body identity fields.
3. Call the Identity eligibility adapter with the logical subject ID and correlation context.
4. Map a negative Identity decision to `TRADING_ACCOUNT_INELIGIBLE` without calling Market Data.
5. Map an unavailable, malformed, stale, contradictory, or untrusted Identity response to `ELIGIBILITY_DEPENDENCY_UNAVAILABLE`.
6. Call the Market Data stock-eligibility adapter only after Identity approval.
7. Map missing/inactive/unsupported/non-tradable stock decisions to the approved stock business error; map an untrusted dependency result to retryable `503`.
8. Invoke the approved side-effect-free OR-001 preview policy with the authoritative eligibility context. TR-US-001 owns the gate and orchestration boundary, not OR-001 calculations; when that policy is unavailable, isolated tests use a contract-faithful double and production must wait for the approved dependency.
9. Keep the guard as a service-level policy/port so OR-002 can reuse it later without coupling it to a controller or persistence transaction.

### Adapter and authentication design

- `IdentityEligibilityClient` and `MarketStockEligibilityClient` expose typed ports to the Trading application service.
- HTTP adapters use the approved internal service token header and caller allowlist. Tokens and credentials come only from runtime configuration.
- Every downstream request receives the original `X-Correlation-Id`; dependency payloads are never copied into logs or public errors.
- Status/transport/contract decoding and retry classification are centralized so business rejection cannot be confused with dependency unavailability. The Phase 5 classifier/retry tasks complete this shared policy for all adapters.
- Wire decoders remain compatible with the approved minimum response shapes and do not require fields absent from the feature-local contract.
- The minimal internal endpoint shapes are documented in [contracts/tr-001-eligibility-boundaries.md](./contracts/tr-001-eligibility-boundaries.md). If dependent owners expose equivalent paths, only the adapter configuration/mapping changes; the public Trading contract does not.

### Frontend design

- Add a preview operation to `frontend/src/features/trading/api.js` using the Gateway route and existing Axios error normalization.
- Extend the Trading state model with a read-only preview lifecycle distinct from submit mutation state.
- Update `OrderScreen.jsx` to render loading, validation, denied, unavailable, failure, and approved-preview states using existing `AsyncState`, `FormError`, `FocusManager`, `StatusAnnouncement`, and `StateMessage` patterns.
- Keep `submitOrder` and its idempotency behavior unchanged; a preview retry must not call it.
- Add route/contract fixture coverage without creating a new public browser route.

### Data and migration design

[data-model.md](./data-model.md) defines transient request, subject, dependency decision, guard decision, and UI state representations. No entity, table, index, migration, seed, or durable cache is added.

### Quickstart and evidence design

[quickstart.md](./quickstart.md) defines local prerequisites, contract-faithful mock scenarios, backend/frontend commands, expected outcomes, correlation checks, and no-side-effect evidence.

## Project Structure

### Documentation (this feature)

```text
specs/003-tr-us-001-order-entry-eligibility/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── tr-001-eligibility-boundaries.md
├── checklists/
│   └── requirements.md
└── tasks.md              # Created by /speckit-tasks; not created by this plan
```

### Source Code (repository root)

```text
services/trading-service/
├── src/main/java/com/stockastic/com/stockastic/marketdata/
│   ├── controller/                         # OR-001 preview adapter; existing submit remains separate
│   ├── dto/request/                         # canonical preview request DTO
│   ├── dto/response/                        # preview and shared safe error DTOs
│   ├── eligibility/                         # guard, decision types, and policy service
│   ├── integration/identity/                # Identity port, DTO, HTTP adapter, failure mapping
│   ├── integration/marketdata/              # Market Data port, DTO, HTTP adapter, failure mapping
│   ├── exception/                           # central safe error mapping extensions
│   ├── config/                              # dependency endpoints, timeouts, internal auth settings
│   └── service/impl/                        # preview orchestration; no persistence side effects
└── src/test/java/com/stockastic/com/stockastic/marketdata/
    ├── controller/                         # OR-001 request/response/error tests
    ├── eligibility/                        # decision matrix and precedence tests
    ├── integration/identity/               # Identity contract and failure tests
    ├── integration/marketdata/             # Market Data contract and failure tests
    ├── security/                            # Gateway/auth/authority/non-disclosure tests
    └── contract/                            # internal client and public contract fixtures

frontend/src/features/trading/
├── OrderScreen.jsx                          # preview UX states; submit remains explicit
├── api.js                                    # Gateway preview client
└── state.js                                  # preview state separate from submit mutation

frontend/tests/
├── contract/                                # OR-001 and error compatibility
├── integration/                             # Gateway preview flow and no replay
├── accessibility/                           # focus, announcements, keyboard, non-color cues
└── responsive/                              # 320px/200% zoom and primary action reachability
```

**Structure Decision**: Extend the current Trading scaffold with a service-layer eligibility policy and typed dependency adapters. Keep persistence out of this slice, keep DTOs distinct from entities, and keep frontend state presentation-only. Do not add a dependent-service schema migration or a second public route.

## Implementation Sequence

1. Use the approved Identity/Market Data routes, values, authentication, correlation, timeout, retry, freshness, and error behavior recorded in the feature-local contract. T003 has closed the dependency approval gate.
2. Confirm the approved OR-001 preview input/output contract and add/adjust typed request and response DTOs without changing OR-002 submit semantics. Use a contract-faithful preview-policy double when the OR-001 policy is not yet available.
3. Implement the subject resolver and dependency client ports/adapters with the approved correlation, internal authentication, timeout, retry, freshness, and response validation behavior.
4. Implement the eligibility decision policy and error mapping, including Identity-first ordering and fail-closed behavior.
5. Integrate the policy into OR-001 preview while proving no order/persistence/Portfolio/outbox side effect.
6. Add backend unit, contract, integration, security, failure, and regression tests.
7. Complete the shared dependency failure classifier, bounded read-retry policy, and safe outcome metrics/diagnostics.
8. Complete Gateway route compatibility and correlation evidence, including direct-service rejection.
9. Add frontend preview API/state and accessible UX states using Gateway only.
10. Add frontend contract, integration, accessibility, responsive, and no-automatic-replay tests.
11. Update Trading README/handoff/contract references and the quickstart evidence.
12. Run the analyze gate and resolve all traceability or contract drift before implementation completion.

## Rollback and Recovery

- Roll back by redeploying the previous compatible Trading artifact; no database rollback is required.
- Configuration for new dependency clients must be optional or disabled in the local scaffold profile so existing local health/startup behavior remains available.
- A dependency outage returns retryable `503`; it does not create a durable recovery record or trigger a mutation.
- If a dependency contract changes incompatibly, disable the adapter integration or redeploy the previous artifact while preserving the public OR-001 compatibility version.

## Complexity Tracking

> No Constitution violations identified; no complexity exception is required.

| Violation | Why Needed | Simpler Alternative Rejected Because |
|---|---|---|
| N/A | N/A | N/A |
