# Stockastic — Development-Ready User Story Backlog

**Baseline:** `PROJECT-REQUIREMENTS(1).md` v1.3 (approved, 2026-08-13)  
**Backlog source:** `User_Story_Tracker.xlsx` (Backlog rows 9–124; 25 epic groupings)  
**Purpose:** Convert the workbook’s draft/template story sheets into one consistent implementation baseline. The Excel file remains the scheduling/status tracker; this document is the functional and technical refinement reference.

**Coverage:** 116 backlog items. Each item below preserves source ID, sprint, owner, service, dependencies, priority and points, then adds a testable story, acceptance criteria and execution tasks.

## 1. Decisions and policy register

| ID | Source inconsistency or unresolved policy | Development-safe resolution |
| --- | --- | --- |
| D-01 | PRD 13.1 requires Notification WebSocket delivery in the first release, but `FUT-NOTIF-001/002` and `ID-US-017` are in Future cycle. | Product/architecture must either move these into a release sprint or amend PRD 13.1 and acceptance measures 18. Until then, end-to-end notification acceptance is blocked; producer outboxes may still be built. |
| D-02 | PRD 13.1 requires the AI assistant in the first release, but `FUT-AI-001/002` are in Future cycle. | Move both stories into the release plan or formally amend the PRD. AI cannot be claimed as first-release complete while these remain future work. |
| D-03 | `FE-SPEC-002` has `NA` epic/dependencies and no dedicated item sheet, while its title overlaps later demo and integration UI stories. | Treat it only as the Sprint-0 screen/workflow and ownership definition under EP03; actual code belongs to demo stories and `FE-US-000/001/002/003`. |
| D-04 | `MD-US-015` cites KYC approve/reject stories as admin authorization dependencies. | Use the common admin role contract from `PLAT-007`/Identity authentication; KYC decision stories do not define general admin authorization. |
| D-05 | Settlement is described as configurable T+1 or 24-hour and wallet funding/OTP provider details are not fixed. | Externalize the settlement mode; initial wallet funding/withdrawal is simulation-only per PRD 13.2. Define OTP expiry/attempt/channel values before `PF-US-014` enters development. |
| D-06 | PRD allows PARTIALLY_FILLED only if partial fills are enabled, but no enabling story exists. | Initial-release baseline uses full fills only. Add a separately approved epic before emitting or implementing partial fills. |
| D-07 | `PLAT-001` says eight Spring applications, and PRD 17.4 identifies the exact eight. | The deployables are Gateway, Eureka, Identity, Market Data, Trading, Portfolio, Notification and Market AI; React is a separate client, not a ninth Spring application. |
| D-08 (resolved) | The PRD real-time baseline and the current Market Data scaffold required an explicit framework choice before native stream implementation. | Spring MVC with native WebSocket support is approved for Market Data browser display and authenticated Trading execution streams. Trading-to-Market Data transport is an authenticated internal WebSocket. Bounded executors/connection limits, shared provider subscriptions, stale-feed detection, and reconnect/backoff handling are required. |
| D-09 | The approved Market Data flow defers stock-master administration while the backlog previously treated it as an implementation story. | Reserve `/api/v1/admin/market/stocks/**` under Market Data ownership with Identity administrator authorization and Market Data audit logging; keep endpoint implementation deferred. |

## 2. Non-negotiable consistency rules

1. **Data ownership:** Identity writes `identity`; Market Data writes `market_data`; Trading writes `trading`; Portfolio writes `portfolio`; Notification writes `notification_delivery`; Market AI owns no write schema. No service writes another service’s tables.
2. **Trading versus Portfolio:** Trading owns orders and orchestration. Portfolio exclusively owns wallet balances, fund/share reservations, holdings, P&L, ledger and settlement. `PF-US-002/003` implement reservation operations; `TR-US-006/007` call them and manage order state.
3. **Durable delivery:** Use producer-owned PostgreSQL transactional outbox plus authenticated internal REST and consumer inbox idempotency. Kafka, RabbitMQ and a separate rules engine are out of initial scope. Redis is approved for rebuildable Market Data cache/coordination storage only and is not durable event delivery.
4. **Real-time boundaries:** Provider feed → Market Data ingestion; Market Data → browser native price WebSocket; Market Data → authenticated Trading execution stream; Notification → browser separate ticket-authenticated WebSocket. Browser WebSockets update display only and never trigger money/order mutations.
5. **One multiplexed browser price connection:** Subscribe distinct visible stock IDs over one `/api/v1/market/stream` connection; a single-stock detail view uses that same route with one stock ID. No separate single-stock route is included in v1. Unsubscribe obsolete IDs and use bounded reconnect plus polling/manual-refresh fallback.
6. **Financial correctness:** Use decimal-safe arithmetic and explicit currency precision. Available funds and available shares never go negative. Locks, commits, releases and settlement are idempotent and ledger-reconciled.
7. **KYC and account gating:** New trading requires an active, non-blocked investor with APPROVED KYC. Admin visibility never grants investor permissions.
8. **Market truth:** Missing prices are unavailable, not zero. Every displayed quote/indicator carries timestamp/freshness. Strong Buy Today is deterministic technical analysis only.
9. **Security:** Server-side authorization and ownership checks apply even when the UI hides a control. Never log passwords, tokens, OTPs, KYC documents, full bank details, secrets or unsafe AI/provider payloads.
10. **Cross-service reliability:** Money/order/automation commands require idempotency keys or equivalent stable identifiers. Timeouts are ambiguous until reconciled; do not convert a timeout into an automatic duplicate mutation.

## 3. Shared contract baseline

### REST and error behavior

- Public calls route through Gateway to exactly one owner; internal calls authenticate service identity.
- DTOs are explicit; entities are never public contracts. Validation errors are field/actionable; authentication errors do not reveal account existence.
- Standard errors include stable code, safe message, timestamp, path and correlation ID. Use distinct business-rejection, unauthorized/forbidden, conflict/idempotency, unavailable/retryable and internal categories.
- List endpoints use allow-listed filters/sorts, bounded page sizes and deterministic tie-breakers.

### Durable event envelope

Every outbox event includes `eventId`, `eventType`, `schemaVersion`, `sourceService`, `destination`, `aggregateType`, `aggregateId`, `occurredAt`, `correlationId`, safe payload, delivery status, attempt count and next-attempt/error metadata. Producers commit business state and outbox together. Consumers store/detect `eventId` before side effects.

### Common Definition of Ready

- Story outcome, in/out scope and PRD trace are agreed; every item in Section 1 affecting the story is resolved.
- Request/response/event schemas, status enums, ownership and authorization matrix are reviewed by affected service owners.
- Test data, provider/mock behavior, error codes, idempotency key and time/precision policies are defined.
- Migration/index, observability, privacy, accessibility and rollback impacts are identified.
- Dependencies are complete or a contract-faithful mock is explicitly allowed; no `NA` dependency remains unexplained.

### Common Definition of Done

- All story acceptance criteria pass with links to unit, integration, contract, security, accessibility, concurrency and smoke evidence as applicable.
- Code, configuration, migrations and API/event docs are reviewed; no cross-schema write or secret is introduced.
- Success, validation, unauthorized/forbidden, empty, dependency-failure, retry and duplicate/concurrent paths are verified.
- Structured logs, correlation, health/metrics/job outcomes and audit/redaction are verified without sensitive data.
- Deployment/rollback notes and affected runbooks are updated; QA and Product/BA acceptance is recorded.

## 4. Epic and story specifications

## 4.1 Platform Foundation and Service Contracts

### PLAT-000 — Approve the active ERD, target architecture, ownership lanes, release scope, and Jira baseline

- **Sprint / status:** Sprint 0 / Done
- **Owner(s):** All eight developers
- **Owning service:** Platform / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** Active Stockastic ERD; PROJECT-REQUIREMENTS.md; epics.md; architecture baseline
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to approve the active ERD, target architecture, ownership lanes, release scope, and Jira baseline, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The approved ERD names every aggregate/table, key relationship and owning schema, and matches the eight-deployable architecture in PRD 17.4.
2. A signed decision record fixes release inclusions/exclusions, cross-service ownership, communication patterns and team lanes without shared writes.
3. Jira/backlog IDs, dependencies and acceptance scope trace to the approved PRD; conflicts D-01–D-07 are explicitly assigned rather than hidden.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Approve the active ERD, target architecture, ownership lanes, release scope, and Jira baseline**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The approved ERD names every aggregate/table, key relationship and owning schema, and matches the eight-deployable architecture in PRD 17.4. A signed decision record fixes release inclusions/exclusions, cross-service ownership, communication patterns and team lanes without shared writes.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-001 — Scaffold React/Vite client and eight independently deployable Spring applications

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Akshay, Naveen; all service pairs
- **Owning service:** Platform / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-000; PLAT-014; SPEC-US-001
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to scaffold React/Vite client and eight independently deployable Spring applications, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. A clean build contains React/Vite plus exactly eight bootable Spring applications: Gateway, Eureka, Identity, Market Data, Trading, Portfolio, Notification and Market AI.
2. Each application has unique identity/port/config namespace, owned module boundary, health endpoint and no monolith/database fallback.
3. Shared code is limited to approved contract/utility modules and does not couple domain entities or repositories.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Scaffold React/Vite client and eight independently deployable Spring applications**; resolve every dependency before implementation.
- [ ] T2 — Platform configuration: implement environment-safe configuration and a minimal local/test setup; document defaults, health behavior and rollback/removal steps.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A clean build contains React/Vite plus exactly eight bootable Spring applications: Gateway, Eureka, Identity, Market Data, Trading, Portfolio, Notification and Market AI. Each application has unique identity/port/config namespace, owned module boundary, health endpoint and no monolith/database fallback.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-002 — Configure Eureka registry and service registration

- **Sprint / status:** Sprint 1 / Done
- **Owner(s):** Akshay, Naveen
- **Owning service:** Eureka / All backend
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-001
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to configure Eureka registry and service registration, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. All seven non-registry Spring services register under stable unique names and discover intended dependencies through Eureka.
2. Registry unavailability/readiness behavior is observable and does not cause a registration storm or false liveness failure.
3. Local multi-instance registration/deregistration and service lookup are verified without embedding host addresses in business code.

**Implementation tasks**

- [x] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Configure Eureka registry and service registration**; resolve every dependency before implementation. Evidence: `docs/planning/PLAT-002-phase-2-registration.md`.
- [x] T2 — Platform configuration: implement environment-safe configuration and a minimal local/test setup; document defaults, health behavior and rollback/removal steps.
- [x] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: All seven non-registry Spring services register under stable unique names and discover intended dependencies through Eureka. Registry unavailability/readiness behavior is observable and does not cause a registration storm or false liveness failure.
- [x] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable. Eureka discovery remains metadata-only; no business fallback was introduced.
- [x] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [x] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion. Evidence: `scripts/verify-eureka-registration.ps1`.

### PLAT-003 — Configure API Gateway routes, CORS, rate limits, JWT filter, and correlation IDs

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** API Gateway
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-001; PLAT-002
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to configure API Gateway routes, CORS, rate limits, JWT filter, and correlation IDs, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Every public route maps to one owning service, private internal routes are not exposed, and no monolith fallback exists.
2. CORS allow-list, rate limits, JWT validation/role checks and correlation generation/propagation are environment-configured and tested.
3. Gateway failures use the uniform safe error envelope and WebSocket upgrade routes preserve their required authentication model.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Configure API Gateway routes, CORS, rate limits, JWT filter, and correlation IDs**; resolve every dependency before implementation.
- [ ] T2 — Platform configuration: implement environment-safe configuration and a minimal local/test setup; document defaults, health behavior and rollback/removal steps.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Every public route maps to one owning service, private internal routes are not exposed, and no monolith fallback exists. CORS allow-list, rate limits, JWT validation/role checks and correlation generation/propagation are environment-configured and tested.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-004 — Externalize configuration and inject secrets by environment

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Akshay, Naveen; all service pairs
- **Owning service:** Platform / All
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-001
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to externalize configuration and inject secrets by environment, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Database, provider, JWT, file, CORS, rate, schedule and service-discovery settings come from validated environment/external configuration.
2. No secret appears in source, example values, images, build artifacts, logs or client bundles; missing required secrets fail startup safely.
3. Documented local/test defaults are non-production and configuration changes require no source edit.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Externalize configuration and inject secrets by environment**; resolve every dependency before implementation.
- [ ] T2 — Platform configuration: implement environment-safe configuration and a minimal local/test setup; document defaults, health behavior and rollback/removal steps.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Database, provider, JWT, file, CORS, rate, schedule and service-discovery settings come from validated environment/external configuration. No secret appears in source, example values, images, build artifacts, logs or client bundles; missing required secrets fail startup safely.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-005 — Create PostgreSQL owner schemas, migration conventions, and database configuration

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Akshay, Naveen; Aparna, Nandini; Harsha, Pallav; Chaitanya, Aishwarya
- **Owning service:** All core services
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-001; PLAT-004
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to create PostgreSQL owner schemas, migration conventions, and database configuration, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. PostgreSQL contains identity, market_data, trading, portfolio and notification_delivery schemas with separate owning migration histories/credentials as supported.
2. Each service migrates only its schema; naming, decimal/time/status conventions and migration ordering/rollback policy are documented.
3. Automated checks reject cross-schema writes and prove clean-create plus supported upgrade paths.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Create PostgreSQL owner schemas, migration conventions, and database configuration**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: PostgreSQL contains identity, market_data, trading, portfolio and notification_delivery schemas with separate owning migration histories/credentials as supported. Each service migrates only its schema; naming, decimal/time/status conventions and migration ordering/rollback policy are documented.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-006 — Standardize REST DTOs, validation, API errors, and correlation propagation

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Akshay, Harsha, Chaitanya, Aparna
- **Owning service:** Platform / All
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-001; PLAT-003
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to standardize REST DTOs, validation, API errors, and correlation propagation, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Shared conventions define DTO naming, pagination, decimal/time formats, validation and the stable error/correlation envelope without sharing domain entities.
2. Representative endpoints in each service serialize compatible success/error responses and reject unknown/forbidden server-owned fields.
3. OpenAPI and contract tests detect incompatible changes and preserve versioned public paths.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Standardize REST DTOs, validation, API errors, and correlation propagation**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Shared conventions define DTO naming, pagination, decimal/time formats, validation and the stable error/correlation envelope without sharing domain entities. Representative endpoints in each service serialize compatible success/error responses and reject unknown/forbidden server-owned fields.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-007 — Establish authentication and authorization framework at Gateway and service boundaries

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Gateway / Identity / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-003; PLAT-006
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to establish authentication and authorization framework at Gateway and service boundaries, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Gateway validates edge tokens while every service independently enforces authentication, roles and resource ownership at its boundary.
2. Internal REST uses an authenticated service identity distinguishable from end-user authority; admin role never implies investor actions.
3. Expired/revoked/forged tokens, horizontal access and direct-service bypass attempts fail in security tests.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Establish authentication and authorization framework at Gateway and service boundaries**; resolve every dependency before implementation.
- [ ] T2 — Platform configuration: implement environment-safe configuration and a minimal local/test setup; document defaults, health behavior and rollback/removal steps.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Gateway validates edge tokens while every service independently enforces authentication, roles and resource ownership at its boundary. Internal REST uses an authenticated service identity distinguishable from end-user authority; admin role never implies investor actions.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-008 — Establish React routing, Redux Toolkit, redux-persist, Axios interceptors, and protected-route shell

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Akshay, Aparna, Pallav
- **Owning service:** Frontend
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-001; PLAT-003; PLAT-006; FE-SPEC-001
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to establish React routing, Redux Toolkit, redux-persist, Axios interceptors, and protected-route shell, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. React has public/investor/admin route shells, protected navigation and Redux slices that persist only approved non-sensitive state.
2. The centralized Axios client attaches access credentials, coalesces/limits refresh attempts and clears state on unrecoverable session failure.
3. Direct URLs cannot expose protected content and unauthorized/account-status/not-found states are implemented.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Establish React routing, Redux Toolkit, redux-persist, Axios interceptors, and protected-route shell**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: React has public/investor/admin route shells, protected navigation and Redux slices that persist only approved non-sensitive state. The centralized Axios client attaches access credentials, coalesces/limits refresh attempts and clears state on unrecoverable session failure.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-010 — Add structured logs, metrics, liveness, readiness, and dependency-health conventions

