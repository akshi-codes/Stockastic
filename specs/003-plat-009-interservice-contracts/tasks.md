# Tasks: PLAT-009 — Authenticated Inter-Service Contracts

**Input**: Design documents from `specs/003-plat-009-interservice-contracts/`

**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [quickstart.md](quickstart.md), [internal communication contract](contracts/plat-009-internal-communication-v1.md), and `contracts/platform/fixtures/plat-009/delivery-envelope-v1.json`

**Tests**: Included because the specification explicitly requires contract, security, integration, failure-path, concurrency/idempotency, ownership, compatibility, and redaction evidence.

**Organization**: Tasks are grouped by user story. Each story has an independent test criterion and can be delivered after the foundational boundary work.

## Phase 1: Setup (Shared Contract Fixtures)

**Purpose**: Establish non-sensitive shared inputs and the repository-facing contract map without adding a runtime, broker, endpoint, event name, table name, or business rule.

- [X] T001 Create the PLAT-009 fixture map and ownership rules in `contracts/platform/fixtures/plat-009/README.md`, linking each fixture category to the approved feature contract and prohibiting credentials, new routes, new event names, shared tables, and restricted payloads.
- [X] T002 [P] Add non-sensitive service-token claim fixtures for valid, expired, wrong-audience, wrong-type, wrong-caller, and insufficient-scope cases in `contracts/platform/fixtures/plat-009/service-token-claims.json`.
- [X] T003 [P] Add correlation, absolute-deadline, contract-version, idempotency, safe-error, and unknown-field cases in `contracts/platform/fixtures/plat-009/internal-boundary-cases.json`.
- [X] T004 [P] Add compatibility, delivery, duplicate, replay, lost-acknowledgement, retry, redaction, and versioned-envelope scenario identifiers in `contracts/platform/fixtures/plat-009/delivery-scenarios.json` and `contracts/platform/fixtures/plat-009/delivery-envelope-v1.json` without embedding secrets or unapproved business payloads.
- [X] T005 Document the service-local Maven commands, PostgreSQL/Compose integration prerequisite, fixture ownership, and evidence outputs in `contracts/platform/fixtures/plat-009/README.md`.

---

## Phase 2: Foundational (Blocking Boundary Work)

**Purpose**: Establish the receiver-side security, request-context, ownership, and safe-diagnostics foundation required by all user stories.

**⚠️ CRITICAL**: User-story implementation must not begin until these boundary decisions and fixtures are available.

- [ ] T006 [P] Align service-token issuer/receiver configuration with the approved claims, audiences, caller allowlists, scopes, operation permissions, and runtime-injected secrets in `services/identity-service/src/main/java/com/stockastic/identity/config/JwtIssuerConfig.java`, `services/identity-service/src/main/java/com/stockastic/identity/config/JwtIssuerProperties.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/config/InternalServiceAuthenticationProperties.java`, `services/portfolio-service/src/main/java/com/stockastic/portfolio/config/InternalServiceAuthenticationProperties.java`, and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/InternalServiceAuthenticationProperties.java`.
- [ ] T007 [P] Define owner-local handling for `X-Correlation-Id`, absolute `X-Deadline-At`, `Contract-Version`, and mutation idempotency metadata using the existing filters and properties in `services/identity-service/src/main/java/com/stockastic/identity/config/CorrelationIdFilter.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/config/CorrelationIdFilter.java`, `services/portfolio-service/src/main/java/com/stockastic/portfolio/config/CorrelationIdFilter.java`, and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/CorrelationIdFilter.java`.
- [ ] T008 [P] Align safe error-envelope and failure-classification handling in `services/identity-service/src/main/java/com/stockastic/identity/exception/GlobalExceptionHandler.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/exception/GlobalExceptionHandler.java`, `services/portfolio-service/src/main/java/com/stockastic/portfolio/exception/GlobalExceptionHandler.java`, and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/exception/GlobalExceptionHandler.java` without exposing credentials or restricted payloads.
- [ ] T009 [P] Extend owner-local audit redaction and correlation coverage in `services/identity-service/src/main/java/com/stockastic/identity/audit/AuditRedactor.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/audit/AuditRedactor.java`, `services/portfolio-service/src/main/java/com/stockastic/portfolio/audit/AuditRedactor.java`, and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/audit/AuditRedactor.java` for tokens, Basic credentials, authorization material, secrets, and restricted delivery fields.
- [ ] T010 [P] Map Service Registry discovery usage and failure classification to `services/portfolio-service/src/main/java/com/stockastic/portfolio/config/ServiceDiscoveryProperties.java`, `services/portfolio-service/src/main/java/com/stockastic/portfolio/config/ServiceProperties.java`, `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/ServiceProperties.java`, and the existing Market Data service configuration, while keeping receiver authentication independent of discovery.
- [X] T011 Review `contracts/platform/internal-service-auth-v1.md`, `contracts/project-level-contracts.md`, the four service contracts, `contracts/index.md`, and `specs/003-plat-009-interservice-contracts/contracts/plat-009-internal-communication-v1.md`; record the approved A1-A3 durable-delivery ingress, `DeliveryEnvelopeV1`, producer/consumer ownership, event/DTO identities, and retry/inspection/replay bounds in the feature fixture and data model without inferring additional endpoints, events, tables, or business rules.
- [ ] T012 Run the existing unit/contract test commands for Identity, Market Data, Portfolio, Trading, and API Gateway from `specs/003-plat-009-interservice-contracts/quickstart.md` to establish the pre-implementation baseline.

