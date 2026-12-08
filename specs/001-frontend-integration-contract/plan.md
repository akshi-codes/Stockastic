# Implementation Plan: Shared Frontend Integration and UX Normalization Contract

**Branch**: `001-frontend-integration-contract` | **Date**: 2026-08-24 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-frontend-integration-contract/spec.md`

**Note**: This template is filled in by the `/speckit-plan` command. See `.specify/templates/plan-template.md` for the execution workflow.

## Summary

Define the shared frontend integration contract that accepts the four domain demos,
consolidates them behind one Gateway-only React application, and standardizes routes,
session handling, state ownership, UX states, design tokens, responsive behavior,
accessibility, and review evidence. The implementation will establish frontend-owned
contract/configuration and shared UI foundations only; domain business rules and
service-owned data remain outside this feature.

## Technical Context

-->

**Language/Version**: JavaScript with JSX; React 18; Vite

**Primary Dependencies**: React Router; Redux Toolkit with redux-persist; Axios with
centralized request/error handling; Tailwind CSS; shadcn/ui-style components;
Radix UI primitives; Lucide React; native browser WebSocket; Recharts/Chart.js where
the handoff contracts require charts

**Storage**: No frontend business storage. Persist only non-sensitive session status
and user preferences according to the clarified contract; keep domain data, request
metadata, form drafts, and caches in memory. Durable data remains service-owned.

**Testing**: ESLint; unit and integration tests; Gateway contract tests; accessibility
checks; responsive/manual evidence; end-to-end tests for route, session, UX-state,
and privacy flows

**Target Platform**: Responsive browser SPA supporting current major desktop Chrome,
Edge, Firefox, and Safari versions; 320 CSS pixel mobile-width and 200% zoom
acceptance targets

**Project Type**: Frontend web application plus integration and UX contract artifacts

**Performance Goals**: Preserve usable loading and retry states without misleading
values; keep primary actions reachable during asynchronous work. Detailed latency,
throughput, and availability targets are deferred to the application performance
baseline and service contracts.

**Constraints**: API Gateway is the only public HTTP/display WebSocket entry point;
domain-prefixed `/api/v1` paths are canonical; session and refresh credentials use
HttpOnly, Secure, SameSite cookies; no direct service/database access; no sensitive
client persistence; WCAG 2.1 AA core-flow target; no business rules in UI.

**Scale/Scope**: Four service-demo handoffs and four domain lanes: Identity, Market
Data, Trading, and Portfolio. Initial scope is the shared shell, route registry,
Gateway mapping, state boundaries, UX-state primitives, design tokens, responsive and
accessibility contract, and evidence guide.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- [x] Specification and task traceability is complete: FE-SPEC-001, clarification
  decisions, this plan, and downstream tasks share the feature directory.
- [x] Service/schema ownership and cross-service contracts are explicit: the frontend
  owns no business schema and consumes Identity, Market Data, Trading, and Portfolio
  contracts through the Gateway.
- [x] Gateway routing, boundary authentication, secret handling, and audit impact are
  addressed: domain-prefixed `/api/v1` routes, cookie sessions, no sensitive client
  persistence, and correlation/error evidence are required. The frontend creates no
  audit records; Identity, Trading, and Portfolio remain responsible for service-owned
  audit events, while frontend evidence verifies correlation, redaction, and safe
  authoritative outcomes.
- [x] Financial idempotency, retry/recovery, migration, and rollback behavior are
  covered at the frontend boundary: no automatic replay of non-idempotent mutations,
  authoritative results, safe retries, and temporary demo-alias removal criteria.
- [x] Observability, accessibility, compatibility, and integration evidence are
  identified: safe diagnostics, correlation data, WCAG 2.1 AA, responsive checks,
  contract compatibility, and handoff evidence are part of the design.

## Project Structure

### Documentation (this feature)

```text
specs/[###-feature]/
├── plan.md              # This file (/speckit-plan command output)
├── research.md          # Phase 0 output (/speckit-plan command)
├── data-model.md        # Phase 1 output (/speckit-plan command)
├── quickstart.md        # Phase 1 output (/speckit-plan command)
├── contracts/           # Phase 1 output (/speckit-plan command)
└── tasks.md             # Phase 2 output (/speckit-tasks command - NOT created by /speckit-plan)
```

### Source Code (repository root)
-->

```text
frontend/
├── src/
│   ├── app/                 # application shell, providers, route bootstrap
│   ├── routes/              # canonical route registry and access metadata
│   ├── store/               # Redux slices, persistence allowlist, selectors
│   ├── api/                 # Gateway client, version map, errors, correlation
│   ├── components/          # shared state, form, feedback, and layout primitives
│   ├── design/              # shared tokens and responsive foundations
│   └── features/            # identity, market, trading, and portfolio screens
└── tests/
    ├── unit/
    ├── integration/
    ├── contract/
    ├── accessibility/
    ├── responsive/
    └── e2e/
```

**Structure Decision**: Use the existing `frontend/` application boundary and add a
shared `src` foundation before domain feature modules. Route ownership, Gateway
capability mapping, and state policy are centralized under `routes/`, `api/`, and
`store/`; visual and UX policy is centralized under `components/` and `design/`.
Each domain feature consumes those shared contracts and remains responsible only for
its presentation and request orchestration. The frontend foundation and approved
cross-service contract package now exist in the repository; service-owned code remains
outside the scope of this feature.

## Complexity Tracking

> **Fill ONLY if Constitution Check has violations that must be justified**

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| N/A | No constitution violations identified. | N/A |