- **Sprint / status:** Sprint 1 / Done
- **Owner(s):** Akshay, Naveen; all service pairs
- **Owning service:** Platform / All
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-002; PLAT-006
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to add structured logs, metrics, liveness, readiness, and dependency-health conventions, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. All services emit structured correlation-aware logs and expose liveness, readiness, metrics and dependency/degraded indicators with consistent names.
2. Health responses and logs redact secrets/personal/financial data and distinguish process health from provider/database/dependency readiness.
3. Dashboards or documented queries can identify failed scheduled/outbox jobs, latency/error rates and real-time feed/channel state.

**Implementation tasks**

- [x] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Add structured logs, metrics, liveness, readiness, and dependency-health conventions**; resolve every dependency before implementation. Evidence: `docs/planning/PLAT-010-observability-health.md`.
- [x] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly. Evidence: shared Actuator, metrics-tag, structured-logging and redaction configuration in each service.
- [x] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: All services emit structured correlation-aware logs and expose liveness, readiness, metrics and dependency/degraded indicators with consistent names. Health responses and logs redact secrets/personal/financial data and distinguish process health from provider/database/dependency readiness. Evidence: eight service configurations and correlation filters.
- [x] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable. Evidence: correlation propagation remains `X-Correlation-Id`; health detail exposure is disabled.
- [x] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads. Evidence: `docs/planning/PLAT-010-observability-health.md` operational queries and redaction policy.
- [x] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion. Evidence: `scripts/verify-observability-conventions.ps1`.

### PLAT-011 — Implement the uniform audit-event envelope and service-local audit migrations

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** All backend owners
- **Owning service:** All domain services
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-005; PLAT-006
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to implement the uniform audit-event envelope and service-local audit migrations, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Each domain service owns a local audit table/migration using the uniform actor/action/target/time/outcome/correlation envelope.
2. Financial/admin/security and required lifecycle actions are recorded transactionally or with a documented durable link; secrets are redacted.
3. Retention/export hooks and correlation tests work without a shared cross-service audit write schema.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Implement the uniform audit-event envelope and service-local audit migrations**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Each domain service owns a local audit table/migration using the uniform actor/action/target/time/outcome/correlation envelope. Financial/admin/security and required lifecycle actions are recorded transactionally or with a documented durable link; secrets are redacted.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-013 — Add CI/CD build, migration, unit, integration, contract, security, accessibility, and smoke gates

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Akshay, Aparna; all service pairs
- **Owning service:** Platform / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-001; PLAT-012; PLAT-014
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to add CI/CD build, migration, unit, integration, contract, security, accessibility, and smoke gates, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Merge pipelines build all apps and run migrations, unit/integration/contract/security/accessibility/smoke checks applicable to changed areas.
2. Failed critical gates block merge; artifacts/reports are retained and no pipeline secret is printed.
3. Compatibility and clean/upgrade migration checks cover the supported release path with documented waiver ownership.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Add CI/CD build, migration, unit, integration, contract, security, accessibility, and smoke gates**; resolve every dependency before implementation.
- [ ] T2 — Platform configuration: implement environment-safe configuration and a minimal local/test setup; document defaults, health behavior and rollback/removal steps.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Merge pipelines build all apps and run migrations, unit/integration/contract/security/accessibility/smoke checks applicable to changed areas. Failed critical gates block merge; artifacts/reports are retained and no pipeline secret is printed.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-009 — Implement authenticated inter-service REST plus versioned outbox/inbox contracts

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Harsha, Pallav; Chaitanya, Aishwarya; Aparna, Nandini; Akshay, Naveen
- **Owning service:** All core services
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-002; PLAT-006; PLAT-007
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to implement authenticated inter-service REST plus versioned outbox/inbox contracts, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Internal request/response calls authenticate service identity, propagate correlation/deadlines and map business versus transient failure explicitly.
2. The standard outbox/inbox envelope supports atomic producer writes, claiming, bounded retry, failure inspection, replay and consumer deduplication.
3. Contract tests cover schema version compatibility and prove that no service writes another schema or depends on an unapproved broker.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Implement authenticated inter-service REST plus versioned outbox/inbox contracts**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Internal request/response calls authenticate service identity, propagate correlation/deadlines and map business versus transient failure explicitly. The standard outbox/inbox envelope supports atomic producer writes, claiming, bounded retry, failure inspection, replay and consumer deduplication.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PLAT-012 — Containerize client, platform apps, services, and PostgreSQL with local Compose

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Naveen, Chaitanya; all service pairs
- **Owning service:** Platform / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-001; PLAT-004; PLAT-005
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to containerize client, platform apps, services, and PostgreSQL with local Compose, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Client, eight applications and PostgreSQL have reproducible non-root/minimal container builds and a local Compose topology with health-aware startup.
2. Configuration/secrets are injected, data uses named persistent storage, and source/build caches do not leak credentials.
3. A clean environment can build, migrate, start, smoke-test and stop the stack with documented resource/rollback steps.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Containerize client, platform apps, services, and PostgreSQL with local Compose**; resolve every dependency before implementation.
- [ ] T2 — Platform configuration: implement environment-safe configuration and a minimal local/test setup; document defaults, health behavior and rollback/removal steps.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Client, eight applications and PostgreSQL have reproducible non-root/minimal container builds and a local Compose topology with health-aware startup. Configuration/secrets are injected, data uses named persistent storage, and source/build caches do not leak credentials.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.2 Repository and Spec-Driven Development Foundation

### PLAT-014 — Create the Git repository, protected main branch, branch and merge-request templates, ignore rules, secret controls, and local bootstrap

- **Sprint / status:** Sprint 0 / Done
- **Owner(s):** Akshay, Naveen; all developers validate
- **Owning service:** Platform / All
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-000
- **Traceability:** PRD 1.1, 11, 13, 17

**User story:** As a delivery team, I want the team to create the Git repository, protected main branch, branch and merge-request templates, ignore rules, secret controls, and local bootstrap, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The repository has a protected main branch, least-privilege merge policy, reviewable branch/MR templates and documented naming/commit conventions.
2. Ignore/secret scanning rules exclude IDE, build, environment, credential and uploaded sensitive artifacts; a deliberate secret fixture fails the gate.
3. A clean clone can follow the bootstrap instructions to build/test the permitted skeleton without undocumented local files.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Create the Git repository, protected main branch, branch and merge-request templates, ignore rules, secret controls, and local bootstrap**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The repository has a protected main branch, least-privilege merge policy, reviewable branch/MR templates and documented naming/commit conventions. Ignore/secret scanning rules exclude IDE, build, environment, credential and uploaded sensitive artifacts; a deliberate secret fixture fails the gate.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### SPEC-US-001 — Initialize GitHub Spec Kit for Codex and ratify the Stockastic project constitution

- **Sprint / status:** Sprint 0 / Done
- **Owner(s):** Akshay, Aparna; all pair leads review
- **Owning service:** Platform / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-014; active ERD; architecture and requirements baseline
- **Traceability:** PRD 1.1, 8, 11, 13, 17

**User story:** As a delivery team, I want the team to initialize GitHub Spec Kit for Codex and ratify the Stockastic project constitution, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Spec Kit is initialized without overwriting repository controls and the constitution encodes PRD precedence, service ownership, security, tests and change approval.
2. The workflow defines how Codex-generated specs/plans/tasks are reviewed, traced and prevented from introducing unapproved scope or infrastructure.
3. Every service pair reviews and records acceptance of the same constitution version.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Initialize GitHub Spec Kit for Codex and ratify the Stockastic project constitution**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Spec Kit is initialized without overwriting repository controls and the constitution encodes PRD precedence, service ownership, security, tests and change approval. The workflow defines how Codex-generated specs/plans/tasks are reviewed, traced and prevented from introducing unapproved scope or infrastructure.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.3 Spec-Driven Development Governance

### FE-SPEC-001 — Create the shared frontend integration and UX-normalization spec, demo handoff contract, Redux boundaries, API mapping, and accessibility checklist

- **Sprint / status:** Sprint 0 / Done
- **Owner(s):** Akshay, Aparna, Pallav
- **Owning service:** Frontend / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** SPEC-US-001; PLAT-000; Gateway route baseline
- **Traceability:** PRD 6.16, 11.5–11.6, 11.9, 17.1

**User story:** As a delivery team, I want the team to create the shared frontend integration and UX-normalization spec, demo handoff contract, Redux boundaries, API mapping, and accessibility checklist, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The spec defines routes, role guards, Redux ownership/persistence, Axios refresh/error behavior, API DTO mapping and real-time connection ownership.
2. Shared component/tokens and loading, empty, error, stale, reconnect, responsive and WCAG 2.1 AA requirements are unambiguous.
3. The four demo handoff contract prevents duplicate API clients/business logic and identifies the evidence required for main-app integration.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Create the shared frontend integration and UX-normalization spec, demo handoff contract, Redux boundaries, API mapping, and accessibility checklist**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The spec defines routes, role guards, Redux ownership/persistence, Axios refresh/error behavior, API DTO mapping and real-time connection ownership. Shared component/tokens and loading, empty, error, stale, reconnect, responsive and WCAG 2.1 AA requirements are unambiguous.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### FE-SPEC-002 — Creation of feature specific screens and workflow

- **Sprint / status:** Sprint 0 / Done
- **Owner(s):** All eight developers
- **Owning service:** Frontend / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** FE-SPEC-001; PLAT-008; relevant service contract drafts (normalized from workbook NA)
- **Traceability:** PRD 6.16, 11.5–11.6, 11.9, 17.1
- **Normalization:** Workbook epic was NA; assigned here to avoid an orphan backlog item.

**User story:** As a delivery team, I want the team to define feature-specific screens and workflows, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Every PRD user flow has a reviewed screen/route map, states, role access, owning API and responsible service/frontend contributor.
2. This item produces definitions/wireflows only; implementation is assigned to demo and FE-US stories to avoid duplicate screens.
3. The normalized epic is EP03 and dependencies are FE-SPEC-001, PLAT-008 and the relevant service contract drafts.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Creation of feature specific screens and workflow**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Every PRD user flow has a reviewed screen/route map, states, role access, owning API and responsible service/frontend contributor. This item produces definitions/wireflows only; implementation is assigned to demo and FE-US stories to avoid duplicate screens.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-SPEC-001 — Create the Trading feature package including orders, price inbox, automation, notification outbox, contracts, tasks, and quickstart

- **Sprint / status:** Sprint 0 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** SPEC-US-001; Trading ERD boundary; Identity, Market and Portfolio contract drafts
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a delivery team, I want the team to create the Trading feature package including orders, price inbox, automation, notification outbox, contracts, tasks, and quickstart, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Trading spec defines order/watchlist/alert/auto-sell/SIP ownership, statuses, session/limit/full-fill rules and Portfolio reservation/commit/release contracts.
2. Price inbox and notification outbox schemas include versioning, idempotency, retry/replay and safe payload rules.
3. Data model, contracts, tasks, tests and quickstart trace to PRD 6.5 and 6.8–6.12 with no Trading write to Portfolio data.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Create the Trading feature package including orders, price inbox, automation, notification outbox, contracts, tasks, and quickstart**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Trading spec defines order/watchlist/alert/auto-sell/SIP ownership, statuses, session/limit/full-fill rules and Portfolio reservation/commit/release contracts. Price inbox and notification outbox schemas include versioning, idempotency, retry/replay and safe payload rules.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-SPEC-001 — Create the Identity feature package: spec.md, plan.md, tasks.md, research.md, data-model.md, contracts/, quickstart.md, and requirements checklist

- **Sprint / status:** Sprint 0 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** SPEC-US-001; Identity ERD boundary; Identity/KYC requirements
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a delivery team, I want the team to create the Identity feature package: spec.md, plan.md, tasks.md, research.md, data-model.md, contracts/, quickstart.md, and requirements checklist, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Identity spec defines registration/session/profile/KYC/admin-user states, security rules, private file access and general admin role contract.
2. Refresh rotation/revocation, KYC concurrency/attempts and lifecycle outbox behavior are specified with negative/security tests.
3. Data model, contracts, tasks and quickstart trace to PRD 6.1–6.2 without moving Identity responsibilities into other services.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Create the Identity feature package: spec.md, plan.md, tasks.md, research.md, data-model.md, contracts/, quickstart.md, and requirements checklist**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Identity spec defines registration/session/profile/KYC/admin-user states, security rules, private file access and general admin role contract. Refresh rotation/revocation, KYC concurrency/attempts and lifecycle outbox behavior are specified with negative/security tests.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-SPEC-001 — Create the Portfolio feature package including wallet, reservations, holdings, ledger, settlement, contracts, tasks, and quickstart

- **Sprint / status:** Sprint 0 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** SPEC-US-001; Portfolio ERD boundary; Trading contract draft
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a delivery team, I want the team to create the Portfolio feature package including wallet, reservations, holdings, ledger, settlement, contracts, tasks, and quickstart, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Portfolio spec defines wallet components, reservation/commit/release/reconcile, holdings, average cost, P&L, bank/OTP, ledger and settlement ownership.
2. Decimal precision, lock subtypes, concurrency, idempotency and T+1/24-hour configuration are documented with invariant tests.
3. Contracts/tasks/quickstart prevent Trading from writing Portfolio tables and define ambiguous-timeout reconciliation.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Create the Portfolio feature package including wallet, reservations, holdings, ledger, settlement, contracts, tasks, and quickstart**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Portfolio spec defines wallet components, reservation/commit/release/reconcile, holdings, average cost, P&L, bank/OTP, ledger and settlement ownership. Decimal precision, lock subtypes, concurrency, idempotency and T+1/24-hour configuration are documented with invariant tests.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-SPEC-001 — Create the Market Data feature package including stock master, quote, history, finalized five-minute candles, Redis display state, outbox, contracts, tasks, and quickstart

