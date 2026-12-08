# Implementation Plan: MD-US-002 — Active Stock Discovery

**Branch**: `004-md-us-002-stock-discovery` | **Date**: 2026-09-23 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/004-md-us-002-stock-discovery/spec.md`

## Summary

Extend the existing Market Data stock-master read capability and frontend market discovery surface to support approved search, exchange/market/sector filtering, allow-listed sorting, deterministic tie-breaking, and bounded 1-based pagination. The capability remains public, Gateway-routed, read-only, and backed by the existing Market Data-owned stock master.

The feature does not add stock selection, detail navigation, quote/history/indicator reads, charts, graphs, provider calls, Redis use, events, WebSockets, or mutations. Exact page defaults, page-size maximum, sort allow-list, and final property naming are consumed from the approved shared contract/configuration; no local substitute values are invented.

## Technical Context

**Language/Version**: Java 21 LTS for Market Data; JavaScript/JSX with the existing React 18 frontend

**Primary Dependencies**: Spring Boot 4.x, Spring MVC, Spring Data JPA, Jakarta Validation, Flyway, existing Gateway client, React Router, shared UI/feedback components, Vitest, JUnit, Spring test support, REST-assured

**Storage**: Existing Market Data-owned PostgreSQL `market_data.stock_master`; no new durable entity expected. A new owner-local migration is allowed only if query evidence proves an existing index is insufficient.

**Testing**: Market Data unit, repository/integration, Gateway contract, security/error, and migration checks; frontend unit/contract/accessibility checks; existing Maven and frontend npm scripts

**Target Platform**: Existing Stockastic API Gateway, Market Data service, PostgreSQL profile, and responsive web frontend

**Project Type**: Multi-service web platform with a public Gateway API and domain-owned frontend feature

**Performance Goals**: At least 95% of valid discovery requests complete with a bounded result or empty result within 1 second through the approved Gateway path under representative catalogue tests; no unbounded collection retrieval

**Constraints**: Public Gateway-only read; active supported stocks only; safe normalized search; approved filter values; allow-listed sort; stable stock-ID tie-breaker; 1-based bounded pagination; safe error envelope and correlation IDs; WCAG 2.1 AA behavior; no detail, chart, graph, quote, mutation, provider, Redis, event, or WebSocket scope

**Scale/Scope**: Initial approved catalogue of approximately 200 supported records; one Market Data endpoint and one market discovery screen; local screen query/filter/sort/page state; existing service and frontend test suites

## Research Decisions

Research findings are recorded in [research.md](research.md). Key decisions:

- Use canonical `GET /api/v1/market/stocks`; do not add `/search`.
- Keep the browser boundary at the API Gateway and retain the approved public-read policy.
- Query the existing Market Data stock master only; Redis and provider access are unnecessary.
- Use a bounded projection/page query and map to the approved response; never expose the persistence entity.
- Treat `marketCap` and `priceRange` as unsupported because the approved stock master has no such fields; reject them rather than silently ignoring them.
- Keep exact shared-contract page defaults, maximum page size, sort values, and final property names as contract/configuration inputs.
- Evaluate existing database indexes with representative query plans before adding a migration.
- Reuse the existing frontend Gateway client, `market.stocks` capability, shared feedback, data table, pagination, and Stockastic design system.

## Constitution Check

*GATE: Must pass before Phase 0 research and after Phase 1 design.*

- [x] Specification-first traceability is complete across spec, research, data model, contract, quickstart, and future tasks.
- [x] Market Data alone reads its `stock_master`; no cross-schema access or Gateway business data is introduced.
- [x] The public read remains Gateway-routed; service security and safe error handling remain active; no secrets or private data are added.
- [x] The feature-local contract records route, query names, response envelope, error behavior, correlation, and compatibility expectations.
- [x] No financial mutation, reservation, ledger, order, retry, or idempotency behavior is introduced.
- [x] Bounded reads, unavailable handling, correlation IDs, safe diagnostics, and no unbounded retries are specified.
- [x] Loading, success, empty, validation, denied, unavailable, failure, keyboard, focus, semantic, responsive, and non-color requirements are planned.
- [x] Backend work remains Java 21 LTS compatible.
- [x] Migration creation is conditional on evidence and cannot modify an applied migration.

No constitution violations identified. This is a read-only extension of existing boundaries.

## Project Structure

### Documentation

```text
specs/004-md-us-002-stock-discovery/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── market-stock-discovery-v1.md
└── checklists/requirements.md
```

### Backend source and tests

```text
services/market-data-service/
├── src/main/java/com/stockastic/marketdata/
│   ├── controller/StockController.java
│   ├── dto/request/StockDiscoveryRequest.java
│   ├── dto/response/StockDiscoveryResponse.java
│   ├── dto/response/StockResponse.java
│   ├── exception/GlobalExceptionHandler.java
│   ├── mapper/StockMapper.java
│   ├── repository/StockRepository.java
│   ├── service/StockService.java
│   └── service/impl/StockServiceImpl.java
├── src/main/resources/db/migration/
│   └── V5__...sql                         # only if query evidence requires it
└── src/test/java/com/stockastic/marketdata/
    ├── StockServiceTest.java
    ├── contract/StockDiscoveryContractTest.java
    ├── repository/StockDiscoveryRepositoryIntegrationTest.java
    └── integration/StockDiscoveryIntegrationTest.java