**Checkpoint**: The service boundary rules, fixture inputs, safe diagnostics, discovery dependency, and no-invention guard are ready for story work.

---

## Phase 3: User Story 1 — Call an Authenticated Internal Service (Priority: P1) 🎯 MVP

**Goal**: Allow a configured service to invoke an approved internal boundary with independently validated service identity, versioned DTOs, correlation/deadline context, idempotency where required, and safe errors.

**Independent Test**: Issue a valid and invalid internal request through a contract-test receiver and demonstrate token issuance, receiver validation, caller authorization, version/DTO validation, correlation/deadline propagation, idempotency behavior, Gateway exclusion, and safe rejection without a domain effect.

### Tests for User Story 1

- [ ] T013 [P] [US1] Extend the Identity issuer contract cases in `services/identity-service/src/test/java/com/stockastic/identity/JwtIssuerControllerTest.java` and `services/identity-service/src/test/java/com/stockastic/identity/IdentitySecurityContractTest.java` for the approved short-lived service-token shape, runtime-injected Basic credentials, claim validation, and non-Gateway exposure.
- [ ] T014 [P] [US1] Extend receiver authentication tests in `services/market-data-service/src/test/java/com/stockastic/marketdata/config/InternalServiceAuthenticationFilterTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/config/InternalServiceAuthenticationFilterTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice/config/InternalServiceAuthenticationFilterTest.java` for missing, malformed, expired, wrong-audience, wrong-type, wrong-caller, and insufficient-scope tokens.
- [ ] T015 [P] [US1] Add fixture-driven internal boundary contract tests in `services/identity-service/src/test/java/com/stockastic/identity/contract/RestContractTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/contract/PortfolioAccountWalletInternalContractTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/InternalBoundaryContractTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice` for headers, version, DTO rejection, correlation, deadline, idempotency, and safe errors.
- [ ] T016 [P] [US1] Extend Gateway boundary tests in `services/api-gateway/src/test/java/com/stockastic/gateway/GatewayRouteContractTest.java`, `services/api-gateway/src/test/java/com/stockastic/gateway/InternalServiceTokenWebFilterTest.java`, and `services/api-gateway/src/test/java/com/stockastic/gateway/GatewaySecurityContractTest.java` to prove `/internal/v1/**` is not a browser/public Gateway substitute and the Identity token endpoint remains excluded.
- [ ] T017 [P] [US1] Add correlation/deadline propagation and redaction assertions to `services/identity-service/src/test/java/com/stockastic/identity/config/IdentityBoundaryFilterTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/audit/AuditCorrelationTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/config/CorrelationIdFilterTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice/audit/AuditCorrelationTest.java`.