- **Sprint / status:** Sprint 0 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** SPEC-US-001; approved Market Data flow; provider decision
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a delivery team, I want the team to create the Market Data feature package including stock master, quote, history, finalized five-minute candles, Redis display state, outbox, contracts, tasks, and quickstart, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Market spec defines provider adapter, stock/quote/history/indicator/finalized-candle models, Redis cache/coordination responsibilities, freshness/session/timezone rules and native WebSocket contracts.
2. The market outbox and Trading inbox boundary is versioned/idempotent; browser sockets remain display-only and separate from provider ingestion.
3. Tasks/tests/quickstart cover licensed-provider configuration, 50-close RSI/MACD input, OHLCV rollover and unavailable-data behavior.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Create the Market Data feature package including stock master, quote, history, finalized five-minute candles, Redis display state, outbox, contracts, tasks, and quickstart**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Market spec defines provider adapter, stock/quote/history/indicator/finalized-candle models, Redis cache/coordination responsibilities, freshness/session/timezone rules and native WebSocket contracts. The market outbox and Trading inbox boundary is versioned/idempotent; browser sockets remain display-only and separate from provider ingestion.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### Market Data implementation flow

The Market Data stories are sequenced by contract boundaries rather than by one serial
service train. After `MD-SPEC-001` and the stock-master schema/import foundation are
ready, the following lanes may proceed in parallel:

1. **Public read lane:** `MD-US-002` (stock discovery) and `MD-US-004` (quotes).
2. **Provider/finalization lane:** scheduled five-minute ingestion and finalized
   PostgreSQL candles (`MD-US-017`), with bounded provider requests and recovery.
3. **Selected-stock display lane:** normalized provider updates (`MD-US-011`) and
   Redis latest-quote/active-display-candle state (`MD-US-016`); this lane does not
   persist every tick.
4. **History/derived-data lane:** approved chart history (`MD-US-005`), freshness
   behavior (`MD-US-006`), indicators (`MD-US-008`/`MD-US-014`), and five-minute
   rankings (`MD-US-003`) can consume the relevant read contracts independently.
5. **Consumer/delivery lane:** the PostgreSQL market outbox (`MD-US-012`) follows
   finalized-candle persistence and remains independent of Redis delivery.
6. **Frontend/demo lane:** `MD-DEMO-001` consumes the stable public contracts and
   display-stream behavior; it does not own calculations or cache truth.
7. **Deferred admin lane:** `MD-US-015` reserves the future admin route and its
   authorization/audit requirements only. No admin endpoint implementation is in the
   current scope.

Redis cache misses, expiry, or loss must use bounded fallback/rebuild paths and must not
   add a dependency from public reads to an unbounded provider fan-out.

## 4.4 Investor Registration and Authentication

### ID-US-001 — Register an investor account

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-SPEC-001; PLAT-005; PLAT-006; PLAT-008; PLAT-011
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a visitor, I want the platform to register an investor account, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Required registration fields, consent, email/mobile formats and password policy are validated server-side.
2. Email/account identity is unique; duplicate registration returns a clear non-sensitive conflict and creates no second user.
3. The password is adaptively hashed, no password material is returned, and the new investor begins in the configured active/KYC-not-submitted state.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Register an investor account**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Required registration fields, consent, email/mobile formats and password policy are validated server-side. Email/account identity is unique; duplicate registration returns a clear non-sensitive conflict and creates no second user.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-002 — Authenticate and create a session

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-001; PLAT-007; PLAT-008
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a registered user, I want the platform to authenticate and create a session, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Valid active users receive a short-lived access token containing role context and a protected refresh session.
2. Invalid credentials do not reveal whether an email exists; blocked, deleted and inactive users cannot log in.
3. The frontend stores only approved session state, routes by role, and does not expose refresh credentials to client-side scripts where supported.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Authenticate and create a session**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Valid active users receive a short-lived access token containing role context and a protected refresh session. Invalid credentials do not reveal whether an email exists; blocked, deleted and inactive users cannot log in.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-003 — Refresh an expired access session

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-002
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authenticated user, I want the platform to refresh an expired access session, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. A valid, unrevoked refresh session rotates or renews the access session according to policy.
2. Expired, reused, revoked or user-ineligible refresh attempts fail without issuing tokens.
3. The Axios interceptor attempts refresh once per failed request burst and redirects to login when refresh fails, without an infinite retry loop.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Refresh an expired access session**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A valid, unrevoked refresh session rotates or renews the access session according to policy. Expired, reused, revoked or user-ineligible refresh attempts fail without issuing tokens.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-004 — Log out and revoke the session

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Low / 3 points
- **Dependencies:** ID-US-002
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authenticated user, I want the platform to log out and revoke the session, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Logout revokes the current refresh session and clears access/session state on the client.
2. A revoked refresh credential cannot be used again, including after browser refresh or replay.
3. Logout remains safe and idempotent when the session is already expired or revoked.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Log out and revoke the session**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Logout revokes the current refresh session and clears access/session state on the client. A revoked refresh credential cannot be used again, including after browser refresh or replay.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.5 Order Entry and Review

### TR-US-001 — Validate User and Stock Eligibility for Order Entry

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-SPEC-001; PLAT-006; ID-US-001 and MD-US-001 contracts; mocks permitted in Sprint 1
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to validate User and Stock Eligibility for Order Entry, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Order entry checks authenticated investor status, approved KYC and active/supported stock through versioned contracts.
2. Blocked/inactive users and inactive/unsupported stocks are rejected before order persistence or Portfolio reservation.
3. Dependency outages return a retryable unavailable outcome distinct from business ineligibility and include correlation context.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Validate User and Stock Eligibility for Order Entry**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Order entry checks authenticated investor status, approved KYC and active/supported stock through versioned contracts. Blocked/inactive users and inactive/unsupported stocks are rejected before order persistence or Portfolio reservation.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-003 — Validate Market and Limit Order Rules

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-002; MD-US-004; PF-US-002 and PF-US-003 contracts
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to validate Market and Limit Order Rules, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. MARKET orders apply the documented session/AMO policy; LIMIT orders require a positive limit and use the correct buy/sell comparison.
2. Funds/holdings estimates use decimal-safe arithmetic, current timestamped quote and configured charge rules.
3. Invalid quantity, price, session, funds or eligible holdings are rejected without persistence/reservation side effects.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Validate Market and Limit Order Rules**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: MARKET orders apply the documented session/AMO policy; LIMIT orders require a positive limit and use the correct buy/sell comparison. Funds/holdings estimates use decimal-safe arithmetic, current timestamped quote and configured charge rules.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-002 — Capture Buy and Sell Order Details

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-001; PLAT-008
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to capture Buy and Sell Order Details, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Buy/sell, stock ID, positive quantity, MARKET/LIMIT type and limit price when required are captured with server-side validation.
2. The request cannot supply execution price, owner, status, charges or other server-owned fields.
3. Unsaved form input is preserved where safe on recoverable failures and field errors are accessible.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Capture Buy and Sell Order Details**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Buy/sell, stock ID, positive quantity, MARKET/LIMIT type and limit price when required are captured with server-side validation. The request cannot supply execution price, owner, status, charges or other server-owned fields.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-004 — Show Order Review With Estimates and Warnings

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-001; TR-US-002; TR-US-003; PLAT-008
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to show Order Review With Estimates and Warnings, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Review shows side, stock, quantity, type, indicative timestamped price, estimated gross, charges, total/proceeds and warnings.
2. The user must explicitly confirm; stale quote or changed eligibility causes revalidation rather than silent acceptance.
3. The review is an estimate and never displays an unexecuted price as a guaranteed fill.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Show Order Review With Estimates and Warnings**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Review shows side, stock, quantity, type, indicative timestamped price, estimated gross, charges, total/proceeds and warnings. The user must explicitly confirm; stale quote or changed eligibility causes revalidation rather than silent acceptance.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.6 Order Reservation and Execution

### PF-US-001 — Create Portfolio Account and Wallet

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PF-SPEC-001; PLAT-005; PLAT-006; ID-US-001 contract
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to create Portfolio Account and Wallet, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Exactly one Portfolio account and wallet are created/retrieved per investor through an idempotent Identity-triggered or lazy-create contract.
2. Initial available and locked balances are zero in the configured currency and cannot be client-supplied.
3. Creation is transactional, ownership-protected and produces no duplicate wallet under concurrency.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Create Portfolio Account and Wallet**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Exactly one Portfolio account and wallet are created/retrieved per investor through an idempotent Identity-triggered or lazy-create contract. Initial available and locked balances are zero in the configured currency and cannot be client-supplied.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-002 — Reserve Funds for Buy Orders

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-001; PLAT-009
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a portfolio service owner, I want the platform to reserve Funds for Buy Orders, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Portfolio owns the reservation and atomically moves the required amount from available to a buy-reserved component of locked balance.
2. Positive decimal amount, wallet ownership, sufficient available balance and order/idempotency key are required.
3. Duplicate reserve returns the original result; failed reserve leaves balances/ledger unchanged and available balance never becomes negative.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Reserve Funds for Buy Orders**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Portfolio owns the reservation and atomically moves the required amount from available to a buy-reserved component of locked balance. Positive decimal amount, wallet ownership, sufficient available balance and order/idempotency key are required.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-003 — Reserve Shares for Sell Orders

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-001; PLAT-009
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a portfolio service owner, I want the platform to reserve Shares for Sell Orders, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Portfolio owns the reservation and atomically increases locked quantity without exceeding owned non-locked shares.
2. Holding, user, order and positive quantity are validated and protected against concurrent oversell.
3. Duplicate reserve returns the original result; failed reserve leaves holding quantities unchanged.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Reserve Shares for Sell Orders**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Portfolio owns the reservation and atomically increases locked quantity without exceeding owned non-locked shares. Holding, user, order and positive quantity are validated and protected against concurrent oversell.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-004 — Execute Buy Order Portfolio Updates

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-002; TR-US-006; PLAT-009
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a portfolio service owner, I want the platform to execute Buy Order Portfolio Updates, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. A confirmed buy execution commits the exact fund reservation, posts ledger entries and increases holding quantity exactly once.
2. Average cost uses decimal-safe weighted calculation including the approved charge policy.
3. Mismatched, missing or already-released reservations fail/reconcile without partial wallet or holding mutation.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Execute Buy Order Portfolio Updates**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A confirmed buy execution commits the exact fund reservation, posts ledger entries and increases holding quantity exactly once. Average cost uses decimal-safe weighted calculation including the approved charge policy.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-005 — Execute Sell Order and Calculate P&L

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-003; TR-US-007; PLAT-009
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a portfolio service owner, I want the platform to execute Sell Order and Calculate P&L, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. A confirmed sell execution commits the exact share reservation, reduces holding quantity and calculates realized P&L/charges exactly once.
2. Net proceeds enter a specifically typed unsettled component of locked balance and an append-only ledger outcome.
3. Insufficient/mismatched reservations or replay cannot produce negative holdings or duplicate proceeds.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Execute Sell Order and Calculate P&L**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A confirmed sell execution commits the exact share reservation, reduces holding quantity and calculates realized P&L/charges exactly once. Net proceeds enter a specifically typed unsettled component of locked balance and an append-only ledger outcome.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-006 — Make Trading Execution Idempotent and Recoverable

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Chaitanya, Aishwarya; Harsha, Pallav
- **Owning service:** Portfolio / Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-002; PF-US-003; PF-US-004; PF-US-005
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a portfolio service owner, I want the platform to make Trading Execution Idempotent and Recoverable, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Reserve, commit, release and reconcile operations are keyed by immutable order/execution identifiers and safe under retries/concurrency.
2. A recovery process identifies and resolves orphaned reservations without inventing an execution outcome.
3. Trading/Portfolio contract tests prove exactly-once financial effects for duplicate, timeout and ambiguous-response scenarios.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Make Trading Execution Idempotent and Recoverable**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Reserve, commit, release and reconcile operations are keyed by immutable order/execution identifiers and safe under retries/concurrency. A recovery process identifies and resolves orphaned reservations without inventing an execution outcome.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.7 Provider-Sourced Stock Discovery

### MD-US-001 — Seed and reconcile the provider-backed stock master

- **Sprint / status:** Sprint 1 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-SPEC-001; PLAT-005; PLAT-006; licensed provider decision
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a Market Data service owner, I want the platform to seed and reconcile the provider-backed stock master, so that public market reads have one canonical instrument source without introducing admin commands prematurely.

**Acceptance criteria**

1. An approved JSON catalog or licensed/configured provider adapter normalizes symbol, name, market, sector, currency, provider ID and active status into the Market-owned stock master.
2. Repeated imports upsert deterministically without duplicates; provider omissions do not silently delete referenced stocks.
3. Import time, source and row-level failures are observable and stock data is written only to the market_data schema.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Ingest and maintain provider stock master**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A licensed/configured provider adapter normalizes symbol, name, market, sector, currency, provider ID and active status into the Market-owned stock master. Repeated imports upsert deterministically without duplicates; provider omissions do not silently delete referenced stocks.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-002 — Search, filter, sort, and paginate active stocks

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Low / 3 points
- **Dependencies:** MD-US-001; PLAT-006
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to search, filter, sort, and paginate active stocks, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Only active supported stocks are returned by default with safe symbol/name normalization, approved market filters and bounded pagination.
2. Sorting is allow-listed and deterministic with a stable tie-breaker; invalid fields or page sizes are rejected.
3. Responses include the discovery fields required by the UI and represent an empty result as a valid empty page.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Search, filter, sort, and paginate active stocks**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Only active supported stocks are returned by default with safe symbol/name normalization, approved market filters and bounded pagination. Sorting is allow-listed and deterministic with a stable tie-breaker; invalid fields or page sizes are rejected.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-003 — Display market rankings

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Low / 3 points
- **Dependencies:** MD-US-017; MD-US-001; Redis ranking contract
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to display market rankings, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Top gainers and losers represent the latest completed five-minute interval, use the previous-close reference and latest eligible finalized candle, and apply deterministic tie-breakers; any existing most-traded presentation remains separately specified rather than changing this ranking cache contract.
2. Only active stocks with sufficient non-stale data participate; missing data is omitted rather than fabricated.
3. Each result includes price/change/volume and source timestamp with bounded result counts.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Display market rankings**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Top-gainer and top-loser rankings use the latest completed five-minute interval, previous-close reference, Redis ranking cache, and deterministic tie-breakers. Only active stocks with sufficient non-stale data participate; missing data is omitted rather than fabricated; any existing most-traded presentation retains its separately approved source and window.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.8 Quotes, History, and Stock Analysis Views

