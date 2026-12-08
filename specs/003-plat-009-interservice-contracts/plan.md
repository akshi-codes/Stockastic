# Implementation Plan: PLAT-009 — Authenticated Inter-Service Contracts

**Branch**: `003-plat-009-interservice-contracts` | **Date**: 2026-09-17 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/003-plat-009-interservice-contracts/spec.md`

## Summary

Implement the Sprint 2 inter-service communication foundation across Identity, Market Data, Trading, Portfolio, API Gateway/platform integration, Service Registry discovery, and shared contract-test infrastructure. The work standardizes service-token issuance and receiver validation, correlation/deadline propagation, versioned DTO and error compatibility, producer-owned transactional outbox behavior, consumer-owned inbox/claim/retry/replay/deduplication behavior, and approved Trading-to-Portfolio and Portfolio-to-Market Data communication. It keeps business rules in the owning service stories, keeps databases service-owned, and adds no broker, public operator route, Gateway internal route, Notification/Market AI workflow, or shared runtime.

## Technical Context

**Language/Version**: Java 21

**Primary Dependencies**: Spring Boot 4.0.0, Spring MVC/WebFlux Gateway, Spring Security resource-server/JWT, Spring Data JPA, Flyway, Spring Cloud 2025.1.3/Eureka, native WebSocket where already used by Market Data

**Storage**: PostgreSQL with service-owned schemas and service-owned Flyway migration histories

**Testing**: Maven, JUnit, Spring Boot Test, Spring Security Test, Rest Assured, integration tests against repository PostgreSQL/Compose profiles, JaCoCo where already configured

**Target Platform**: Existing Stockastic JVM services and API Gateway runtime

**Project Type**: Multi-service web platform with internal REST and authenticated service communication

**Performance Goals**: Preserve the existing service behavior and bounded retry/deadline policies; no new throughput or latency SLO is approved by PLAT-009

**Constraints**: Internal calls require service authentication; durable ingress is authenticated `POST /internal/v1/{consumer}/inbox/events` with versioned `DeliveryEnvelopeV1`, required `X-Internal-Service-Token`/`X-Correlation-Id`/`X-Deadline-At` headers, route/destination identity validation, and safe acknowledgement fields; delivery is capped at 5 attempts with 1-second/5-second/30-second/2-minute/5-minute backoff and no retry after deadline; applicable workers expose health/readiness and safe delivery metrics; mutations use approved idempotency; producer and consumer persistence remain local; no broker, cross-schema write, direct dependency database access, or public internal route

**Scale/Scope**: Identity, Market Data, Trading, Portfolio, API Gateway/platform integration, Service Registry discovery dependency, and shared contract-test infrastructure; Notification and Market AI are excluded future-cycle services

**Current permission alignment**: Issue the approved fund-reservation permission
to `trading-service` only, retain the existing direct Identity wallet-provisioning
permission, and map signed permission claims at each active receiver without
changing caller allowlists or inventing permissions for other service pairs.

## Constitution Check

*Gate: must pass before implementation and after design updates.*

- [x] Domain ownership: Portfolio owns reservation outcomes, Market Data owns valuation data, Trading owns orchestration, and Identity owns service credentials.
- [x] Financial correctness: idempotency, authoritative lookup/reconciliation, atomic outbox persistence, and inbox deduplication are explicit.
- [x] Service boundaries: calls cross approved contracts; no direct dependency database access or cross-schema writes.
- [x] Security: receiver-side service-token validation, least privilege, internal-route isolation, and redaction are explicit.
- [x] Reliability: correlation, absolute deadlines, bounded retry, failure inspection, replay, and restart recovery are explicit.
- [x] Testing: contract, security, integration, failure-path, concurrency/idempotency, compatibility, and ownership evidence are planned.

No constitution violations identified. The feature does not add a broker, shared database, public operator route, or new business rule.

## Planning artifacts

- [Research decisions](research.md) — repository findings and decisions made during planning.
- [Data model](data-model.md) — logical token, request context, DTO, outbox, inbox, attempt, and reservation references with ownership.
- [Feature-local contract](contracts/plat-009-internal-communication-v1.md) — approved headers, routes, DTOs, errors, delivery, compatibility, and boundaries.
- [Quickstart](quickstart.md) — service-local test and evidence workflow.

## Repository Structure

### Existing service layout

```text
services/
  identity-service/src/main/java/com/stockastic/identity/
  market-data-service/src/main/java/com/stockastic/marketdata/
  portfolio-service/src/main/java/com/stockastic/portfolio/
  trading-service/src/main/java/com/stockastic/com/stockastic/marketdata/
  api-gateway/src/main/java/com/stockastic/gateway/