### Implementation for User Story 1

- [ ] T018 [US1] Complete the approved service-token issuance and claim validation in `services/identity-service/src/main/java/com/stockastic/identity/controller/JwtIssuerController.java`, `services/identity-service/src/main/java/com/stockastic/identity/config/JwtIssuerConfig.java`, and `services/identity-service/src/main/java/com/stockastic/identity/config/InternalServiceAuthenticationProperties.java` without logging credentials or token material.
- [ ] T019 [P] [US1] Complete receiver-side service authentication, caller allowlists, operation permissions, request-context propagation, and safe errors in `services/market-data-service/src/main/java/com/stockastic/marketdata/config/SecurityConfig.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/config/InternalServiceAuthenticationFilter.java`, and `services/market-data-service/src/main/java/com/stockastic/marketdata/config/CorrelationIdFilter.java`.
- [ ] T020 [P] [US1] Complete receiver-side service authentication, caller allowlists, operation permissions, request-context propagation, and safe errors in `services/portfolio-service/src/main/java/com/stockastic/portfolio/config/SecurityConfig.java`, `services/portfolio-service/src/main/java/com/stockastic/portfolio/config/InternalServiceAuthenticationFilter.java`, and `services/portfolio-service/src/main/java/com/stockastic/portfolio/config/CorrelationIdFilter.java`.
- [ ] T021 [P] [US1] Complete receiver-side service authentication, caller allowlists, operation permissions, request-context propagation, and safe errors in `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/SecurityConfig.java`, `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/InternalServiceAuthenticationFilter.java`, and `../../services/trading-service/src/main/java/com/stockastic/tradingservice/config/CorrelationIdFilter.java`.
- [ ] T022 [US1] Add a service-to-service integration path using runtime-injected test credentials and Service Registry discovery in `services/identity-service/src/test/java/com/stockastic/identity/IdentityServicePostgresIntegrationTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/MarketDataIntegrationTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/PortfolioServicePostgresIntegrationTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice/TradingServiceIntegrationTest.java`, proving that valid requests reach the receiver and invalid requests have no domain effect.

**Checkpoint**: User Story 1 is independently usable and proves authenticated internal communication without Gateway or frontend substitution.

---

## Phase 4: User Story 2 — Deliver a Versioned Durable Event Safely (Priority: P1)

**Goal**: Provide producer-owned atomic outbox behavior, shared fixture-driven consumer validation/deduplication evidence, and consumer-owned inbox claim/retry/replay behavior only for explicitly approved production consumers, through authenticated internal REST without a broker or cross-schema writes.

**Independent Test**: Interrupt a fixture-driven producer transaction and delivery at each state transition, then exercise the deterministic test-only consumer harness for envelope validation, retry, replay, duplicate delivery, acknowledgement loss, restart, and failure inspection while proving one observable test effect and safe redaction; no production consumer is created without approval.

### Tests for User Story 2