### MD-US-004 — Display current quote and data timestamp

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Low / 3 points
- **Dependencies:** MD-US-001; PLAT-006
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to display current quote and data timestamp, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The quote contract returns stock identity, price, change, percentage change, volume, currency, market, source time and freshness state, with Redis preferred and bounded provider fallback when the cache is absent or stale.
2. A missing quote returns an unavailable state, not zero; a last-known quote retains its actual timestamp.
3. Price precision and time-zone conversion follow one documented source of truth.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Display current quote and data timestamp**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The quote contract returns stock identity, price, change, percentage change, volume, currency, market, source time and freshness state. A missing quote returns an unavailable state, not zero; a last-known quote retains its actual timestamp.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-005 — View stock details and approved-range historical chart

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Low / 3 points
- **Dependencies:** MD-US-001; MD-US-004; provider chart-history contract
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to view stock details and approved-range historical charts, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The stock detail view combines identity, current quote, timestamp/freshness, volume and exactly the approved chart ranges: `1D`, `5D`, `1M`, `1Y`, and `5Y`.
2. The ranges map to provider requests `1d/5m`, `5d/5m`, `1mo/1d`, `1y/1d`, and `5y/1wk`, respectively; line and candlestick modes use the same OHLC response.
3. History is ordered, bounded and consistent for the same source data; unsupported ranges and absent history have explicit states.
4. Domestic and international instruments display their market/currency without converting or inventing data.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **View stock details and approved-range historical chart**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The stock detail view combines identity, current quote, timestamp/freshness, volume and the approved `1D`, `5D`, `1M`, `1Y`, and `5Y` chart ranges mapped to `1d/5m`, `5d/5m`, `1mo/1d`, `1y/1d`, and `5y/1wk`. History is ordered, bounded and consistent for the same source data; unsupported ranges and absent history have explicit states.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-006 — Show stale, delayed, and unavailable data states

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Low / 3 points
- **Dependencies:** MD-US-004; provider freshness contract
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to show stale, delayed, and unavailable data states, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Fresh, delayed, stale and unavailable states are derived from configurable market/provider thresholds and displayed with the last-known timestamp.
2. Unavailable live data degrades to last known or refresh-based data without presenting it as current.
3. Zero price is not used as a substitute for missing data and state is conveyed by text/icon as well as color.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Show stale, delayed, and unavailable data states**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Fresh, delayed, stale and unavailable states are derived from configurable market/provider thresholds and displayed with the last-known timestamp. Unavailable live data degrades to last known or refresh-based data without presenting it as current.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-014 — Display technical indicators on stock detail

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Low / 3 points
- **Dependencies:** MD-US-005; MD-US-008
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to display technical indicators on stock detail, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Stock detail displays the latest eligible RSI, MACD, signal and verdict with calculation timestamp and sufficient-data state.
2. Indicator values come from persisted snapshots and match the selected stock; opening the view does not trigger historical recalculation.
3. Charts/text alternatives and disclaimers meet the agreed accessibility and advisory wording.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Display technical indicators on stock detail**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Stock detail displays the latest eligible RSI, MACD, signal and verdict with calculation timestamp and sufficient-data state. Indicator values come from persisted snapshots and match the selected stock; opening the view does not trigger historical recalculation.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-007 — Compare supported stocks

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-US-002; MD-US-004; MD-US-005
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to compare supported stocks, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Authenticated users can compare only supported stocks using the same field definitions, currency labels and time range.
2. The comparison has a bounded stock count, rejects duplicates/unsupported IDs and aligns missing datapoints explicitly.
3. No ranking or recommendation is inferred from missing values or mixed time windows.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Compare supported stocks**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Authenticated users can compare only supported stocks using the same field definitions, currency labels and time range. The comparison has a bounded stock count, rejects duplicates/unsupported IDs and aligns missing datapoints explicitly.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.9 Order Acceptance, Reservations, and Idempotency

### TR-US-008 — Prevent Duplicate Order Acceptance

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-005
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a trading service owner, I want the platform to prevent Duplicate Order Acceptance, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The same confirmation/idempotency key creates or accepts at most one order for the same authenticated user and payload.
2. A reused key with a different payload is rejected; concurrent identical requests return the original stable result.
3. No duplicate Portfolio reservation, fill, notification or audit outcome is produced.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Prevent Duplicate Order Acceptance**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The same confirmation/idempotency key creates or accepts at most one order for the same authenticated user and payload. A reused key with a different payload is rejected; concurrent identical requests return the original stable result.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-005 — Persist Confirmed Orders With Unique Identifier

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-004; PLAT-005
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to persist Confirmed Orders With Unique Identifier, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Confirmation persists an order with a unique public identifier, authenticated owner, immutable request terms and initial status before acceptance is returned.
2. The order and initial status/audit/outbox data are transactional; persistence failure reports no accepted order.
3. Client-controlled IDs cannot change ownership or cause duplicate persistence.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Persist Confirmed Orders With Unique Identifier**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Confirmation persists an order with a unique public identifier, authenticated owner, immutable request terms and initial status before acceptance is returned. The order and initial status/audit/outbox data are transactional; persistence failure reports no accepted order.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-006 — Reserve Funds for Pending Buy Orders

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-005; PF-US-002; PLAT-009
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to reserve Funds for Pending Buy Orders, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Trading requests a Portfolio fund reservation using the order ID/idempotency key; Trading never writes wallet tables.
2. The order becomes eligible for pending/execution only after reservation succeeds; failure/rejection records the reason and no funds remain locked.
3. Retry returns the same reservation outcome and the reserved amount reconciles to the order estimate/charge policy.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Reserve Funds for Pending Buy Orders**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Trading requests a Portfolio fund reservation using the order ID/idempotency key; Trading never writes wallet tables. The order becomes eligible for pending/execution only after reservation succeeds; failure/rejection records the reason and no funds remain locked.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-007 — Reserve Shares for Pending Sell Orders

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-005; PF-US-003; PLAT-009
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to reserve Shares for Pending Sell Orders, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Trading requests a Portfolio share reservation using order ID/idempotency key; Trading never writes holding tables.
2. Quantity cannot exceed available non-locked holdings and the order advances only after a successful reservation.
3. Retry is duplicate-safe and failure/cancellation releases or reconciles the exact reservation.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Reserve Shares for Pending Sell Orders**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Trading requests a Portfolio share reservation using order ID/idempotency key; Trading never writes holding tables. Quantity cannot exceed available non-locked holdings and the order advances only after a successful reservation.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.10 Profile and Account Lifecycle

### ID-US-005 — View profile and account status

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Low / 3 points
- **Dependencies:** ID-US-002; PLAT-008
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to view profile and account status, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. An authenticated user can view only their own profile, role, account status and KYC summary.
2. Sensitive credential, document and internal security fields are excluded from responses.
3. Loading, absent-profile and blocked/deleted account states are represented explicitly in the UI.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **View profile and account status**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: An authenticated user can view only their own profile, role, account status and KYC summary. Sensitive credential, document and internal security fields are excluded from responses.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-008 — Change account password

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Low / 3 points
- **Dependencies:** ID-US-002; PLAT-007
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to change account password, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The current password or equivalent re-authentication is required and the new password satisfies policy.
2. The new password is hashed, the old password ceases to work, and configured refresh sessions are revoked.
3. Password values never appear in responses, logs or audit payloads; repeated attempts are throttled.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Change account password**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The current password or equivalent re-authentication is required and the new password satisfies policy. The new password is hashed, the old password ceases to work, and configured refresh sessions are revoked.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-007 — Upload or replace profile image

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-005; controlled file-storage configuration
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to upload or replace profile image, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Only approved image types and sizes are accepted and file content is validated independently of the filename.
2. The file is stored through configurable controlled storage; the old image is replaced or cleaned up consistently.
3. Unauthorized access, path traversal and executable uploads are rejected and no server path is exposed.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Upload or replace profile image**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Only approved image types and sizes are accepted and file content is validated independently of the filename. The file is stored through configurable controlled storage; the old image is replaced or cleaned up consistently.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-006 — Update profile and contact information

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Low / 3 points
- **Dependencies:** ID-US-005
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to update profile and contact information, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Only permitted personal/contact fields can be changed; immutable identity and role fields cannot be mass-assigned.
2. Validation and uniqueness conflicts preserve the previous profile and return field-level feedback.
3. A successful update is immediately reflected in the authenticated profile and creates an audit event where required.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Update profile and contact information**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Only permitted personal/contact fields can be changed; immutable identity and role fields cannot be mass-assigned. Validation and uniqueness conflicts preserve the previous profile and return field-level feedback.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-009 — Request confirmed account deletion

- **Sprint / status:** Sprint 8 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-002; retention and deletion policy
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to request confirmed account deletion, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Deletion requires explicit confirmation and re-authentication or an approved equivalent.
2. The user is immediately prevented from new authentication/trading while retention, anonymization and financial-record rules are preserved.
3. Repeated requests are idempotent and the user receives a clear final/pending status without exposing retained internal data.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Request confirmed account deletion**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Deletion requires explicit confirmation and re-authentication or an approved equivalent. The user is immediately prevented from new authentication/trading while retention, anonymization and financial-record rules are preserved.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.11 Wallet, Ledger, and Settlement

### PF-US-011 — Display Wallet Balances and Ledger Transactions

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-001; PLAT-008
- **Traceability:** PRD 6.7, 8–9, 11.2–11.4, 12

**User story:** As a authenticated investor, I want the platform to display Wallet Balances and Ledger Transactions, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The wallet view shows availableBalance and lockedBalance separately, with total equal to their decimal-safe sum.
2. Transaction history is user-owned, bounded and shows type, amount, status, description, reference and timestamp.
3. Locked subtypes such as buy reservation and unsettled sell proceeds are traceable even if the public summary exposes one lockedBalance.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Display Wallet Balances and Ledger Transactions**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The wallet view shows availableBalance and lockedBalance separately, with total equal to their decimal-safe sum. Transaction history is user-owned, bounded and shows type, amount, status, description, reference and timestamp.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-012 — Record Auditable Wallet Ledger Outcomes

- **Sprint / status:** Sprint 3 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-001; PLAT-011
- **Traceability:** PRD 6.7, 8–9, 11.2–11.4, 12

**User story:** As a portfolio service owner, I want the platform to record Auditable Wallet Ledger Outcomes, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Every credit, debit, lock, unlock, settlement, success, failure and reconciliation has an append-only ledger outcome/reference.
2. Balance changes and ledger records commit atomically and repeated requests do not duplicate entries.
3. Ledger descriptions and logs mask bank/OTP details and support reconciliation by business and correlation identifiers.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Record Auditable Wallet Ledger Outcomes**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Every credit, debit, lock, unlock, settlement, success, failure and reconciliation has an append-only ledger outcome/reference. Balance changes and ledger records commit atomically and repeated requests do not duplicate entries.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-013 — Manage Linked Bank Accounts

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PF-US-001; wallet simulation and masking policy
- **Traceability:** PRD 6.7, 8–9, 11.2–11.4, 12

**User story:** As a authenticated investor, I want the platform to manage Linked Bank Accounts, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Users can link, list, set primary and remove only their bank accounts under configured eligibility/dependency rules.
2. Account/routing inputs are validated and user views/logs contain masked values only.
3. Duplicate accounts and removal of an in-use/required account are handled deterministically without orphaning transactions.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Manage Linked Bank Accounts**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Users can link, list, set primary and remove only their bank accounts under configured eligibility/dependency rules. Account/routing inputs are validated and user views/logs contain masked values only.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-014 — Add and Withdraw Wallet Funds Securely

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-011; PF-US-012; PF-US-013; ID-US-002; OTP policy
- **Traceability:** PRD 6.7, 8–9, 11.2–11.4, 12

**User story:** As a authenticated investor, I want the platform to add and Withdraw Wallet Funds Securely, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Initial release uses the approved simulation model—no real-money integration—while validating positive amount, ownership, primary/eligible bank and sufficient withdrawable balance.
2. OTP is expiring, single-use, throttled and never returned by API or logged; duplicate operation requests are idempotent.
3. Pending/success/failure ledger outcomes and balances remain transactional and a failed operation does not change available funds.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Add and Withdraw Wallet Funds Securely**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Initial release uses the approved simulation model—no real-money integration—while validating positive amount, ownership, primary/eligible bank and sufficient withdrawable balance. OTP is expiring, single-use, throttled and never returned by API or logged; duplicate operation requests are idempotent.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-015 — Settle Eligible Sell Proceeds

- **Sprint / status:** Sprint 7 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PF-US-005; PF-US-012; settlement policy
- **Traceability:** PRD 6.7, 8–9, 11.2–11.4, 12

**User story:** As a portfolio service owner, I want the platform to settle Eligible Sell Proceeds, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. A configurable T+1 or 24-hour policy identifies only eligible unsettled sell proceeds.
2. Settlement atomically reclassifies the exact amount from unsettled/locked to available and records one ledger outcome.
3. Concurrent/restarted scheduler runs settle each execution once and expose failed/retryable job outcomes.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Settle Eligible Sell Proceeds**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A configurable T+1 or 24-hour policy identifies only eligible unsettled sell proceeds. Settlement atomically reclassifies the exact amount from unsettled/locked to available and records one ledger outcome.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.12 KYC Submission and Account Approval

### ID-US-010 — Submit KYC application and documents

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-002; private file-storage configuration
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to submit KYC application and documents, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Required identity fields and a supported private document type/size are validated before a submission is created.
2. A valid submission becomes PENDING with submission timestamp and attempt count; trading remains disabled.
3. KYC files are stored privately, responses expose only document metadata, and duplicate/ineligible submissions create no extra attempt.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Submit KYC application and documents**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Required identity fields and a supported private document type/size are validated before a submission is created. A valid submission becomes PENDING with submission timestamp and attempt count; trading remains disabled.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-011 — View KYC status and retry eligibility

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-002; ID-US-010; PLAT-008
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to view KYC status and retry eligibility, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The user sees NOT_SUBMITTED, PENDING, APPROVED or REJECTED plus submission/review dates, rejection reason and retry eligibility where applicable.
2. Only the owning user can access the status and no KYC document path or sensitive identity value is returned.
3. UI actions match the state: submit, wait, resubmit when eligible, or proceed when approved.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **View KYC status and retry eligibility**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The user sees NOT_SUBMITTED, PENDING, APPROVED or REJECTED plus submission/review dates, rejection reason and retry eligibility where applicable. Only the owning user can access the status and no KYC document path or sensitive identity value is returned.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-013 — List pending KYC requests

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-002; ID-US-010; admin role contract
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authorized administrator, I want the platform to list pending KYC requests, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Only administrators can list PENDING requests using bounded pagination and deterministic ordering.
2. The list exposes review-safe summary fields and does not download private documents.
3. Filters and empty/error states are supported without allowing investor access to the queue.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **List pending KYC requests**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Only administrators can list PENDING requests using bounded pagination and deterministic ordering. The list exposes review-safe summary fields and does not download private documents.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-014 — Inspect a KYC request

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-013; private KYC authorization
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authorized administrator, I want the platform to inspect a KYC request, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Only administrators can inspect a request and retrieve its private document through an authorized server-managed route.
2. The response contains the current attempt, permitted identity fields, prior decision context and concurrency/version information.
3. Missing, already-decided and unauthorized requests fail clearly without leaking document existence or location.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Inspect a KYC request**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Only administrators can inspect a request and retrieve its private document through an authorized server-managed route. The response contains the current attempt, permitted identity fields, prior decision context and concurrency/version information.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-016 — Reject a KYC request

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** High / 8 points
- **Dependencies:** ID-US-014; PLAT-011
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authorized administrator, I want the platform to reject a KYC request, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. An administrator must supply a user-actionable reason to reject the current PENDING attempt.
2. Rejection records reviewer, timestamp, retry eligibility and audit data without deleting the submitted evidence.
3. Concurrent/repeated decisions do not overwrite a completed decision and emit at most one lifecycle event.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Reject a KYC request**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: An administrator must supply a user-actionable reason to reject the current PENDING attempt. Rejection records reviewer, timestamp, retry eligibility and audit data without deleting the submitted evidence.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-015 — Approve a KYC request

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** High / 8 points
- **Dependencies:** ID-US-014; PLAT-011
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authorized administrator, I want the platform to approve a KYC request, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. An administrator can approve only the current PENDING attempt; reviewer, decision time and audit data are recorded.
2. Approval changes KYC/trading eligibility exactly once and a concurrent second decision is rejected or returns the existing result.
3. The operation publishes the versioned lifecycle event through the owned outbox when that contract is available.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Approve a KYC request**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: An administrator can approve only the current PENDING attempt; reviewer, decision time and audit data are recorded. Approval changes KYC/trading eligibility exactly once and a concurrent second decision is rejected or returns the existing result.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-018 — Enforce KYC trading eligibility

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Akshay, Naveen; Harsha, Pallav
- **Owning service:** Identity / Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** ID-US-010; ID-US-011; TR-US-001; PLAT-009
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to enforce KYC trading eligibility, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Trading verifies current user/account and KYC eligibility through the approved Identity contract before accepting an order.
2. NOT_SUBMITTED, PENDING, REJECTED, blocked, inactive and deleted users are rejected with no order or reservation side effect.
3. Eligibility failure and dependency-unavailable behavior are distinguishable, correlation-aware and covered by contract tests.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Enforce KYC trading eligibility**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Trading verifies current user/account and KYC eligibility through the approved Identity contract before accepting an order. NOT_SUBMITTED, PENDING, REJECTED, blocked, inactive and deleted users are rejected with no order or reservation side effect.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-012 — Resubmit rejected KYC

