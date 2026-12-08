<!--
Sync Impact Report
- Version change: 1.0.0 -> 1.0.1
- Modified principles: none; Architecture and Security Constraints technology
  baseline updated from Java 25 to Java 21 LTS
- Added sections: none
- Removed sections: none
- Templates requiring updates:
  - [x] .specify/templates/plan-template.md (backend Java 21 LTS compatibility gate added)
  - [x] .specify/templates/spec-template.md (no update required; mandatory sections remain compatible)
  - [x] .specify/templates/tasks-template.md (no update required; task categories remain compatible)
  - [x] .specify/templates/commands/*.md (no command directory is present)
- Runtime guidance requiring updates:
  - [x] docs/requirements/PROJECT-REQUIREMENTS.md
  - [x] docs/backend/backend-guidance.md
- Follow-up TODOs: none
-->

# Stockastic Constitution

## Core Principles

### I. Specification-First, Traceable Delivery

Every significant behavior change MUST begin with an approved feature specification,
clarifications where needed, an implementation plan, and dependency-ordered tasks.
The specification, contracts, migrations, tests, and implementation MUST remain
traceable to the same feature or work item. Code MUST NOT become the sole source of
truth for a behavior decision. The required workflow is constitution -> specify ->
clarify -> plan -> checklist -> tasks -> analyze -> implement -> converge.

This keeps product intent reviewable before implementation and makes delivery evidence
repeatable across the eight deployable applications.

### II. Service and Data Ownership

Each domain service MUST own its schema, migrations, business records, and business
rules. A service MUST NOT write another service's schema, create substitute tables for
another service, or rely on cross-schema foreign keys. Cross-service references MUST be
logical identifiers exchanged through approved APIs or durable contracts.

The API Gateway and Eureka registry MUST NOT own business data. This boundary preserves
independent deployability and prevents hidden coupling between Identity, Market Data,
Trading, Portfolio, Notification, and Market AI.

### III. Secure Boundaries and Least Exposure

The API Gateway MUST be the only public HTTP and WebSocket entry point. Every service
MUST authenticate and authorize user requests or internal service requests at its own
boundary. Secrets and runtime settings MUST be externalized and MUST NOT be committed
to source control or build artifacts.

KYC files, credentials, refresh tokens, OTPs, and bank details MUST remain private,
redacted, masked, or otherwise protected in storage, transport, logs, and diagnostics.
Authentication, sensitive operations, uploads, and administrative actions MUST include
appropriate validation, throttling, authorization, and audit evidence.

### IV. Financial Correctness and Idempotent Workflows

Orders, reservations, wallet movements, holdings, ledger entries, settlements,
automation, and notification delivery MUST be designed for retries, duplicate
requests, concurrency, and restart recovery. Repeating an approved operation MUST NOT
create an additional financial outcome. Reservation, commit, release, reconciliation,
and settlement contracts MUST define ownership, authorization, failure behavior, and
idempotency.

Durable asynchronous delivery MUST use producer-owned outboxes and consumer inboxes or
an equivalent replayable mechanism with bounded retries and observable failures.

### V. Versioned Contracts and Observable Integration

Public APIs, internal APIs, events, DTOs, and schemas MUST have explicit ownership,
versioning, compatibility expectations, validation, error behavior, and correlation
data. Breaking changes MUST use a documented migration or replacement path.

Core services and workers MUST expose structured logs, correlation and trace identifiers,
health/readiness information, metrics, and safe failure states. Stateful services MUST
write a uniform append-only audit record containing actor, action, target, timestamp,
outcome, correlation data, and schema version without sensitive payloads.

### VI. Evidence-Based Quality and Inclusive UX

Business logic MUST remain outside controllers and UI components and MUST be covered by
appropriate unit, integration, security, contract, concurrency, and end-to-end tests.
Changes affecting service boundaries, shared schemas, financial invariants, security,
or real-time behavior MUST include integration or contract evidence.

The React application and service demonstration UIs MUST provide loading, success,
empty, validation, denied, unavailable, and failure states. Core flows MUST target
WCAG 2.1 AA: keyboard operation, visible focus, semantic controls, associated form
errors, and non-color status cues are required. Service demos MUST use Gateway routes
and approved contracts and MUST never access a database directly.

## Architecture and Security Constraints

Stockastic MUST use independently deployable, domain-oriented services with React 18
and Vite at the frontend, Spring Boot 4.x and Java 21 LTS at the backend, PostgreSQL
service-owned schemas, Spring Cloud Gateway, Eureka, and externalized configuration.
All backend services, build pipelines, and supported deployment environments MUST target
Java 21 LTS. Documented compatibility exceptions require explicit approval.

Java 21 LTS provides a stable long-term-support baseline with broad ecosystem and
deployment compatibility. Java 25 may be reconsidered only through a future approved
architecture decision.

The initial release MUST preserve the defined Identity, Market Data, Trading,
Portfolio, Notification, and read-only Market AI boundaries. Market AI MUST remain
read-only and MUST use approved market-context contracts. External market data MUST be
treated as display or simulation data unless its contract explicitly authorizes
production trading use.

## Development Workflow and Quality Gates

All feature work MUST have an approved specification package before coding begins.
Plans MUST include a Constitution Check and identify schema ownership, contracts,
security, audit, migration, observability, testing, and rollback impacts. Tasks MUST
be independently checkable and grouped by user story or bounded cross-cutting work.

Before merge, the change MUST have passing applicable tests and review evidence for API
or event compatibility, migration impact, authorization, audit behavior, secret
handling, accessibility for UI changes, and rollback or recovery behavior. The
read-only `analyze` gate MUST pass, or any violation MUST be documented and approved
in the plan's Complexity Tracking section.

Every service demonstration MUST have a documented local run command, use the same
versioned contracts as the main application, show primary and failure states, and
include a handoff note. The main frontend consolidation may begin only after the
service demonstrations and handoff notes pass shared review.

## Governance

This constitution is the highest-level project governance document for engineering
decisions. When another practice conflicts with it, the conflict MUST be resolved in
favor of this constitution or recorded as an approved exception before implementation.

Amendments MUST be proposed in a reviewed change, state the affected principles, explain
the compatibility and migration impact, and update dependent templates and guidance in
the same change. The amendment MUST include an updated version, last-amended date, and
sync impact report. The original ratification date MUST remain unchanged.

Versioning follows semantic governance versioning: MAJOR for incompatible removals or
redefinitions, MINOR for new or materially expanded principles or sections, and PATCH
for clarifications and non-semantic corrections. Every specification plan MUST check
the constitution, and reviewers MUST verify compliance evidence before approval.

Exceptions MUST be time-bounded, name an owner, describe the risk and compensating
controls, and include a removal or review date. The project MUST periodically review
the constitution against the requirements document, architecture, contracts, release
gates, and observed operational risks.

**Version**: 1.0.1 | **Ratified**: 2026-08-24 | **Last Amended**: 2026-09-01