- [ ] T023 [P] [US2] Add producer atomicity and rollback tests for the approved Market Data finalized-candle outbox in `services/market-data-service/src/test/java/com/stockastic/marketdata/delivery/MarketDataOutboxDeliveryTest.java` and `contracts/platform/fixtures/plat-009/delivery-scenarios.json`, proving domain work plus outbox intent commits together or neither commits; do not create Portfolio or Trading outboxes without an approved producer mapping.
- [X] T024 [P] [US2] Implement the deterministic test-only consumer harness in `frontend/tests/contract/plat009DeliveryHarness.test.js`, using `contracts/platform/fixtures/plat-009/delivery-envelope-v1.json` and `contracts/platform/fixtures/plat-009/delivery-scenarios.json` as shared inputs; run it from `frontend` with `npm test -- --run tests/contract/plat009DeliveryHarness.test.js`. It must validate `DeliveryEnvelopeV1`, event type, source, route/destination identity, destination, schema version, and payload, deduplicate by `(eventId, schemaVersion)`, produce one observable test business effect, and prove duplicate delivery and approved replay produce no second effect. Do not create a production endpoint, production domain consumer, database, schema, broker, or consumer for `MARKET_5M_CANDLE_CLOSED`.
- [ ] T025 [P] [US2] Add transient/business/ambiguous/expired failure classification, maximum-five-attempt and exact 1-second/5-second/30-second/2-minute/5-minute backoff assertions, deadline enforcement, restart recovery, 100-record inspection-page bounds, one-event replay actions, maximum-three-replay-attempt bounds, and retry-exhaustion cases unconditionally for Market Data's approved producer outbox in `services/market-data-service/src/test/java/com/stockastic/marketdata/delivery/MarketDataDeliveryFailureTest.java` and for the deterministic test-only consumer harness through `contracts/platform/fixtures/plat-009/delivery-scenarios.json`. Add `PortfolioDeliveryFailureTest.java` or `TradingDeliveryFailureTest.java` coverage only after a future approved production-consumer mapping exists; do not create unconditional Portfolio or Trading delivery workers, inspection controls, replay controls, or delivery-failure tests.
- [ ] T026 [P] [US2] Add authorized inspection/replay, test-harness duplicate/replay, append-only audit-field, audit-order, and redaction cases to the approved Market Data producer delivery tests, `contracts/platform/fixtures/plat-009/delivery-envelope-v1.json`, and the applicable audit redactor tests in `services/market-data-service/src/test/java/com/stockastic/marketdata/audit/AuditRedactorTest.java`; add production consumer controls only after an approved consumer exists, covering actor, action, target, timestamp, outcome, correlation ID, and schema version without unconditional Portfolio/Trading replay controls.

### Implementation for User Story 2

- [X] T027 [P] [US2] Define Market Data's owner-local producer outbox record, repository/transaction adapter, attempt metadata, and worker under `services/market-data-service/src/main/java/com/stockastic/marketdata/delivery/` and owner-selected migrations under `services/market-data-service/src/main/resources/db/migration/` for finalized-candle events only; do not route realtime execution ticks through the outbox and do not name or write another service's schema.
- [X] T028 [P] [US2] Define Portfolio's owner-local inbox/claim/deduplication records, repositories/transaction adapters, and worker under `services/portfolio-service/src/main/java/com/stockastic/portfolio/delivery/` and owner-selected migrations under `services/portfolio-service/src/main/resources/db/migration/` only for a separately approved durable consumer flow; deferred as not applicable because no approved Portfolio production consumer mapping exists; keep Trading reservation ingress/state in the existing Portfolio reservation package and do not move reservation business rules into PLAT-009.
- [X] T029 [P] [US2] Define Trading's owner-local delivery records, repositories/transaction adapters, claim state, and worker under `../../services/trading-service/src/main/java/com/stockastic/tradingservice` only for an explicitly approved durable flow; deferred as not applicable because no approved Trading production consumer mapping exists; do not create outbox delivery for Market Data realtime WebSocket ticks and do not write Portfolio or Market Data storage.
- [X] T030 [US2] Record and test the approved consumer-owned ingress contract in `contracts/platform/fixtures/plat-009/delivery-envelope-v1.json` and `specs/003-plat-009-interservice-contracts/data-model.md`: `POST /internal/v1/{consumer}/inbox/events`, `DeliveryEnvelopeV1`, required `X-Internal-Service-Token`/`X-Correlation-Id`/`X-Deadline-At` headers, safe acknowledgement fields `eventId`/`schemaVersion`/`correlationId`/`acceptedAtUtc`/delivery status, public Gateway/browser exclusion, route-consumer mismatch, envelope-destination mismatch, and route/envelope disagreement as non-retryable no-effect cases.
- [ ] T031 [US2] Implement safe local claim, attempt recording, maximum-five-attempt delivery with 1-second/5-second/30-second/2-minute/5-minute backoff, absolute-deadline stop, 100-record inspection pages, one-event replay actions capped at 3 attempts per event, restart recovery, and transient/business classification for the approved Market Data finalized-candle producer under `services/market-data-service/src/main/java/com/stockastic/marketdata/delivery/`; implement no consumer worker until an approved consumer is explicitly defined.
- [X] T032 [US2] Implement authorized failure inspection and audited replay controls for Market Data's approved producer outbox under `services/market-data-service/src/main/java/com/stockastic/marketdata/delivery/`, and exercise shared fixture-driven delivery/replay cases under `contracts/platform/fixtures/plat-009/`; add production consumer controls only when an approved production consumer exists, with no unconditional Portfolio/Trading replay or inspection controls.
- [ ] T033 [US2] Add PostgreSQL/Compose integration coverage for Market Data atomic outbox persistence, worker restart, competing claims, dependency outage, retry exhaustion, destination mismatch, and no-cross-schema access in `services/market-data-service/src/test/java/com/stockastic/marketdata/MarketDataIntegrationTest.java`; execute `frontend/tests/contract/plat009DeliveryHarness.test.js` from `frontend` with `npm test -- --run tests/contract/plat009DeliveryHarness.test.js` for claim/replay/lost-acknowledgement evidence, and add production consumer integration only after an approved consumer mapping exists.