- **Sprint / status:** Sprint 7 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-010; ID-US-011; ID-US-016
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to resubmit rejected KYC, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Only a REJECTED submission that is retry-eligible may be resubmitted within the configured attempt rules.
2. A new validated attempt becomes PENDING while prior decisions remain auditable and cannot be overwritten.
3. Concurrent or repeated resubmission creates at most one new attempt and trading remains gated until approval.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Resubmit rejected KYC**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Only a REJECTED submission that is retry-eligible may be resubmitted within the configured attempt rules. A new validated attempt becomes PENDING while prior decisions remain auditable and cannot be overwritten.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-020 — Publish versioned KYC lifecycle events for future Notification delivery

- **Sprint / status:** Sprint 7 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-010; ID-US-015; ID-US-016; PLAT-009
- **Traceability:** PRD 6.2, 7–9, 11.4, 12

**User story:** As a authenticated investor, I want the platform to publish versioned KYC lifecycle events for future Notification delivery, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Submission, approval and rejection write a versioned KYC lifecycle outbox record in the same transaction as the KYC change.
2. Events contain only required identifiers/status metadata, schema version, occurred-at, correlation and destination—never document/identity secrets.
3. The worker supports claim, bounded retry, failed inspection and replay while the consumer can deduplicate by event ID.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Publish versioned KYC lifecycle events for future Notification delivery**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Submission, approval and rejection write a versioned KYC lifecycle outbox record in the same transaction as the KYC change. Events contain only required identifiers/status metadata, schema version, occurred-at, correlation and destination—never document/identity secrets.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### ID-US-017 — Notify user of KYC events

- **Sprint / status:** Future cycle / To Do
- **Owner(s):** Proposed: Akshay, Naveen plus future Notification owners
- **Owning service:** Identity / Notification
- **Priority / estimate:** High / 8 points
- **Dependencies:** ID-US-020; FUT-NOTIF-001; FUT-NOTIF-002
- **Traceability:** PRD 6.2, 7–9, 11.4, 12
- **Release blocker:** PRD 13.1 classifies this capability as initial-release scope; resolve D-01/D-02 before committing the release plan.

**User story:** As a authenticated investor, I want the platform to notify user of KYC events, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Submitted, approved, rejected and action-required KYC events produce one user-bound notification with safe preview text.
2. Delivery consumes the versioned Identity event idempotently and never exposes document or full identity data.
3. This story cannot be accepted until Notification delivery and ticket/WebSocket stories are release-scoped and available.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Notify user of KYC events**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Submitted, approved, rejected and action-required KYC events produce one user-bound notification with safe preview text. Delivery consumes the versioned Identity event idempotently and never exposes document or full identity data.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.13 Service-Owned Demonstration Frontends

### ID-DEMO-001 — Build the basic Identity demo UI — Akshay: authentication/profile; Naveen: KYC/admin operations

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity / Demo Frontend
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-SPEC-001; ID-US-002; ID-US-005; ID-US-010; PLAT-008
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authorized administrator, I want the platform to build the basic Identity demo UI — Akshay: authentication/profile; Naveen: KYC/admin operations, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The Identity demo covers registration/login/session/profile plus KYC submission/status/admin list/inspect/decision using Identity contracts or explicit mocks.
2. It demonstrates role guards, private-document access and loading/validation/empty/error states without storing refresh/KYC secrets in UI state.
3. Handoff documents routes, components, API client and known gaps for FE-US-000; no separate Identity business rules live in the demo.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Build the basic Identity demo UI — Akshay: authentication/profile; Naveen: KYC/admin operations**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The Identity demo covers registration/login/session/profile plus KYC submission/status/admin list/inspect/decision using Identity contracts or explicit mocks. It demonstrates role guards, private-document access and loading/validation/empty/error states without storing refresh/KYC secrets in UI state.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-DEMO-001 — Build the basic Trading demo UI

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading / Demo Frontend
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-SPEC-001; TR-US-005; TR-US-009; TR-US-010; PLAT-008
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to build the basic Trading demo UI, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The Trading demo covers order entry/review/status/cancellation and named negative states using Trading contracts or explicit mocks.
2. It never mutates wallet/holdings locally and clearly presents estimates versus final execution facts.
3. Handoff documents routes/components/API state and gaps for FE-US-000 without a second order engine in JavaScript.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Build the basic Trading demo UI**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The Trading demo covers order entry/review/status/cancellation and named negative states using Trading contracts or explicit mocks. It never mutates wallet/holdings locally and clearly presents estimates versus final execution facts.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-DEMO-001 — Build the basic Portfolio demo UI — Chaitanya: wallet/reservations; Aishwarya: holdings/ledger outcomes

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio / Demo Frontend
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-SPEC-001; PF-US-001; PF-US-004; PF-US-005; PF-US-011; PLAT-008
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to build the basic Portfolio demo UI — Chaitanya: wallet/reservations; Aishwarya: holdings/ledger outcomes, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The Portfolio demo covers wallet balances/reservations, ledger, holdings, P&L and market-unavailable states using Portfolio contracts.
2. Displayed totals reconcile and distinguish locked funds/shares; no client-side mock is treated as durable financial truth.
3. Handoff documents routes/components/API state and gaps for FE-US-000 without duplicating financial logic.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Build the basic Portfolio demo UI — Chaitanya: wallet/reservations; Aishwarya: holdings/ledger outcomes**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The Portfolio demo covers wallet balances/reservations, ledger, holdings, P&L and market-unavailable states using Portfolio contracts. Displayed totals reconcile and distinguish locked funds/shares; no client-side mock is treated as durable financial truth.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-DEMO-001 — Build the basic Market Data demo UI — Aparna: stock search/quote; Nandini: history/live display/freshness

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data / Demo Frontend
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-SPEC-001; MD-US-002; MD-US-004; MD-US-005; MD-US-006; MD-US-011; MD-US-016; PLAT-008
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to build the basic Market Data demo UI — Aparna: stock search/quote; Nandini: history/live display/freshness, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The Market demo covers stock search/list/detail/quote, the approved chart ranges, history, freshness, live update and Redis-backed active-display-candle behavior using Market contracts.
2. It demonstrates missing/stale/reconnect states and one multiplexed connection for visible stock IDs.
3. Handoff documents routes/components/API/WebSocket ownership and gaps for FE-US-000 without duplicating calculation logic.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Build the basic Market Data demo UI — Aparna: stock search/quote; Nandini: history/live display/freshness**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The Market demo covers stock search/list/detail/quote, approved-range history, freshness, live update and Redis-backed active-display-candle behavior using Market contracts. It demonstrates missing/stale/reconnect states and one multiplexed connection for visible stock IDs.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.14 Technical Indicator and Strong Buy Scanner

### MD-US-008 — Calculate and persist indicator snapshots

- **Sprint / status:** Sprint 4 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-US-017; latest 50 eligible finalized closes
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a market-data service owner, I want the platform to calculate and persist indicator snapshots, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. RSI uses 14 periods and MACD uses 12/26/9 values from the latest 50 eligible closing prices.
2. Snapshots are deterministic, timestamped, source-linked and classified as STRONG BUY, BUY, NEUTRAL, SELL or STRONG SELL by one documented rule table.
3. Insufficient history produces unavailable/insufficient-data status and never a fabricated verdict.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Calculate and persist indicator snapshots**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: RSI uses 14 periods and MACD uses 12/26/9 values from the latest 50 eligible closing prices. Snapshots are deterministic, timestamped, source-linked and classified as STRONG BUY, BUY, NEUTRAL, SELL or STRONG SELL by one documented rule table.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-009 — Display ranked Strong Buy Today candidates

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-US-003; MD-US-008; current quotes
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to display ranked Strong Buy Today candidates, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The Market page reads the latest stored/cached indicator snapshots and never recalculates full history on page open.
2. Only STRONG BUY and BUY candidates appear; STRONG BUY ranks first, then volume, percentage change and symbol, with at most five results.
3. Stocks with absent/ineligible snapshots or quotes are excluded and the response carries calculation/source timestamps.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Display ranked Strong Buy Today candidates**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The Market page reads the latest stored/cached indicator snapshots and never recalculates full history on page open. Only STRONG BUY and BUY candidates appear; STRONG BUY ranks first, then volume, percentage change and symbol, with at most five results.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-010 — Present Strong Buy Today as non-personalized analysis

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Low / 3 points
- **Dependencies:** MD-US-009
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to present Strong Buy Today as non-personalized analysis, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The UI labels candidates as deterministic technical analysis, not personalized advice, a guarantee or an instruction to trade.
2. The explanation identifies RSI/MACD inputs and excludes fundamentals, news sentiment, risk tolerance and portfolio suitability.
3. Disclaimer and unavailable/empty states remain visible and accessible on supported viewports.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Present Strong Buy Today as non-personalized analysis**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The UI labels candidates as deterministic technical analysis, not personalized advice, a guarantee or an instruction to trade. The explanation identifies RSI/MACD inputs and excludes fundamentals, news sentiment, risk tolerance and portfolio suitability.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.15 Live Market Data Delivery and Auditability

### MD-US-011 — Ingest live provider updates and maintain market state

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** High / 8 points
- **Dependencies:** MD-US-001; provider WebSocket contract; Redis cache/coordination contract
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a market-data service owner, I want the platform to ingest live provider updates and maintain market state, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Provider ticks are normalized, validated and associated with an active stock before updating the Redis latest-quote state and either live delivery path.
2. The service maintains one shared provider WebSocket connection and separate display/execution subscriber counts for each provider symbol; the active provider subscription is the union of both sets.
3. Browser subscriptions deliver only `market-data.price.updated` for UI display, while authenticated Trading execution subscriptions deliver `market-data.realtime-price.updated` independently of browser viewers.
4. The service tolerates disconnect/reconnect, bounded backoff, duplicate/out-of-order input according to a documented sequence policy and exposes feed freshness; it does not write every tick to PostgreSQL.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Ingest live provider updates and maintain market state**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Provider ticks are normalized, validated and associated with an active stock before updating Redis latest-quote state and the display stream. The service tolerates disconnect/reconnect, bounded backoff, duplicate/out-of-order input according to a documented sequence policy and exposes feed freshness.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-016 — Maintain the Redis active five-minute display candle from normalized provider ticks

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-SPEC-001; MD-US-011; Redis cache/coordination contract
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a market-data service owner, I want the platform to maintain a Redis active five-minute display candle from normalized provider ticks, so that selected-stock screens receive low-latency display state without treating Redis as durable market truth.

**Acceptance criteria**

1. Each selected stock has at most one active display candle keyed by stock and the current five-minute interval, with an explicit TTL.
2. Open is first eligible price, high/low are extrema, close is latest price and volume follows the documented provider delta/cumulative rule.
3. Duplicate/out-of-order ticks and concurrent updates cannot corrupt display state; Redis loss is recoverable from finalized provider data and does not create durable history.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Maintain the Redis active five-minute display candle from normalized provider ticks**; resolve TTL, interval, freshness, and rebuild behavior before implementation.
- [ ] T2 — Design assets: finalize Redis key/value shape, atomic update strategy, TTL policy, test data and review checklist; no PostgreSQL migration is required for this display-only state.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Each selected stock has at most one active display candle for the current five-minute interval. Open is first eligible price, high/low are extrema, close is latest price and volume follows the documented provider delta/cumulative rule.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-012 — Emit finalized five-minute candle events through transactional outbox

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Aparna, Nandini; Harsha, Pallav
- **Owning service:** Market Data / Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** MD-US-017; PLAT-009; Trading inbox contract
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a market-data service owner, I want the platform to emit finalized five-minute candle events through a transactional outbox, so that completed-candle consumers receive durable, replayable market events without using the outbox for tick-level execution.

**Acceptance criteria**

1. A completed five-minute candle is persisted in PostgreSQL before `MARKET_5M_CANDLE_CLOSED` is written to `MARKET_PRICE_OUTBOX` in the same transaction.
2. Outbox records contain finalized-candle data, are versioned and claimable with bounded retry, failure inspection and replay; consumers deduplicate by event ID.
3. The five-minute outbox is separate from `market-data.realtime-price.updated` and is not sufficient for tick-level stop-loss or auto-sell execution. WebSocket ticks are never written individually to PostgreSQL.
4. Delivery does not use Kafka/RabbitMQ or Redis as a durable delivery mechanism and never writes directly to the Trading schema.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Emit finalized five-minute candle events through transactional outbox**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A completed five-minute candle is persisted in PostgreSQL before `MARKET_5M_CANDLE_CLOSED` is written to `MARKET_PRICE_OUTBOX`; finalized-candle records are versioned and claimable with bounded retry, failure inspection and replay; consumers deduplicate by event ID and tick-level execution remains on the authenticated realtime stream.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-017 — Persist finalized five-minute candles with idempotent recovery

- **Sprint / status:** Sprint 2 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** High / 8 points
- **Dependencies:** MD-SPEC-001; MD-US-001; PLAT-005; PLAT-010; PLAT-011; provider REST scheduler; historical retention policy
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a market-data service owner, I want the platform to fetch and persist finalized five-minute candles for every active stock, so that PostgreSQL remains the durable source for history, indicators, rankings, recovery, and market events.

**Acceptance criteria**