contracts/
  platform/internal-service-auth-v1.md
  project-level-contracts.md
  services/{identity-service,market-data-service,trading-service,portfolio-service}.md
  index.md
```

The Trading package root shown above is the repository's current layout and must be preserved unless a separate approved refactor is created.

### Feature package

```text
specs/003-plat-009-interservice-contracts/
  spec.md
  plan.md
  research.md
  data-model.md
  quickstart.md
  tasks.md
  contracts/plat-009-internal-communication-v1.md
  checklists/requirements.md
  checklists/contracts.md
```

### Shared test fixtures

```text
contracts/platform/fixtures/plat-009/
  delivery-envelope-v1.json
  # Additional non-sensitive request, response, error, token-claim,
  # compatibility, delivery, redaction, and ownership fixtures are added only
  # when they map to an approved contract.
```

Fixture filenames and exact payload sets are implementation tasks; they must be derived from approved contracts rather than invented here.

## Source Organization and Responsibilities

### Identity Service

- Preserve and test the existing `POST /internal/v1/identity/token` issuer contract and JWK behavior.
- Validate runtime-injected Basic credentials and configured service identities without logging credentials or issued tokens.
- Keep the token endpoint outside Gateway exposure.
- Add contract/security tests for token claims, expiry, audience, service type, scope, and rejection cases as required by the internal authentication contract.

### Market Data Service

- Add the approved authenticated `POST /internal/v1/market/valuations` boundary with `MarketValuationRequestV1` and `MarketValuationResponseV1`.
- Keep valuation, freshness, nullable unavailable prices, and reasons owned by Market Data.
- Apply receiver authentication, allowlist, version, DTO, correlation, and deadline validation before domain access.
- Preserve the existing authenticated execution communication contract and keep browser display events separate from Trading execution.
- Market Data owns the producer outbox for `MARKET_5M_CANDLE_CLOSED`; implement no candle consumer until an approved consumer is explicitly defined.
- Add service-local contract, security, integration, and dependency-failure tests.

### Portfolio Service

- Implement the approved internal client to Market Data valuation REST and the approved receiver/client behavior for Trading reservation surfaces.
- Keep reservation business rules and authoritative outcomes in Portfolio's owning service story.
- Own the reservation ingress/state boundary for Trading-to-Portfolio through the existing approved REST surfaces; add local inbox/deduplication behavior only for a separately approved durable consumer flow. The Market Data valuation call remains the approved read-only REST contract rather than an inbox event.
- Prove that Portfolio has no direct Market Data PostgreSQL/Redis dependency and that all mutations are idempotent within their approved operation scope.

### Trading Service

- Implement the approved authenticated client for Portfolio cash/holdings reserve, state lookup, commit, release, and reconcile routes.
- Use operation-scoped idempotency, correlation, unchanged deadline, and authoritative lookup/reconciliation after ambiguous outcomes.
- Use Market Data only through the approved authenticated execution WebSocket for realtime execution prices and any other approved validation path required by its service contract; do not route realtime ticks through the outbox, and browser display events cannot control execution.
- Preserve the repository's current package layout and add service-local contract, integration, concurrency, and failure-path tests.

### API Gateway and platform integration

- Prove that browser/public Gateway paths cannot reach `/internal/v1/**` and that no token, valuation, delivery-inspection, or replay route is added to the public surface.
- Keep frontend behavior on approved Gateway-visible `/api/v1/**` outcomes only; preserve unrelated frontend work.
- Treat Service Registry as discovery metadata; do not use it as an authorization source or data owner.

### Shared contract-test infrastructure

- Add non-sensitive fixtures and reusable assertions for headers, token claims, receiver allowlists, DTO/version compatibility, error classification, deadline/correlation propagation, idempotency, duplicates, replay, redaction, and ownership/no-broker checks.
- Add the deterministic test-only consumer harness under the shared PLAT-009 fixtures. Its executable runner is `frontend/tests/contract/plat009DeliveryHarness.test.js`, run from `frontend` with `npm test -- --run tests/contract/plat009DeliveryHarness.test.js`. It validates `DeliveryEnvelopeV1`, event type, source, destination, schema version, and `(eventId, schemaVersion)` deduplication, and records one observable test effect without becoming a production consumer.
- Keep test infrastructure from owning production data or introducing a shared runtime dependency.

## Structure Decision

Extend each service's existing Controller → Service → Repository/client structure. Keep transport DTOs explicit at service boundaries; do not share domain entities. Keep token validation, correlation, deadline, version, error mapping, and redaction at the boundary layer. Implement outbox/inbox workers and persistence in the service that owns the business transaction or consumed delivery. Use shared fixtures only for test inputs and expectations. Do not introduce a broker, cross-service repository, shared schema, or new deployable.

## Implementation Sequence and Gates

### Phase 0 — Contract baseline

1. Keep `spec.md`, `research.md`, `data-model.md`, the feature-local contract, and `quickstart.md` aligned with the approved repository contracts.
2. Add only non-sensitive fixture skeletons whose fields map to approved routes, headers, DTOs, and error envelopes.
3. **Gate**: the approved A1-A3 decisions are explicitly recorded in the feature contract, fixture, and data model, with no invented route/event/table and traceability from each FR/SC to a planned test.

### Phase 1 — Shared request/security boundary

1. Standardize receiver-side token validation using the existing Identity issuer/JWK contract and each service's allowlist/permission configuration.
2. Standardize correlation ID, absolute deadline, contract version, idempotency, safe errors, and redaction behavior at internal boundaries.
3. Add tests for missing/invalid/expired/wrong-audience/wrong-type/wrong-caller/insufficient-scope credentials and Gateway/frontend exclusion.
4. **Gate**: valid calls reach the owning service; invalid calls produce safe `401`/`403` outcomes and no domain effect; correlation/deadline evidence is present.

### Phase 2 — Approved valuation and reservation adapters

1. Implement Market Data's approved valuation request/response contract and Portfolio's authenticated read client.
2. Implement Trading's authenticated Portfolio reservation client/adapter for the six approved routes without moving Portfolio business rules into Trading or PLAT-009.
3. Implement timeout, unavailable, unsupported version, malformed DTO, duplicate, and ambiguous-response handling using the owner-authoritative lookup/reconciliation rules.
4. Add Market Data execution-path contract tests for the approved internal event/stream separation.
5. **Gate**: all participating callers use approved route/DTO/version combinations and no direct database/Redis access exists.

### Phase 3 — Durable producer/consumer delivery

**Resolved contract gate**: Implementation MUST use the approved consumer-owned `POST /internal/v1/{consumer}/inbox/events` ingress, `DeliveryEnvelopeV1` request, safe acknowledgement fields, required internal headers, and the owner-approved A1–A3 delivery and ownership rules. No public Gateway/browser route, broker, extra endpoint, or inferred event/DTO identity may be added.

1. In each applicable producer, persist domain change and outbox intent atomically in its own transaction/schema.
2. Add safe local claim/recovery/attempt metadata and authenticated REST delivery to `POST /internal/v1/{consumer}/inbox/events` with `DeliveryEnvelopeV1` and the approved acknowledgement.
3. Validate that the `{consumer}` route segment and envelope `destination` each match the authenticated receiver identity before envelope/payload processing; classify mismatches as non-retryable.
4. In each applicable consumer, validate envelope/payload, claim local inbox identity, deduplicate, and record processing/failure state. Run the shared deterministic test-only consumer harness at `frontend/tests/contract/plat009DeliveryHarness.test.js` with `npm test -- --run tests/contract/plat009DeliveryHarness.test.js` from `frontend` for US2 consumer-effect evidence; do not create a production consumer without approval.
5. Implement maximum-five-attempt transient retry using 1 second, 5 seconds, 30 seconds, 2 minutes, and 5 minutes of backoff; stop at the absolute deadline; enforce 100-record inspection pages and one-event/max-three-attempt replay through Market Data's approved producer flow, shared fixtures, and only approved production consumers.
6. Test lost acknowledgement, worker restart, competing claims, duplicate delivery, incompatible duplicate payload, poison data, exhausted retry, destination mismatch, and replay for Market Data's approved producer flow and the shared deterministic test-only consumer harness. Add equivalent production-consumer failure or replay tests only after an approved production-consumer mapping exists; do not create unconditional Portfolio or Trading delivery workers or replay controls.
7. Add liveness/readiness checks and safe metrics for pending, claimed, retrying, failed, exhausted delivery, claim age, retry count, and failure counters for each applicable worker; verify correlation-safe diagnostics and redaction.
8. **Gate**: one business effect per approved deduplication identity, no retry outside deadline/bound, and no shared schema/broker; production-consumer evidence remains conditional on explicit approval.

### Phase 4 — Compatibility, ownership, and release evidence

1. Run additive compatibility fixtures and require a new route/schema version for breaking changes.
2. Run database ownership/migration checks and dependency scans for cross-schema writes, direct Market Data storage access, and unapproved brokers.
3. Run service-local unit/contract/security/integration/failure/concurrency suites plus Gateway boundary evidence.
4. Review logs, errors, metrics, health/readiness output, audit output, fixtures, and replay output for redaction and confirm append-only audit records contain actor, action, target, timestamp, outcome, correlation ID, and schema version.
5. **Gate**: every acceptance scenario and success criterion has passing evidence; only then proceed to implementation handoff.

## Error and Recovery Design

- Classify malformed/unsupported/unauthorized/business-state failures as non-transient unless the owning contract explicitly says otherwise.
- Classify dependency outage, discovery failure, bounded throttling, timeout, and approved server unavailability as transient only when retry is safe and the deadline permits it.
- After a mutation timeout or lost acknowledgement, look up the authoritative owner result or use approved reconciliation before another non-idempotent request.
- Expired work is stopped and not retried. Replay is controlled, authorized, audited, and deduplicated.
- Never log raw tokens, Basic credentials, Authorization material, secrets, or restricted payloads.

## Traceability Matrix

| Requirement area | Planned artifact/evidence |
|---|---|
| FR-001–FR-005, FR-026–FR-028 | Internal boundary contract, security tests, Gateway/Registry tests, redaction tests |
| FR-006–FR-010 | Request-context contract, error fixtures, deadline/correlation and retry tests |
| FR-011–FR-017 | `data-model.md`, service-local outbox/inbox tests, compatibility/replay fixtures |
| FR-018–FR-022 | Feature-local contract, Trading/Portfolio/Market Data contract and integration tests |
| FR-023–FR-025, FR-030 | Ownership checks, migration tests, no-broker/dependency checks, destination-mismatch tests, complete service suite |
| FR-029 | Append-only audit-field checks for delivery, inspection, replay, and reconciliation operations |
| NFR-008 | Worker health/readiness, metrics, correlation-safe diagnostics, and redaction evidence |
| SC-001–SC-009 | Shared fixture results, `frontend/tests/contract/plat009DeliveryHarness.test.js` results from the documented Vitest command, and service-specific evidence recorded by implementation tasks |

## Rollback and Recovery

- Roll back an individual service boundary or worker behind its existing deployment/configuration controls without changing another service's schema.
- Preserve failed outbox/inbox records for inspection; do not delete evidence to recover from a transient failure.
- Disable a new caller/receiver allowlist entry or worker activation through service-owned configuration if release verification fails.
- Recover ambiguous mutations through the owner's lookup/reconcile path; do not compensate by writing another service's data.

## Complexity Tracking

No constitution violations or unjustified complexity. The plan reuses the current service stack, extends existing boundaries, and uses test fixtures rather than adding a broker, shared runtime, or cross-service database. The approved A1–A3 contract decisions are implementation inputs; the finalized-candle consumer remains conditional on a separately approved consumer.

## Implementation handoff status

The implementation handoff adds only contract-defined transport artifacts: the
Market Data valuation route and DTOs, the Portfolio valuation client, the Trading
reservation transport client, the approved execution-event DTO, shared fixture
tests, and opt-in Market Data producer-worker operational checks. Portfolio and
Trading reservation business DTOs/state remain owned by their domain stories
because the existing contracts do not define those fields. No production
consumer, broker, shared table, or cross-schema write is introduced.

The handoff leaves two explicit contract gates: Portfolio must publish the
reservation request/response DTOs before a receiver controller can be safely
implemented, and Market Data/Trading must publish the execution WebSocket route
and handshake before a runtime adapter can be wired. These are **NEEDS
CLARIFICATION** owner-story inputs, not implementation assumptions.