**Checkpoint**: User Story 2 is independently recoverable, inspectable, replayable, and deduplicated through the approved Market Data producer flow and deterministic test-only consumer harness without a broker or shared delivery database; production consumer work remains conditional.

---

## Phase 5: User Story 3 — Complete Trading, Portfolio, and Market Data Integration (Priority: P1)

**Goal**: Implement the approved Market Data valuation read, Trading-to-Portfolio reservation communication, and authenticated Market Data execution/monitoring coordination while preserving owner-authoritative outcomes.

**Independent Test**: Run contract and integration fixtures for valuation, reserve/state/commit/release/reconcile, and Market Data coordination with duplicate, timeout, unavailable, stale, ambiguous, and recovery cases.

### Tests for User Story 3

- [X] T034 [P] [US3] Add Market Data valuation contract tests under `services/market-data-service/src/test/java/com/stockastic/marketdata/contract/MarketValuationContractTest.java` for `POST /internal/v1/market/valuations`, `MarketValuationRequestV1`, `MarketValuationResponseV1`, Portfolio-only authorization, unknown-field rejection, nullable price, freshness, and safe reason fields.
- [ ] T035 [P] [US3] Add Portfolio valuation client contract and integration tests under `services/portfolio-service/src/test/java/com/stockastic/portfolio/contract/MarketDataValuationClientContractTest.java` and `services/portfolio-service/src/test/java/com/stockastic/portfolio/integration/MarketDataValuationIntegrationTest.java` for correlation, unchanged deadline, `Contract-Version: 1`, unavailable prices, and no direct Market Data PostgreSQL/Redis access.
- [X] T036 [P] [US3] Add Trading-to-Portfolio reservation contract tests under `../../services/trading-service/src/test/java/com/stockastic/tradingservice/contract/PortfolioReservationContractTest.java` for the six approved routes, operation-scoped idempotency, Portfolio-authoritative outcomes, and no cross-service writes.
- [ ] T037 [P] [US3] Add Trading/Market Data execution-path tests under `../../services/trading-service/src/test/java/com/stockastic/tradingservice/contract/MarketDataExecutionContractTest.java` for the approved authenticated execution WebSocket, `market-data.realtime-price.updated`, subscription lifecycle, sequence/recovery behavior, proof that realtime ticks bypass the outbox, and separation from browser display events.
- [ ] T038 [P] [US3] Add duplicate, timeout, unavailable, stale, ambiguous-response, authoritative-lookup, and reconciliation cases to `services/market-data-service/src/test/java/com/stockastic/marketdata/MarketDataIntegrationTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/PortfolioServicePostgresIntegrationTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice/TradingServiceIntegrationTest.java`.

### Implementation for User Story 3