1. A bounded scheduler fetches the latest completed five-minute candle for every active stock, validates it, and upserts it into `MARKET_5M_CANDLE` using `(stock_id, candle_start)` uniqueness.
2. Retries, corrected provider candles, restarts, and recovery do not create duplicates or lose completed history; indicator/ranking rebuilds use the corrected durable candle.
3. Failure remains recoverable and observable; PostgreSQL retention follows the approved historical policy and Redis active-display state is not treated as finalized history.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Persist finalized five-minute candles with idempotent recovery**; resolve provider scheduling, completion, correction, retention, and recovery behavior before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A bounded scheduler validates and idempotently upserts each completed five-minute provider candle into `MARKET_5M_CANDLE`; retries, corrections, and restarts preserve durable history and rebuild dependent indicators/rankings safely.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-013 — Record service-local market-data audit history

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-US-001; PLAT-011
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a market-data service owner, I want the platform to record service-local market-data audit history, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Stock imports, provider refresh/cleanup operations, feed lifecycle, finalized-candle recovery, and future admin changes emit the uniform local audit envelope; the future admin route remains deferred.
2. Audit records include actor/service, action, target, outcome, time and correlation without secrets or raw provider payloads.
3. Retention hooks and queries preserve Market ownership and do not create a shared audit database write path.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Record service-local market-data audit history**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Stock imports, provider refresh/cleanup operations, feed lifecycle, finalized-candle recovery, and future admin changes emit the uniform local audit envelope. Audit records include actor/service, action, target, outcome, time and correlation without secrets or raw provider payloads; the future admin route remains deferred.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.16 Order Execution and Settlement

### TR-US-009 — Process Pending Market and AMO Orders

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-006; TR-US-007; market-session policy
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a trading service owner, I want the platform to process Pending Market and AMO Orders, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. In-session eligible market orders are processed; outside-session orders remain PENDING/AMO until the configured next eligible session.
2. The restart-safe scheduler claims bounded work and cannot execute the same order twice across instances/retries.
3. Closed, cancelled, rejected or ineligible orders are skipped/reconciled with observable reasons.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Process Pending Market and AMO Orders**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: In-session eligible market orders are processed; outside-session orders remain PENDING/AMO until the configured next eligible session. The restart-safe scheduler claims bounded work and cannot execute the same order twice across instances/retries.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-010 — Execute Limit Orders Only at Eligible Prices

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-006; TR-US-007; MD-US-011
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a trading service owner, I want the platform to execute Limit Orders Only at Eligible Prices, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. A buy limit executes only when current price is at or below the limit; a sell limit only when current price is at or above it.
2. Evaluation uses an eligible timestamped Market event and a transactional/idempotent state transition.
3. Repeated prices, retries or concurrent workers create at most one execution; non-matching orders remain pending.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Execute Limit Orders Only at Eligible Prices**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: A buy limit executes only when current price is at or below the limit; a sell limit only when current price is at or above it. Evaluation uses an eligible timestamped Market event and a transactional/idempotent state transition.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-012 — Apply Buy, Sell, Charges, P&L, and Settlement Effects

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Harsha, Pallav; Chaitanya, Aishwarya
- **Owning service:** Trading / Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-011; PF-US-004; PF-US-005
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to apply Buy, Sell, Charges, P&L, and Settlement Effects, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Executed buys commit the fund reservation, debit the wallet ledger and update holdings/average cost exactly once.
2. Executed sells commit the share reservation, reduce holdings, calculate realized P&L/charges and credit unsettled/locked proceeds exactly once.
3. Trading and Portfolio use authenticated commit/release/reconciliation contracts; failures cannot leave a reported execution with unreconciled money/holdings.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Apply Buy, Sell, Charges, P&L, and Settlement Effects**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Executed buys commit the fund reservation, debit the wallet ledger and update holdings/average cost exactly once. Executed sells commit the share reservation, reduce holdings, calculate realized P&L/charges and credit unsettled/locked proceeds exactly once.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-011 — Record Order Fills and Execution Status

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-009 or TR-US-010
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a trading service owner, I want the platform to record Order Fills and Execution Status, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Execution records fill quantity, decimal execution price, charges, timestamp and status history linked to the order.
2. Initial release uses full fills unless partial fills are explicitly enabled; when disabled no PARTIALLY_FILLED state is emitted.
3. Final order status is consistent with the Portfolio commit result and cannot be overwritten by stale/replayed processing.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Record Order Fills and Execution Status**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Execution records fill quantity, decimal execution price, charges, timestamp and status history linked to the order. Initial release uses full fills unless partial fills are explicitly enabled; when disabled no PARTIALLY_FILLED state is emitted.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.17 Portfolio Holdings and Performance

### PF-US-010 — Handle Market Data Availability States

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-US-006; portfolio quote contract
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to handle Market Data Availability States, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Portfolio consumes the Market quote freshness contract and distinguishes unavailable, delayed, stale and actual zero data.
2. Last-known values retain timestamps and a degraded Market dependency does not mutate durable holdings/wallet state.
3. Valuation/P&L display follows one consistent fallback policy across dashboard, holdings and reports.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Handle Market Data Availability States**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Portfolio consumes the Market quote freshness contract and distinguishes unavailable, delayed, stale and actual zero data. Last-known values retain timestamps and a degraded Market dependency does not mutate durable holdings/wallet state.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-008 — Reconcile Holdings and Display Realized P&L

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PF-US-004; PF-US-005
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a portfolio service owner, I want the platform to reconcile Holdings and Display Realized P&L, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Holdings reconcile to executed Portfolio effects and expose discrepancies without silently rewriting financial history.
2. Realized P&L derives from completed sells and the documented average-cost/charge policy using decimal arithmetic.
3. Users see only their values with traceable order/execution/ledger identifiers for investigation.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Reconcile Holdings and Display Realized P&L**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Holdings reconcile to executed Portfolio effects and expose discrepancies without silently rewriting financial history. Realized P&L derives from completed sells and the documented average-cost/charge policy using decimal arithmetic.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-007 — Display Current Holdings and Unrealized P&L

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** Low / 3 points
- **Dependencies:** PF-US-004; MD-US-004
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to display Current Holdings and Unrealized P&L, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Owned holdings show total/locked/available quantity, average purchase price, timestamped current price, market value and unrealized P&L/return.
2. Only executed buys/sells affect positions; cancelled/rejected orders never appear as holdings.
3. Unavailable/delayed quotes are explicit and never treated as zero or used to fabricate P&L.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Display Current Holdings and Unrealized P&L**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Owned holdings show total/locked/available quantity, average purchase price, timestamped current price, market value and unrealized P&L/return. Only executed buys/sells affect positions; cancelled/rejected orders never appear as holdings.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### PF-US-009 — Display Portfolio Allocation

- **Sprint / status:** Sprint 7 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio
- **Priority / estimate:** Low / 3 points
- **Dependencies:** PF-US-007
- **Traceability:** PRD 6.6–6.7, 8–9, 11.2–11.3, 12, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to display Portfolio Allocation, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Portfolio allocation is calculated from eligible timestamped valuations by stock and market with a documented denominator.
2. Missing/stale quotes are identified and excluded or separately disclosed rather than treated as zero.
3. Percentages reconcile to the displayed valued total within documented rounding tolerance and have accessible chart alternatives.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Display Portfolio Allocation**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Portfolio allocation is calculated from eligible timestamped valuations by stock and market with a documented denominator. Missing/stale quotes are identified and excluded or separately disclosed rather than treated as zero.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.18 Frontend Experience and Operations

### FE-US-000 — Take over the four service demos in the main React application and normalize navigation, components, Redux slices, API clients, UX states, and accessibility

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Akshay, Aparna, Pallav
- **Owning service:** Frontend / All
- **Priority / estimate:** High / 8 points
- **Dependencies:** FE-SPEC-001; PLAT-008; ID-DEMO-001; MD-DEMO-001; TR-DEMO-001; PF-DEMO-001
- **Traceability:** PRD 6.16, 11.5–11.6, 11.9, 17.1

**User story:** As a authenticated investor, I want the platform to take over the four service demos in the main React application and normalize navigation, components, Redux slices, API clients, UX states, and accessibility, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. All four demo journeys are integrated into one React routing/layout/design system with one API-client layer and non-duplicated Redux ownership.
2. Role/ownership guards, navigation, formatting, responsive behavior and state patterns are consistent across domains.
3. Obsolete demo mocks/components are removed or clearly isolated and end-to-end smoke paths use real Gateway contracts.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Take over the four service demos in the main React application and normalize navigation, components, Redux slices, API clients, UX states, and accessibility**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: All four demo journeys are integrated into one React routing/layout/design system with one API-client layer and non-duplicated Redux ownership. Role/ownership guards, navigation, formatting, responsive behavior and state patterns are consistent across domains.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### FE-US-003 — Build admin operations and system-health dashboard (excluding deferred Market Data stock commands)

- **Sprint / status:** Sprint 8 / To Do
- **Owner(s):** Akshay, Aparna, Pallav
- **Owning service:** Frontend / Identity / Market
- **Priority / estimate:** High / 8 points
- **Dependencies:** FE-US-000; ID-US-019; PLAT-010
- **Traceability:** PRD 6.16, 11.5–11.6, 11.9, 17.1

**User story:** As a authorized administrator, I want the platform to build admin operations and system-health dashboard, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Admin dashboard shows permitted aggregate users/KYC/stocks/activity/health with timestamped, partial/degraded states.
2. User/KYC actions reuse owner APIs, require confirmation where high-impact and display auditable success/failure without optimistic false success; deferred Market Data stock commands are not exposed until MD-US-015 is separately implemented.
3. Non-admin/direct-URL access is rejected and health visibility does not expose secrets or sensitive internals.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Build admin operations and system-health dashboard**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Admin dashboard shows permitted aggregate users/KYC/stocks/activity/health with timestamped, partial/degraded states. User/KYC/stock actions reuse owner APIs, require confirmation where high-impact and display auditable success/failure without optimistic false success.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### FE-US-001 — Deliver responsive, accessible loading, empty, error, stale, and reconnect states

- **Sprint / status:** Sprint 8 / To Do
- **Owner(s):** Akshay, Aparna, Pallav
- **Owning service:** Frontend / All
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** FE-US-000; Core Sprint 1 through Sprint 7 APIs
- **Traceability:** PRD 6.16, 11.5–11.6, 11.9, 17.1

**User story:** As a authenticated investor, I want the platform to deliver responsive, accessible loading, empty, error, stale, and reconnect states, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Every release flow has intentional loading, empty, success, validation, partial/unavailable, stale, reconnecting, disconnected and recoverable-error states as applicable.
2. Core layouts work at agreed desktop/mobile widths and keyboard/focus/labels/announcements/non-color cues meet WCAG 2.1 AA targets.
3. Recoverable errors preserve safe form input; refresh/polling fallbacks do not create duplicate connections or mutations.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Deliver responsive, accessible loading, empty, error, stale, and reconnect states**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Every release flow has intentional loading, empty, success, validation, partial/unavailable, stale, reconnecting, disconnected and recoverable-error states as applicable. Core layouts work at agreed desktop/mobile widths and keyboard/focus/labels/announcements/non-color cues meet WCAG 2.1 AA targets.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### FE-US-002 — Generate authorized client-side portfolio, gains, statement, and trade-book PDFs

- **Sprint / status:** Sprint 9 / To Do
- **Owner(s):** Akshay, Aparna, Pallav
- **Owning service:** Frontend / Portfolio / Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** FE-US-000; PF-US-008; TR-US-014
- **Traceability:** PRD 6.16, 11.5–11.6, 11.9, 17.1

**User story:** As a authenticated investor, I want the platform to generate authorized client-side portfolio, gains, statement, and trade-book PDFs, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Authorized users generate portfolio, gains, account-statement and trade-book PDFs only from their API data and selected valid periods.
2. Reports include user, period, generation time, currency, labels and unavailable-data markers; values reconcile to source responses.
3. Generating/success/empty/failure states are supported and cached/request identifiers cannot expose another user's report data.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Generate authorized client-side portfolio, gains, statement, and trade-book PDFs**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Authorized users generate portfolio, gains, account-statement and trade-book PDFs only from their API data and selected valid periods. Reports include user, period, generation time, currency, labels and unavailable-data markers; values reconcile to source responses.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.19 Order Lifecycle Visibility, Cancellation, Audit, and Notifications

### TR-US-015 — Record Auditable Failures and Lifecycle Events

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-005; PLAT-011
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a trading service owner, I want the platform to record Auditable Failures and Lifecycle Events, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Acceptance, rejection, reservation, execution, cancellation and failure transitions emit the uniform audit envelope.
2. Failure reasons are actionable but non-sensitive and include correlation/retry context without tokens or financial secrets.
3. Every final order outcome is traceable and duplicate retries do not create misleading duplicate lifecycle entries.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Record Auditable Failures and Lifecycle Events**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Acceptance, rejection, reservation, execution, cancellation and failure transitions emit the uniform audit envelope. Failure reasons are actionable but non-sensitive and include correlation/retry context without tokens or financial secrets.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-013 — Cancel Eligible Pending Orders

- **Sprint / status:** Sprint 7 / To Do
- **Owner(s):** Harsha, Pallav; Chaitanya, Aishwarya
- **Owning service:** Trading / Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-005; PF-US-002; PF-US-003
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to cancel Eligible Pending Orders, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Only the owning user may cancel an eligible PENDING order; executed, settled, cancelled and rejected orders cannot be cancelled.
2. Cancellation and the exact fund/share release are coordinated idempotently and leave final holdings/settled balances unchanged.
3. Concurrent cancellation/execution resolves to one valid final outcome with status history and audit evidence.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Cancel Eligible Pending Orders**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Only the owning user may cancel an eligible PENDING order; executed, settled, cancelled and rejected orders cannot be cancelled. Cancellation and the exact fund/share release are coordinated idempotently and leave final holdings/settled balances unchanged.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-016 — Publish Trading Notifications for Order Events

- **Sprint / status:** Sprint 7 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-005; PLAT-009
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a trading service owner, I want the platform to publish Trading Notifications for Order Events, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Order accepted/rejected/executed/cancelled and relevant failure events are written to a Trading-owned versioned outbox transactionally.
2. Events contain safe user-bound references and no secret or full financial detail; retries/replay are supported.
3. Publishing is not the same as user delivery; Notification consumes/deduplicates the event when release-scoped.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Publish Trading Notifications for Order Events**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Order accepted/rejected/executed/cancelled and relevant failure events are written to a Trading-owned versioned outbox transactionally. Events contain safe user-bound references and no secret or full financial detail; retries/replay are supported.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-014 — View Order Lifecycle Details

- **Sprint / status:** Sprint 7 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-005; TR-US-011; PLAT-008
- **Traceability:** PRD 6.5, 6.8–6.12, 8–9, 11.2–11.3, 17.4–17.6

**User story:** As a authenticated investor, I want the platform to view Order Lifecycle Details, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Users can list/view only their orders with bounded filters and see status timestamps, fills, charges, reasons and settlement indicator.
2. Status history is chronological and distinguishes pending, executed, cancelled, rejected and settled outcomes.
3. Missing/unavailable related quotes do not alter persisted execution facts.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **View Order Lifecycle Details**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Users can list/view only their orders with bounded filters and see status timestamps, fills, charges, reasons and settlement indicator. Status history is chronological and distinguishes pending, executed, cancelled, rejected and settled outcomes.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.20 Admin Market Operations

### MD-US-015 — Reserve future Market Data stock-master administration contract

- **Sprint / status:** Deferred / Contract reservation only
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-US-001; PLAT-007; PLAT-011
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6

**User story:** As a future authorized administrator, I want the platform to reserve a governed Market Data stock-master command surface, so that later implementation has a stable owner, authorization boundary, and audit requirement without adding admin endpoints now.

**Acceptance criteria**