```

### Frontend source and tests

```text
frontend/src/features/market/
├── api.js
├── state.js
├── publicRoutes.jsx
├── components/
│   └── StockDiscoveryControls.jsx        # only if shared controls do not suffice
└── screens/DiscoveryScreen.jsx

frontend/src/api/capabilityRegistry.js
frontend/tests/
├── unit/features/market/
└── contract/
```

**Structure Decision**: Extend the existing Market Data service and `features/market` feature. Keep business/query rules in the backend service, persistence access in the repository, transport mapping in DTOs/mappers, and transient search state in the discovery screen/feature state. Reuse shared components before creating a domain-specific component.

## Phase 0: Research and decisions

1. Verify the approved v1 route, public-read policy, query names, pagination convention, response envelope, safe errors, and correlation behavior against the Market Data, consolidated API, Gateway, and frontend contracts.
2. Inspect MD-US-001's stock master, constraints, seed catalogue, JPA mapping, and current indexes.
3. Inspect existing frontend capability, Gateway client, discovery route, state, shared feedback, data-table, pagination, design-token, and accessibility conventions.
4. Resolve feature-level choices in research.md: public access, normalization, unsupported filters, bounded page query, deterministic ordering, migration gate, and contract/configuration ownership of exact limit values.

## Phase 1: Design and contracts

1. Define logical request, active-stock result, page metadata, and request-state entities in data-model.md.
2. Define the feature-local public contract in `contracts/market-stock-discovery-v1.md`, including request parameters, supported/unsupported filters, response fields, empty results, validation, denied, rate-limit, unavailable, unexpected failure, and correlation behavior.
3. Define runnable backend, Gateway, frontend, and accessibility verification in quickstart.md.
4. Re-evaluate the constitution after the artifacts are written.

## Implementation Design

### Backend

- Extend `StockController` with the canonical collection GET while preserving the existing identifier lookup route.
- Introduce explicit request/response DTOs for discovery. Validate syntax and positive numeric boundaries at the request boundary; validate approved values and contract limits in the service layer.
- Add a service operation that trims and safely normalizes search, enforces `ACTIVE`, applies approved filters, translates an allow-listed sort to controlled ordering, adds stable stock-ID tie-breaking, and delegates a bounded page query.
- Keep repositories persistence-focused. Prefer a typed specification or approved projection/page query over unbounded lists; never concatenate client sort/filter values into query text.
- Map projections to approved discovery fields. Keep provider instrument code and lifecycle timestamps out of the public response.
- Reuse the central safe error handler and correlation filter. Add stable discovery validation codes/messages only if current constants do not already cover them.
- Inspect query plans against the representative catalogue. Add only an owner-local migration with a justified index if the existing schema cannot support the bounded pattern.

### Frontend

- Keep the existing public market discovery route and replace fixture-only behavior with a Gateway-backed adapter that serializes only approved query keys.
- Keep query, filter, sort, page, page-size, loading, and request error state local; reset page to the first page when search/filter/sort changes.
- Render only discovery fields returned by the contract. Do not render prices, market cap, freshness, charts, graphs, selection affordances, or detail links.
- Reuse `AsyncState`, `EmptyState`, `ErrorState`, `DataTable`, pagination primitives, semantic controls, status announcements, and existing design tokens/assets.
- Ensure keyboard operation, visible focus, field associations, responsive behavior at 320 CSS pixels and 200% zoom, and non-color state cues.
- Preserve Gateway-only requests and safe error normalization; do not add direct service URLs or persistent domain-result state.

### Verification

- Backend unit tests cover normalization, active-only behavior, filter and sort allow-lists, deterministic ordering, page bounds, empty pages, DTO mapping, and safe failures.
- Repository/integration tests cover actual filtered pages, no unbounded retrieval, active/inactive fixtures, boundaries, and migration/index evidence.
- Contract tests cover the canonical route, request names, public access, response envelope, fields, empty page, validation errors, and correlation ID.
- Frontend tests cover query serialization, page reset, response mapping, all required states, no direct service call, unsupported-field exclusion, keyboard semantics, and responsive/accessibility behavior.
- Gateway integration evidence proves browser traffic reaches the Gateway and existing Market Data routes remain compatible.

## Agent Context Update

Update the managed Spec Kit reference in `AGENTS.md` to `specs/004-md-us-002-stock-discovery/plan.md`.

## Complexity Tracking

No constitution violations or unjustified complexity. The plan extends existing layers and shared UI primitives, keeps one domain owner, and makes migration creation conditional on evidence rather than adding speculative schema work.

## Post-Design Constitution Check

- [x] Design artifacts preserve the approved Gateway/public-read boundary.
- [x] No new service, broker, provider call, cache dependency, event, WebSocket, mutation, or cross-schema access is introduced.
- [x] Stock-master remains Market Data-owned and durable in PostgreSQL.
- [x] Contract, error, correlation, accessibility, and safe-failure evidence are included.
- [x] Any schema change remains conditional, versioned, owner-local, and query-evidence-based.