- [X] T039 [US3] Implement the approved Market Data valuation boundary in `services/market-data-service/src/main/java/com/stockastic/marketdata/controller/MarketValuationController.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/request/MarketValuationRequestV1.java`, `services/market-data-service/src/main/java/com/stockastic/marketdata/dto/response/MarketValuationResponseV1.java`, and the owner-local valuation service package, preserving nullable unavailable prices and freshness/reason semantics.
- [X] T040 [US3] Implement Portfolio's authenticated Market Data valuation client and transport mapping under `services/portfolio-service/src/main/java/com/stockastic/portfolio/client/MarketDataValuationClient.java` and the owner-local DTO/client package, using Service Registry discovery and never reading Market Data PostgreSQL or Redis directly.
- [ ] T041 [US3] **NEEDS CLARIFICATION** — Implement Portfolio's receiver-side reservation adapters under `services/portfolio-service/src/main/java/com/stockastic/portfolio/controller/PortfolioReservationController.java`, the owner-local reservation DTO package, and the reservation service package only after the owning Portfolio contract defines the reserve/commit/release/reconcile request and response fields; use only the six approved route surfaces and keep reservation rules Portfolio-owned.
- [X] T042 [US3] Implement Trading's authenticated Portfolio reservation client under `../../services/trading-service/src/main/java/com/stockastic/tradingservice/client/PortfolioReservationClient.java` and its transport DTO package, including operation-scoped idempotency, correlation, unchanged deadline, and authoritative lookup/reconcile handling.
- [ ] T043 [US3] **NEEDS CLARIFICATION** — Implement Trading's authenticated Market Data execution/monitoring adapter under `../../services/trading-service/src/main/java/com/stockastic/tradingservice` and existing service configuration only after the owning contracts define the approved execution WebSocket route and subscription handshake; use only that approved execution WebSocket, keep realtime ticks out of the outbox, and keep browser display events out of execution control.
- [ ] T044 [US3] Add cross-service integration wiring and failure handling to `services/market-data-service/src/test/java/com/stockastic/marketdata/MarketDataIntegrationTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/PortfolioServicePostgresIntegrationTest.java`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice/TradingServiceIntegrationTest.java`, and their corresponding service packages so dependency outage, discovery failure, timeout, stale valuation, and ambiguous mutation outcomes follow the approved error and recovery contract.

**Checkpoint**: User Story 3 is independently usable for approved valuation and reservation/coordination flows, with Portfolio and Market Data remaining authoritative for their own data.

---

## Phase 6: User Story 4 — Operate and Verify the Shared Boundary (Priority: P2)

**Goal**: Make compatibility, security, failure handling, diagnostics, Gateway/frontend isolation, discovery behavior, and data ownership reviewable through shared fixtures and service-local evidence.

**Independent Test**: Run the shared fixture suite and inspect evidence for authentication, compatibility, correlation/deadline, error classification, idempotency, outbox/inbox recovery, redaction, Gateway/frontend boundaries, Service Registry behavior, and schema ownership.

### Tests for User Story 4

- [X] T045 [P] [US4] Add additive/breaking DTO and event compatibility cases to `contracts/platform/fixtures/plat-009/compatibility-scenarios.json` and wire them into the applicable service contract tests without introducing a shared production DTO library.
- [ ] T046 [P] [US4] Add cross-service security and redaction evidence to `services/identity-service/src/test/java/com/stockastic/identity/IdentitySecurityContractTest.java`, `services/identity-service/src/test/java/com/stockastic/identity/audit/AuditRedactorTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/config/InternalServiceAuthenticationFilterTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/audit/AuditRedactorTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/security/PortfolioAccountWalletSecurityTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/audit/AuditRedactorTest.java`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice/TradingSecurityIntegrationTest.java`, `../../services/trading-service/src/test/java/com/stockastic/tradingservice/audit/AuditRedactorTest.java`, and `services/api-gateway/src/test/java/com/stockastic/gateway/GatewaySecurityContractTest.java`, covering tokens, Basic credentials, authorization material, secrets, and restricted payloads in all diagnostic surfaces.
- [ ] T047 [P] [US4] Add database ownership and no-broker checks to `services/identity-service/src/test/java/com/stockastic/identity/IdentityMigrationConventionTest.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/repository/StockMasterSchemaIntegrationTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/migration/PortfolioAccountWalletMigrationTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice/config/TradingDatabaseOwnershipTest.java`.
- [ ] T048 [P] [US4] Add frontend/Gateway boundary evidence to `services/api-gateway/src/test/java/com/stockastic/gateway/GatewayRouteContractTest.java`, `services/api-gateway/src/test/java/com/stockastic/gateway/GatewaySecurityContractTest.java`, `frontend/tests/contract/gatewayCapabilityMapping.test.js`, and `frontend/tests/integration/safetyEvidence.test.js` without changing unrelated frontend work.
- [ ] T049 [P] [US4] Add Service Registry discovery success/failure and receiver-authentication-separation cases to `services/service-registry/src/test/java/com/stockastic/registry/ServiceRegistryApplicationTests.java`, `services/market-data-service/src/test/java/com/stockastic/marketdata/MarketDataIntegrationTest.java`, `services/portfolio-service/src/test/java/com/stockastic/portfolio/PortfolioServicePostgresIntegrationTest.java`, and `../../services/trading-service/src/test/java/com/stockastic/tradingservice/TradingServiceIntegrationTest.java`.