1. The future route is reserved as `/api/v1/admin/market/stocks/**`, owned by Market Data and exposed only through the API Gateway.
2. Future create/edit/activate/deactivate/search/import/refresh/cleanup operations must require Identity-provided administrator authorization, validation, dependency-safe deletion behavior, and Market Data audit logging.
3. This backlog item does not implement controllers, handlers, Gateway routes, UI calls, migrations, or tests for the admin surface; later implementation must be separately scheduled and approved.

**Deferred follow-up tasks**

- Define the future command DTOs, error codes, dependency-safe deletion policy, bulk-import atomicity, and image/refresh/cleanup contracts.
- Implement the reserved route only after the administrator authorization and audit contracts are accepted.
- Add Gateway, service, UI, migration, authorization, audit, and verification work as a separately approved implementation item.

## 4.21 Trading Automation

### TR-US-021 — Consume price events with inbox idempotency, retry, and replay

- **Sprint / status:** Sprint 7 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** MD-US-012; PLAT-009
- **Traceability:** PRD 6.8–6.12, 8–9, 11.2, 12

**User story:** As a trading service owner, I want the platform to consume authenticated realtime execution prices with idempotency, retry, and replay, so that active stop-loss and auto-sell rules are evaluated independently of browser display subscriptions.

**Acceptance criteria**

1. Trading receives `market-data.realtime-price.updated` through the authenticated execution contract and stores its event identity before applying alert/auto-sell evaluation.
2. `market-data.price.updated` browser/display events and `MARKET_5M_CANDLE_CLOSED` outbox events are not used as the tick-level execution input.
3. Duplicate or concurrent prices are acknowledged without repeating order side effects; failures use bounded retry and operator-visible replay.
4. Schema version, ordering policy, stale/gap handling, slippage policy and poison-event handling are contract-tested against Market Data delivery.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Consume price events with inbox idempotency, retry, and replay**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Trading stores each Market price event ID in an owned inbox before applying alert/auto-sell/limit-order evaluation. Duplicate events are acknowledged without repeating side effects; failures use bounded retry and operator-visible replay.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-018 — Trigger one-time above or below price alerts exactly once

- **Sprint / status:** Sprint 8 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** TR-US-017; TR-US-021; PLAT-011
- **Traceability:** PRD 6.8–6.12, 8–9, 11.2, 12

**User story:** As a authenticated investor, I want the platform to trigger one-time above or below price alerts exactly once, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. An owned active alert specifies supported stock, positive target and unambiguous ABOVE or BELOW direction.
2. An eligible price crossing records observed price/time, triggers once and deactivates the one-time alert atomically.
3. Duplicate/replayed/concurrent price events create at most one trigger/notification event and users can list/delete only their alerts.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Trigger one-time above or below price alerts exactly once**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: An owned active alert specifies supported stock, positive target and unambiguous ABOVE or BELOW direction. An eligible price crossing records observed price/time, triggers once and deactivates the one-time alert atomically.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-017 — Manage owned watchlists with duplicate prevention and live enrichment

- **Sprint / status:** Sprint 8 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** MD-US-002; MD-US-011; PLAT-008
- **Traceability:** PRD 6.8–6.12, 8–9, 11.2, 12

**User story:** As a trading service owner, I want the platform to manage owned watchlists with duplicate prevention and live enrichment, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Users can create, rename, view and delete owned watchlists and add/remove active supported stocks.
2. Names are non-empty, the same stock cannot appear twice in one list, and cross-user identifiers never grant access.
3. Rows are bounded/paginated and enriched from Market data with price timestamp/freshness without persisting Market-owned quote fields as truth.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Manage owned watchlists with duplicate prevention and live enrichment**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Users can create, rename, view and delete owned watchlists and add/remove active supported stocks. Names are non-empty, the same stock cannot appear twice in one list, and cross-user identifiers never grant access.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-019 — Execute target and stop-loss auto-sell through standard order validation

- **Sprint / status:** Sprint 9 / To Do
- **Owner(s):** Harsha, Pallav; Chaitanya, Aishwarya
- **Owning service:** Trading / Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-018; TR-US-013; PF-US-003
- **Traceability:** PRD 6.8–6.12, 8–9, 11.2, 12

**User story:** As a trading service owner, I want the platform to execute target and stop-loss auto-sell through standard order validation, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. An auto-sell rule references an owned holding, positive quantity not exceeding non-locked shares and at least one target/stop-loss trigger.
2. A trigger submits a sell through the same eligibility, reservation, order and execution path as a manual sell—never directly mutating holdings.
3. The rule records success/failure, prevents duplicate submission and deactivates only according to the one-time policy.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Execute target and stop-loss auto-sell through standard order validation**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: An auto-sell rule references an owned holding, positive quantity not exceeding non-locked shares and at least one target/stop-loss trigger. A trigger submits a sell through the same eligibility, reservation, order and execution path as a manual sell—never directly mutating holdings.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-022 — Publish durable alert, auto-sell, and SIP notification events

- **Sprint / status:** Sprint 9 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-018; TR-US-019; TR-US-020; PLAT-009
- **Traceability:** PRD 6.8–6.12, 8–9, 11.2, 12

**User story:** As a trading service owner, I want the platform to publish durable alert, auto-sell, and SIP notification events, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Alert, auto-sell and SIP outcomes write versioned user-bound notification events in the same transaction as their durable outcome.
2. Outbox claim/retry/replay is duplicate-safe and payloads contain only approved preview/reference data.
3. Notification delivery failure does not roll back a completed trade/automation outcome and remains operationally visible.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Publish durable alert, auto-sell, and SIP notification events**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Alert, auto-sell and SIP outcomes write versioned user-bound notification events in the same transaction as their durable outcome. Outbox claim/retry/replay is duplicate-safe and payloads contain only approved preview/reference data.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### TR-US-020 — Manage and execute restart-safe SIP plans with history

- **Sprint / status:** Sprint 9 / To Do
- **Owner(s):** Harsha, Pallav; Chaitanya, Aishwarya
- **Owning service:** Trading / Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-012; PF-US-002; scheduler policy
- **Traceability:** PRD 6.8–6.12, 8–9, 11.2, 12

**User story:** As a trading service owner, I want the platform to manage and execute restart-safe SIP plans with history, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Users can create/view/update/pause/resume/cancel owned SIPs with stock, positive amount/quantity, supported frequency, next run and status.
2. The restart-safe scheduler claims due plans once, revalidates funds/market/session and creates a standard traceable order or failure attempt.
3. Each attempt records run time, outcome, reason and resulting order/reference; retries cannot duplicate an execution.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Manage and execute restart-safe SIP plans with history**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Users can create/view/update/pause/resume/cancel owned SIPs with stock, positive amount/quantity, supported frequency, next run and status. The restart-safe scheduler claims due plans once, revalidates funds/market/session and creates a standard traceable order or failure attempt.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.22 Admin User Operations

### ID-US-019 — Search users and perform audited block or unblock actions

- **Sprint / status:** Sprint 8 / To Do
- **Owner(s):** Akshay, Naveen
- **Owning service:** Identity
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** ID-US-015; ID-US-016; PLAT-011
- **Traceability:** PRD 6.1–6.2, 7–9, 11.4, 12

**User story:** As a authorized administrator, I want the platform to search users and perform audited block or unblock actions, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Administrators can search/paginate users by name or email and filter by account status using bounded queries.
2. Block/unblock requires confirmation, is role-checked, records actor/reason/outcome and immediately affects login/new transactions.
3. An administrator cannot silently grant investor capabilities or mutate protected identity fields through this workflow.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Search users and perform audited block or unblock actions**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Administrators can search/paginate users by name or email and filter by account status using bounded queries. Block/unblock requires confirmation, is role-checked, records actor/reason/outcome and immediately affects login/new transactions.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.23 Integration and Release Readiness

### SYS-US-001 — Validate onboarding, market research, order, portfolio, wallet, and settlement end to end

- **Sprint / status:** Sprint 8 / To Do
- **Owner(s):** Entire team
- **Owning service:** All core services
- **Priority / estimate:** High / 8 points
- **Dependencies:** ID-US-018; MD-US-011; TR-US-012; PF-US-015
- **Traceability:** PRD 11, 15, 17.5–17.6

**User story:** As a release team, I want the team to validate onboarding, market research, order, portfolio, wallet, and settlement end to end, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. An end-to-end test proves register/login/KYC/admin decision, market research, buy, sell, wallet/ledger/holding/P&L and configured settlement.
2. All cross-service identifiers/correlation records reconcile and the same scenario cannot create duplicate financial effects.
3. Negative KYC/funds/holdings/price/ownership cases leave no forbidden order, reservation or ledger side effect.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Validate onboarding, market research, order, portfolio, wallet, and settlement end to end**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: An end-to-end test proves register/login/KYC/admin decision, market research, buy, sell, wallet/ledger/holding/P&L and configured settlement. All cross-service identifiers/correlation records reconcile and the same scenario cannot create duplicate financial effects.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### SYS-US-002 — Prove order, wallet, holding, reservation, settlement, and automation idempotency under retry and concurrency

- **Sprint / status:** Sprint 9 / To Do
- **Owner(s):** Harsha, Pallav; Chaitanya, Aishwarya
- **Owning service:** Trading / Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** PF-US-006; TR-US-008; TR-US-019; TR-US-020
- **Traceability:** PRD 11, 15, 17.5–17.6

**User story:** As a release team, I want the team to prove order, wallet, holding, reservation, settlement, and automation idempotency under retry and concurrency, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Duplicate and concurrent order/reserve/commit/release/settle/alert/auto-sell/SIP requests are exercised with controlled timeouts and retries.
2. Exactly one valid business outcome and reconciled ledger/holding/order history remains for each idempotency key/event.
3. Ambiguous failures are recoverable through inspection/reconciliation rather than blind replay.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Prove order, wallet, holding, reservation, settlement, and automation idempotency under retry and concurrency**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Duplicate and concurrent order/reserve/commit/release/settle/alert/auto-sell/SIP requests are exercised with controlled timeouts and retries. Exactly one valid business outcome and reconciled ledger/holding/order history remains for each idempotency key/event.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### SYS-US-004 — Verify the uniform audit envelope, redaction, retention hooks, and correlation across all services

- **Sprint / status:** Sprint 10 / To Do
- **Owner(s):** Entire backend team
- **Owning service:** All domain services
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-011; all service audit-producing stories
- **Traceability:** PRD 11, 15, 17.5–17.6

**User story:** As a release team, I want the team to verify the uniform audit envelope, redaction, retention hooks, and correlation across all services, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Required audit-producing stories emit the same versioned envelope with actor/service, action, target, time, outcome and correlation.
2. Samples prove passwords/tokens/OTPs/KYC/full bank/secrets are absent and retention hooks are configured.
3. A cross-service scenario is traceable through correlation without any service writing another audit table.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Verify the uniform audit envelope, redaction, retention hooks, and correlation across all services**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Required audit-producing stories emit the same versioned envelope with actor/service, action, target, time, outcome and correlation. Samples prove passwords/tokens/OTPs/KYC/full bank/secrets are absent and retention hooks are configured.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### SYS-US-005 — Run OWASP-focused authorization, file upload, session, rate-limit, masking, and secrets checks

- **Sprint / status:** Sprint 10 / To Do
- **Owner(s):** Akshay, Naveen; entire team
- **Owning service:** All applications
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-007; ID-US-010; PF-US-014; FE-US-001
- **Traceability:** PRD 11, 15, 17.5–17.6

**User story:** As a release team, I want the team to run OWASP-focused authorization, file upload, session, rate-limit, masking, and secrets checks, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Automated/manual tests cover broken access control/IDOR, injection, session/CSRF abuse, rate limits, upload validation/path traversal and secret exposure.
2. Profile/KYC/stock upload routes enforce type/content/size/storage authorization and private KYC retrieval.
3. Critical/high findings block release until fixed/retested; evidence is sanitized.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Run OWASP-focused authorization, file upload, session, rate-limit, masking, and secrets checks**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Automated/manual tests cover broken access control/IDOR, injection, session/CSRF abuse, rate limits, upload validation/path traversal and secret exposure. Profile/KYC/stock upload routes enforce type/content/size/storage authorization and private KYC retrieval.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### SYS-US-003 — Validate price and notification channel reconnect, stale, degraded, and polling fallback behavior

- **Sprint / status:** Sprint 10 / To Do
- **Owner(s):** Akshay, Aparna, Pallav; Nandini, Harsha
- **Owning service:** Frontend / Market / Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** MD-US-011; TR-US-021; FE-US-001; future Notification contract mock
- **Traceability:** PRD 11, 15, 17.5–17.6

**User story:** As a release team, I want the team to validate price and notification channel reconnect, stale, degraded, and polling fallback behavior, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Price and notification channels are tested for valid connect, disconnect, bounded reconnect, stale detection and polling/manual fallback.
2. Multi-stock views maintain one connection with distinct visible IDs and remove obsolete subscriptions; notification tickets reject missing/expired/reused/cross-user use.
3. Channel loss never performs or duplicates an order, wallet or automation mutation.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Validate price and notification channel reconnect, stale, degraded, and polling fallback behavior**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Price and notification channels are tested for valid connect, disconnect, bounded reconnect, stale detection and polling/manual fallback. Multi-stock views maintain one connection with distinct visible IDs and remove obsolete subscriptions; notification tickets reject missing/expired/reused/cross-user use.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### SYS-US-008 — Validate finalized five-minute persistence, Redis active-display state, restart recovery, and consistency with persisted history

- **Sprint / status:** Sprint 10 / To Do
- **Owner(s):** Aparna, Nandini; Akshay
- **Owning service:** Market Data / System
- **Priority / estimate:** High / 8 points
- **Dependencies:** MD-US-016; MD-US-017; MD-US-013; SYS-US-003
- **Traceability:** PRD 11, 15, 17.5–17.6

**User story:** As a release team, I want the team to validate finalized five-minute OHLCV persistence, Redis active-display state, restart recovery, and consistency with persisted history, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Deterministic provider-candle fixtures prove finalized open/high/low/close/volume persistence, correction, deduplication and concurrent upsert behavior.
2. Selected-stock tick fixtures prove Redis active-display-candle TTL, duplicate/out-of-order handling and rebuild from finalized provider data without writing every tick to PostgreSQL.
3. Finalized history, Redis freshness/rebuild evidence, outbox records and Market audit evidence reconcile by stock/interval/source/correlation.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Validate finalized five-minute persistence, Redis active-display state, restart recovery, and consistency with persisted history**; resolve the provider interval, TTL, rebuild, and audit evidence before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Provider-candle fixtures prove finalized OHLCV persistence, correction, deduplication and concurrent upsert behavior; selected-stock tick fixtures prove Redis active-display TTL/rebuild behavior without writing every tick to PostgreSQL.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### SYS-US-006 — Run performance, load, backup, restore, and failure-recovery validation

- **Sprint / status:** Sprint 11 / To Do
- **Owner(s):** Entire team
- **Owning service:** All applications
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-010; PLAT-012; PF-US-015; agreed load baseline
- **Traceability:** PRD 11, 15, 17.5–17.6

**User story:** As a release team, I want the team to run performance, load, backup, restore, and failure-recovery validation, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Representative load meets PRD p95/read, dashboard, order-response and real-time latency targets with documented dataset/topology.
2. Database/provider/service/job failures prove bounded retry, degraded behavior, restart recovery and no financial corruption.
3. Backup and restore recreate schemas/business state with reconciliation checks and measured recovery evidence.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Run performance, load, backup, restore, and failure-recovery validation**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Representative load meets PRD p95/read, dashboard, order-response and real-time latency targets with documented dataset/topology. Database/provider/service/job failures prove bounded retry, degraded behavior, restart recovery and no financial corruption.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### SYS-US-007 — Rehearse migrations, rollback, API compatibility, containers, smoke tests, and acceptance evidence

- **Sprint / status:** Sprint 11 / To Do
- **Owner(s):** Entire team
- **Owning service:** All applications
- **Priority / estimate:** Medium / 5 points
- **Dependencies:** PLAT-013; SYS-US-001 through SYS-US-006
- **Traceability:** PRD 11, 15, 17.5–17.6

**User story:** As a release team, I want the team to rehearse migrations, rollback, API compatibility, containers, smoke tests, and acceptance evidence, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Release rehearsal applies clean and upgrade migrations, deploys compatible containers, runs smoke/acceptance gates and records exact versions.
2. Rollback/backout is executed or proven for code/config/schema changes without violating data ownership or losing committed records.
3. Release evidence, known limitations, operational contacts and go/no-go criteria are complete and reproducible.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Rehearse migrations, rollback, API compatibility, containers, smoke tests, and acceptance evidence**; resolve every dependency before implementation.
- [ ] T2 — Platform configuration: implement environment-safe configuration and a minimal local/test setup; document defaults, health behavior and rollback/removal steps.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Release rehearsal applies clean and upgrade migrations, deploys compatible containers, runs smoke/acceptance gates and records exact versions. Rollback/backout is executed or proven for code/config/schema changes without violating data ownership or losing committed records.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.24 Market AI Assistant

### FUT-AI-002 — Implement question API, advisory safety, rate limits, disclaimers, and uniform audit-log emission

- **Sprint / status:** Future cycle / To Do
- **Owner(s):** Proposed: Aparna, Akshay
- **Owning service:** Market AI / Frontend
- **Priority / estimate:** High / 8 points
- **Dependencies:** FUT-AI-001; PLAT-003; PLAT-010; PLAT-011
- **Traceability:** PRD 6.14, 11.3–11.4, 17.4–17.6
- **Release blocker:** PRD 13.1 classifies this capability as initial-release scope; resolve D-01/D-02 before committing the release plan.

**User story:** As a authenticated investor, I want the platform to implement question API, advisory safety, rate limits, disclaimers, and uniform audit-log emission, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. The question API accepts supported market/portfolio questions, rate-limits abuse and uses only permitted user-authorized context.
2. Answers distinguish sourced facts, calculations and uncertainty, include an advisory disclaimer, and safely refuse unsupported/privacy-invasive/action requests.
3. AI cannot place orders, move funds or change KYC/admin state; request/outcome audit data is redacted and provider failure returns a clear limitation.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Implement question API, advisory safety, rate limits, disclaimers, and uniform audit-log emission**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: The question API accepts supported market/portfolio questions, rate-limits abuse and uses only permitted user-authorized context. Answers distinguish sourced facts, calculations and uncertainty, include an advisory disclaimer, and safely refuse unsupported/privacy-invasive/action requests.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### FUT-AI-001 — Implement read-only approved market-context adapter with no owned write schema

- **Sprint / status:** Future cycle / To Do
- **Owner(s):** Proposed: Aparna, Nandini
- **Owning service:** Market AI / Market Data
- **Priority / estimate:** High / 8 points
- **Dependencies:** MD-US-005; MD-US-008; versioned read-only contract
- **Traceability:** PRD 6.14, 11.3–11.4, 17.4–17.6
- **Release blocker:** PRD 13.1 classifies this capability as initial-release scope; resolve D-01/D-02 before committing the release plan.

**User story:** As a authenticated investor, I want the platform to implement read-only approved market-context adapter with no owned write schema, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Market AI reads only the approved versioned Market context contract and optional user-authorized Portfolio context—never another service schema directly.
2. The adapter is read-only, owns no write schema and returns source/freshness/absence metadata without fabricating values.
3. Provider or dependency failure degrades only the assistant and never blocks core market/trading flows.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Implement read-only approved market-context adapter with no owned write schema**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Market AI reads only the approved versioned Market context contract and optional user-authorized Portfolio context—never another service schema directly. The adapter is read-only, owns no write schema and returns source/freshness/absence metadata without fabricating values.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

## 4.25 Notification Delivery

### FUT-NOTIF-001 — Implement notification_delivery schema and idempotent internal delivery inbox

- **Sprint / status:** Future cycle / To Do
- **Owner(s):** Proposed: Harsha, Pallav
- **Owning service:** Notification
- **Priority / estimate:** High / 8 points
- **Dependencies:** PLAT-009; ID-US-020; TR-US-016; TR-US-022
- **Traceability:** PRD 6.4, 6.12, 11.2, 17.4–17.6
- **Release blocker:** PRD 13.1 classifies this capability as initial-release scope; resolve D-01/D-02 before committing the release plan.

**User story:** As a authenticated user and notification platform, I want the platform to implement notification_delivery schema and idempotent internal delivery inbox, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Notification owns notification/delivery/inbox records in notification_delivery and consumes only authenticated versioned internal events.
2. An event ID is accepted once per consumer; retry/replay cannot create duplicate user notifications.
3. Unsupported versions, poison events and transient failures have bounded retry, failed inspection and safe payload logging.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Implement notification_delivery schema and idempotent internal delivery inbox**; resolve every dependency before implementation.
- [ ] T2 — Data model: add the owning-schema migration, constraints, indexes, precision/status fields and repository queries; include forward/rollback notes and representative fixtures.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Notification owns notification/delivery/inbox records in notification_delivery and consumes only authenticated versioned internal events. An event ID is accepted once per consumer; retry/replay cannot create duplicate user notifications.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — Operations: add safe structured logs, metrics/health or job evidence, audit events where required, and operator-visible failed/retry/replay information without sensitive payloads.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### FUT-NOTIF-002 — Implement notification API, unread state, single-use tickets, and native WebSocket

- **Sprint / status:** Future cycle / To Do
- **Owner(s):** Proposed: Akshay, Naveen, Pallav
- **Owning service:** Notification / Frontend
- **Priority / estimate:** High / 8 points
- **Dependencies:** FUT-NOTIF-001; ID-US-002; PLAT-008
- **Traceability:** PRD 6.4, 6.12, 11.2, 17.4–17.6
- **Release blocker:** PRD 13.1 classifies this capability as initial-release scope; resolve D-01/D-02 before committing the release plan.

**User story:** As a authenticated user and notification platform, I want the platform to implement notification API, unread state, single-use tickets, and native WebSocket, so that this capability works consistently across its owning service and dependent workflows.

**Acceptance criteria**

1. Users can list bounded notifications, unread-only results/count, mark one/all read and delete where permitted, with strict ownership.
2. An authenticated REST call issues a short-lived single-use user-bound WebSocket ticket; missing, expired, reused or cross-user tickets are rejected.
3. A separate native notification WebSocket delivers safe events with connected/reconnecting/disconnected states and polling/manual-refresh fallback.

**Implementation tasks**

- [ ] T1 — Contract and decisions: define the boundary, inputs/outputs, error codes, ownership and exclusions for **Implement notification API, unread state, single-use tickets, and native WebSocket**; resolve every dependency before implementation.
- [ ] T2 — Design assets: finalize the affected component/data-flow design, versioned interfaces, test data and review checklist; mark non-applicable persistence explicitly.
- [ ] T3 — Implementation: implement the domain/application behavior for the story, including these core rules: Users can list bounded notifications, unread-only results/count, mark one/all read and delete where permitted, with strict ownership. An authenticated REST call issues a short-lived single-use user-bound WebSocket ticket; missing, expired, reused or cross-user tickets are rejected.
- [ ] T4 — Integration and failure handling: connect only through approved Gateway/internal REST/outbox contracts; implement authorization, validation, idempotency or safe retry, correlation and dependency-degraded behavior as applicable.
- [ ] T5 — User experience: wire the approved API into the React flow and cover loading, empty, validation, unauthorized, stale/degraded, success and recoverable-error states with responsive accessible behavior.
- [ ] T6 — Verification: add unit tests for business rules plus applicable repository, security, contract, concurrency/idempotency and end-to-end tests; link evidence to every acceptance criterion.

### MD-US-018 - Maintain shared provider symbol subscriptions for display and execution

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Priority / estimate:** High / 5 points
- **Dependencies:** MD-US-011; provider WebSocket contract

**Acceptance criteria**

1. Market Data maintains one shared provider WebSocket connection and subscribes to the union of browser display and Trading execution provider symbols.
2. Each provider symbol has separate display and execution subscriber counts; removing the last browser viewer never removes an active Trading execution subscription.
3. Provider disconnect/reconnect resubscribes the complete active union with bounded backoff and exposes stale status without writing ticks to PostgreSQL.

### MD-US-019 - Deliver authenticated realtime execution prices and Redis snapshots

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Aparna, Nandini; Harsha, Pallav
- **Owning service:** Market Data / Trading
- **Priority / estimate:** High / 8 points
- **Dependencies:** MD-US-018; Redis cache/coordination contract; authenticated internal contract

**Acceptance criteria**

1. Market Data delivers normalized low-latency `market-data.realtime-price.updated` events to authenticated Trading execution subscribers, independently of browser delivery.
2. Registration and reconnect provide the latest `quote:latest:{stock_id}` snapshot for initial synchronization/recovery; Redis loss falls back to bounded provider/service recovery and is not treated as durable delivery.
3. The contract covers sequence/freshness, stale and disconnected feeds, gaps, and resubscription; no individual WebSocket tick is persisted to PostgreSQL.

### TR-US-023 - Register and remove Trading execution subscriptions for active rules

- **Sprint / status:** Sprint 5 / To Do
- **Owner(s):** Harsha, Pallav
- **Owning service:** Trading
- **Priority / estimate:** High / 5 points
- **Dependencies:** MD-US-019; TR-US-018; TR-US-019

**Acceptance criteria**

1. Trading registers a stock/provider symbol when at least one active stop-loss or auto-sell rule requires monitoring and removes it when no active rule remains.
2. Registration/removal is authenticated, idempotent, restart-safe, and independent of browser display subscriptions or user page visibility.
3. Trading records subscription state and handles Market Data rejection, disconnect, stale data, and recovery without creating duplicate monitoring workers.

### TR-US-024 - Evaluate stop-loss and auto-sell from realtime prices with execution safety

- **Sprint / status:** Sprint 9 / To Do
- **Owner(s):** Harsha, Pallav; Chaitanya, Aishwarya
- **Owning service:** Trading / Portfolio
- **Priority / estimate:** High / 8 points
- **Dependencies:** TR-US-023; TR-US-021; TR-US-019; PF-US-003

**Acceptance criteria**

1. Trading alone evaluates active stop-loss and auto-sell rules from authenticated realtime prices and creates orders through the standard validated sell path.
2. Duplicate, replayed, concurrent, or gap-recovered prices produce at most one valid trigger/order per idempotency policy.
3. Stale feeds, disconnects, missing/out-of-order prices, and price gaps fail safe; slippage and execution-price differences are recorded and handled by the approved rule policy.

### PF-US-016 - Read Market Data valuations through authenticated internal REST

- **Sprint / status:** Sprint 6 / To Do
- **Owner(s):** Chaitanya, Aishwarya
- **Owning service:** Portfolio / Market Data
- **Priority / estimate:** High / 3 points
- **Dependencies:** PF-US-007; MD-US-003; authenticated internal REST contract

**Acceptance criteria**

1. Portfolio requests latest valuation prices from Market Data through authenticated internal REST and receives valuation timestamps and freshness.
2. Portfolio never reads the Market Data database or Redis directly and does not require a tick-level stream in v1.
3. Missing, stale, or unavailable prices remain explicit and never become zero; valuation behavior is covered by contract tests.

## 5. Cross-service integration sequence

1. Freeze ERD/service ownership, repository/spec baseline, error/audit/event contracts and Gateway/security conventions.
2. Establish the schema/package foundation contracts and implementation boundary; database foundation and dedicated feature packages remain future implementation work.
3. Implement the provider adapter, then shared provider subscriptions with separate display and execution counts.
4. Establish the authenticated Trading WebSocket and its subscribe/unsubscribe lifecycle.
5. Add Redis snapshot synchronization, sequence-gap recovery, stale-feed handling, and duplicate-trigger protection.
6. Implement finalized five-minute candle persistence and the transactional outbox; this remains separate from tick-level execution.
7. Implement indicators and rankings, followed by the authenticated Portfolio REST valuation reads.
8. Complete tests for contracts, recovery, freshness, execution safety, outbox delivery, indicators, rankings and valuation behavior.
5. Implement execution/fill plus Portfolio buy/sell commit/reconciliation, followed by cancellation and settlement.
6. Complete holdings/P&L/wallet/ledger read models and integrate the four demo frontends into the main React application.
7. Complete KYC admin decisions and KYC gating; then general admin user/stock/system-health operations.
8. Complete watchlists, alerts, auto-sell and SIP using the standard order and Portfolio paths—no separate money mutation path.
9. Bring Notification and Market AI into a release sprint if the approved PRD remains unchanged; then complete end-to-end notification/AI acceptance.
10. Run invariant, security, real-time fallback, active-display-candle, performance, recovery and release-rehearsal gates before acceptance.

## 6. Release acceptance checklist

- [ ] All D-01–D-09 decisions are recorded and reflected in the PRD/backlog/sprint plan.
- [ ] Every story planned for release meets the shared Definition of Ready and Definition of Done.
- [ ] Register → login → KYC → admin decision → trading eligibility works end to end.
- [ ] Valid buy and sell update order, reservation, wallet, ledger, holdings, P&L and settlement exactly once.
- [ ] Invalid/unauthorized/duplicate/concurrent requests produce no forbidden or partial side effects.
- [ ] Market search/detail/history/indicators/Strong Buy Today are deterministic, timestamped and freshness-aware.
- [ ] Market chart ranges use only `1D`, `5D`, `1M`, `1Y`, and `5Y` with the approved provider mappings; Redis cache loss rebuilds from durable/provider sources.
- [ ] Multi-stock and notification WebSocket contracts pass connection, ticket, reconnect, unsubscribe, stale and fallback tests.
- [ ] Browser display subscriptions remain separate from Trading execution subscriptions; execution continues without viewers; Redis snapshot recovery, stale/gap/slippage handling, and finalized-candle outbox separation are evidenced.
- [ ] Watchlist, alert, auto-sell and SIP ownership/idempotency tests pass and automation reuses standard order validation.
- [ ] Admin routes reject non-admins; private KYC, bank, profile, report and notification data reject cross-user access.
- [ ] No plaintext secrets/sensitive log data or unapproved Kafka/RabbitMQ/Redis dependency exists.
- [ ] Performance, backup/restore, migration/rollback, browser/responsive and WCAG evidence is attached.

## 7. Source notes

- Product baseline: `PROJECT-REQUIREMENTS(1).md`, version 1.3, approved 2026-08-13.
- Scheduling/ownership baseline: `User_Story_Tracker.xlsx`, Backlog sheet rows 9–124 and Epic Index sheet.
- Where the two sources conflict, Section 1 records the conflict; implementation must not silently choose one source.