### Implementation for User Story 4

- [X] T050 [US4] Add a repeatable shared-fixture execution entry point using the existing service-local Maven/JUnit/Rest Assured test infrastructure, documented in `contracts/platform/fixtures/plat-009/README.md`, without adding a shared deployable.
- [X] T051 [US4] Add safe operational evidence and handoff metadata for status, attempt, retry, failure classification, and append-only audit fields actor, action, target, timestamp, outcome, correlation ID, and schema version to the applicable service-local delivery/audit packages and `specs/003-plat-009-interservice-contracts/quickstart.md`.
- [X] T052 [US4] Produce release evidence for Gateway/frontend exclusion, Service Registry discovery dependency, no cross-schema writes, no direct Market Data storage access, no unapproved broker, and no Notification/Market AI scope expansion in `contracts/platform/fixtures/plat-009/README.md`, `specs/003-plat-009-interservice-contracts/quickstart.md`, and the applicable contract and ownership test reports.

**Checkpoint**: User Story 4 provides the reviewable evidence required for PLAT-009 release readiness.

---

## Phase 7: Polish & Cross-Cutting Concerns

**Purpose**: Complete the quality gates and handoff without broadening the approved feature scope.

- [ ] T053 [P] Run the service-local unit/contract/security suites from `specs/003-plat-009-interservice-contracts/quickstart.md` for Identity, Market Data, Portfolio, Trading, API Gateway, and the test-only PLAT-009 harness (`npm test -- --run tests/contract/plat009DeliveryHarness.test.js` from `frontend`) and record failures with correlation-safe diagnostics.
- [ ] T054 [P] Run the documented PostgreSQL/Compose integration suites from `specs/003-plat-009-interservice-contracts/quickstart.md` and preserve evidence for migrations, ownership, outbox/inbox recovery, and cross-service failure paths.
- [X] T055 Run the read-only Spec Kit analysis against `spec.md`, `plan.md`, and `tasks.md`; resolve or document any traceability, dependency, or constitution issue in `specs/003-plat-009-interservice-contracts/plan.md` before implementation begins.
- [X] T056 Update `specs/003-plat-009-interservice-contracts/quickstart.md` only if implementation introduces approved service-local commands or evidence locations, preserving the explicit exclusions and the source user story. No new command was introduced; the existing exact harness runner remains documented.
- [X] T057 [P] Add liveness/readiness health checks and safe delivery-worker metrics for pending, claimed, retrying, failed, exhausted delivery, claim age, retry count, and failure counters under `services/market-data-service/src/main/java/com/stockastic/marketdata/delivery/` and the existing service health/metrics configuration; extend to an approved production consumer only when one exists.
- [X] T058 [P] Verify worker health/readiness, metrics, correlation-safe diagnostics, and redaction in `services/market-data-service/src/test/java/com/stockastic/marketdata/delivery/MarketDataDeliveryOperationsTest.java` and `contracts/platform/fixtures/plat-009/delivery-envelope-v1.json`; verify an approved production consumer only after its mapping exists, without logging tokens or sensitive payloads.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No code dependencies; creates the non-sensitive fixture map and test inputs.
- **Foundational (Phase 2)**: Depends on Phase 1 and blocks all user stories; establishes boundary rules, safe diagnostics, discovery behavior, and clarification guards.
- **User Story 1 (Phase 3)**: Depends on Phase 2; is the MVP and enables authenticated communication for the other stories.
- **User Story 2 (Phase 4)**: Depends on Phase 2, US1, and completion of T011/T030's recording and test coverage for the approved ingress, envelope, producer/consumer mapping, and bounded-policy decisions; its fixture and worker work can proceed in parallel with US3.
- **User Story 3 (Phase 5)**: Depends on Phase 2 and US1; it may proceed in parallel with US2 once authenticated clients and receiver validation are available.
- **User Story 4 (Phase 6)**: Depends on the relevant outputs of US1–US3 and provides the cross-cutting release evidence.
- **Polish (Phase 7)**: Depends on all selected user stories.

### User Story Completion Order

1. **US1 (P1)** — authenticated internal boundary and request context; MVP.
2. **US2 (P1)** — durable delivery and recovery; depends on authenticated delivery.
3. **US3 (P1)** — approved Trading/Portfolio/Market Data adapters; depends on authenticated clients and owner contracts.
4. **US4 (P2)** — shared release evidence and boundary verification; consumes evidence from the first three stories.

### Parallel Opportunities

- T002–T004 can run in parallel because they create independent fixture files.
- T006–T010 can run in parallel after the contract baseline is agreed because they touch different service-owned boundary/configuration or audit files.
- T013–T017 can run in parallel as independent test additions.
- T019–T021 can run in parallel across Market Data, Portfolio, and Trading after Identity's issuer contract is fixed.
- T023–T026 can run in parallel as independent delivery test groups.
- T027–T029 can run in parallel across service-owned delivery packages after the delivery envelope and ownership rules are settled.
- T034–T038 can run in parallel as independent story-specific contract and failure tests.
- T039–T043 can be split across Market Data, Portfolio, and Trading after the approved route/DTO surfaces are confirmed.
- T045–T049 can run in parallel because they produce separate compatibility, security, ownership, Gateway, frontend, and discovery evidence.
- T057–T058 can run in parallel after the applicable worker implementation exists and remain conditional for future approved consumers.

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1 fixture setup.
2. Complete Phase 2 foundational boundary work.
3. Complete Phase 3 User Story 1.
4. Stop and validate the independent authenticated-call criteria before starting durable delivery or domain adapters.

### Incremental Delivery

1. Add US2 durable delivery after US1 proves authenticated consumer ingress and request context; use the deterministic test-only consumer harness for consumer-effect evidence.
2. Add US3 approved valuation/reservation/execution adapters without moving domain rules across service boundaries.
3. Add US4 shared evidence and release gates.
4. Complete Phase 7 and run the read-only analysis gate before implementation handoff.

### Constraints for Every Task

- Use only approved routes, DTOs, event names, headers, and error semantics; do not add a route, event, table, broker, or business rule beyond the approved A1-A3 decisions.
- Use the resolved durable-delivery ingress, envelope, acknowledgement, policy bounds, and ownership matrix; keep the finalized-candle consumer conditional until an approved consumer is explicitly defined.
- Keep replay/inspection production controls limited to Market Data's approved producer, shared fixtures, and explicitly approved production consumers; the deterministic consumer harness is test-only.
- Applicable workers must expose health/readiness and safe metrics with correlation IDs but no tokens or sensitive payloads.
- Keep physical persistence, migrations, business records, and business rules in the owning service.
- Do not add Kafka, RabbitMQ, Redis Streams, a shared delivery database, a public operator route, Notification, Market AI, or unrelated frontend work.
- Do not modify `docs/userstories/platform/PLAT-009.md`.

## Notes

- `[P]` tasks touch separate files or service-owned boundaries and have no dependency on incomplete work in the same phase.
- `[US1]`–`[US4]` map directly to the four user stories in `spec.md`.
- Every task includes an exact repository path; service-local package names follow the current repository layout, including Trading's existing `com/stockastic/com/stockastic/marketdata` root.
