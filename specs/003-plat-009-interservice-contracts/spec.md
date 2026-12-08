# Feature Specification: Authenticated Inter-Service Contracts

**Feature Branch**: `003-plat-009-interservice-contracts`

**Created**: 2026-09-16

**Status**: Draft — owner clarifications A1–A3 integrated; package ready for implementation re-analysis

**Input**: Primary requirements source: [`docs/userstories/platform/PLAT-009.md`](../../docs/userstories/platform/PLAT-009.md); supporting planning and contract sources are listed below.

## Traceability and validation basis

This specification is for PLAT-009 only: “Implement authenticated inter-service REST plus versioned outbox/inbox contracts.” The primary requirements source is [`docs/userstories/platform/PLAT-009.md`](../../docs/userstories/platform/PLAT-009.md).

The flow was checked against:

- the exact PLAT-009 backlog entry in [`docs/planning/backlog.md`](../../docs/planning/backlog.md);
- Sprint 2 scope in [`docs/planning/plan.md`](../../docs/planning/plan.md);
- [`contracts/platform/internal-service-auth-v1.md`](../../contracts/platform/internal-service-auth-v1.md);
- [`contracts/project-level-contracts.md`](../../contracts/project-level-contracts.md);
- [`contracts/services/identity-service.md`](../../contracts/services/identity-service.md), [`contracts/services/market-data-service.md`](../../contracts/services/market-data-service.md), [`contracts/services/trading-service.md`](../../contracts/services/trading-service.md), and [`contracts/services/portfolio-service.md`](../../contracts/services/portfolio-service.md);
- [`contracts/services/service-registry.md`](../../contracts/services/service-registry.md) for discovery dependency behavior; and
- [`contracts/index.md`](../../contracts/index.md).

The validation confirmed the approved boundary: Identity, Market Data, Trading, Portfolio, API Gateway/platform integration, Service Registry discovery, and shared contract-test infrastructure participate. Notification and Market AI remain future-cycle services and are excluded.

The exact backlog trace used for this draft is: PLAT-009, Sprint 2 / To Do, High / 8 points, dependencies PLAT-002, PLAT-006, and PLAT-007, with acceptance criteria covering authenticated correlation/deadline and business/transient classification; atomic, claimable, retryable, inspectable, replayable, deduplicated outbox/inbox delivery; and compatibility/ownership tests proving no cross-schema writes or unapproved broker dependency.

### Approved contract surfaces carried forward

The Portfolio contract names these Trading-to-Portfolio internal REST surfaces; this specification does not add alternatives:

- `POST /internal/v1/portfolio/reservations/cash`
- `POST /internal/v1/portfolio/reservations/holdings`
- `GET /internal/v1/portfolio/reservations/{reservationId}`
- `POST /internal/v1/portfolio/reservations/{reservationId}/commit`
- `POST /internal/v1/portfolio/reservations/{reservationId}/release`
- `POST /internal/v1/portfolio/reservations/{reservationId}/reconcile`

The Market Data contract also names the authenticated Trading execution stream and its event type, `market-data.realtime-price.updated`, separately from the browser-only `market-data.price.updated` stream and the finalized-candle `MARKET_5M_CANDLE_CLOSED` outbox event.

### Approved Market Data valuation REST contract (v1)

Portfolio valuation reads use the following approved PLAT-009 contract:

```text
POST /internal/v1/market/valuations
```

The route is an authenticated, read-only batch query for `portfolio-service`. It is
not exposed through the API Gateway and does not require `X-Idempotency-Key`.

Required headers:

```text
X-Internal-Service-Token: <short-lived-service-token>
X-Correlation-Id: <uuid>
X-Deadline-At: <absolute-utc-timestamp>
Contract-Version: 1
```

Request DTO: `MarketValuationRequestV1`

```json
{
  "stockIds": [
    "47a8e1c7-4e52-4ff1-bd60-31c5d2f1bb19"
  ]
}
```

The request requires canonical `stockIds`, rejects unknown fields, and does not
accept user identity, price, currency, or freshness values from Portfolio.

Response DTO: `MarketValuationResponseV1`

```json
{
  "valuations": [
    {
      "stockId": "47a8e1c7-4e52-4ff1-bd60-31c5d2f1bb19",
      "currency": "INR",
      "price": 2956.40,
      "valuationTimestampUtc": "2026-09-16T10:00:00Z",
      "freshness": "LIVE",
      "reason": null
    }
  ]
}
```

`price` may be `null` when unavailable. `freshness` uses `LIVE`, `DELAYED`,
`STALE`, or `UNAVAILABLE`; `reason` is non-sensitive. The response echoes
`X-Correlation-Id`. Validation/authentication/authorization failures use the common
error envelope; dependency unavailability is a bounded, retryable `503` where safe.
Portfolio remains forbidden from reading Market Data PostgreSQL or Redis directly.

## Clarifications

### Session 2026-09-16

- Q: What exact durable-delivery ingress and acknowledgement contract does PLAT-009 approve? → A: Use authenticated consumer-owned `POST /internal/v1/{consumer}/inbox/events` with the versioned `DeliveryEnvelopeV1` request DTO. Return a safe acknowledgement containing `eventId`, `schemaVersion`, `correlationId`, `acceptedAtUtc`, and delivery status. Require `X-Internal-Service-Token`, `X-Correlation-Id`, and `X-Deadline-At`. Never expose this ingress through the public Gateway or browser.
- Q: What delivery policy and replay limits are approved? → A: Allow a maximum of 5 delivery attempts with exponential backoff of 1 second, 5 seconds, 30 seconds, 2 minutes, and 5 minutes; do not retry after `X-Deadline-At`; limit inspection queries to 100 records per page; replay one event per operator action with a maximum of 3 replay attempts per event; replay is authorized, audited, idempotent, and deduplicated.
- Q: Which producer/consumer ownership mappings are approved? → A: Trading calls Portfolio's reservation ingress/state over approved authenticated internal REST; Portfolio calls Market Data's valuation ingress at `POST /internal/v1/market/valuations`; Market Data sends realtime execution prices to Trading through the approved authenticated execution WebSocket, not outbox delivery; Market Data owns the finalized-candle producer outbox, and a consumer is implemented only after an approved consumer is explicitly defined; Notification and Market AI remain excluded.

- Q: What exact deadline metadata header/format and enforcement rule are approved for PLAT-009? → A: Use `X-Deadline-At` with an absolute UTC timestamp; propagate it unchanged, reject or stop expired work, and do not begin retries that would exceed the deadline.
- Q: What approved delivery/consumer-ingress transport and operator authorization model should PLAT-009 use? → A: Use authenticated internal REST to the consumer-owned ingress, with service-local authorized inspection/replay controls, audit evidence, no public operator route, and no broker.
- Q: Which exact Market Data internal REST routes and versioned DTOs are approved for Portfolio valuation? → A: Use `POST /internal/v1/market/valuations` with `MarketValuationRequestV1` and `MarketValuationResponseV1`; Portfolio is the allowed caller, the read is authenticated and correlated, and unavailable prices remain explicit rather than zero.

### Session 2026-09-17

- Q: How should US2 prove consumer validation and deduplication without approving a production consumer? → A: Use a deterministic test-only consumer harness under the shared PLAT-009 contract fixtures. It validates `DeliveryEnvelopeV1`, event type, source, destination, and schema version; deduplicates by `(eventId, schemaVersion)`; produces one observable test business effect; and proves duplicate delivery and replay do not create a second effect. It is not a production domain consumer, and Notification and Market AI remain excluded.
- Q: What receiver destination checks are required for the generic inbox route? → A: The `{consumer}` route segment and envelope `destination` must each match the authenticated receiving service identity. Any mismatch is a non-retryable error with no business effect, and mismatch cases must be covered by shared contract fixtures.
- Q: What operational evidence is required for applicable delivery workers? → A: Provide liveness/readiness health checks and metrics for pending, claimed, retrying, failed, and exhausted delivery, plus claim age, retry count, and failure counters. Diagnostics retain safe correlation IDs only and never tokens or sensitive payloads; verify these signals for each applicable worker.
- Q: Which production services receive replay and inspection controls now? → A: Apply them to Market Data's approved producer outbox flow, shared fixture-driven delivery tests, and a consumer service only after an approved production consumer exists. Do not add unconditional production controls to Portfolio or Trading.
- Q: What exact executable runner proves the deterministic test-only consumer harness? → A: Use `frontend/tests/contract/plat009DeliveryHarness.test.js` and run it from `frontend` with `npm test -- --run tests/contract/plat009DeliveryHarness.test.js`. The harness is in-memory fixture-driven test infrastructure only; it creates no production consumer, endpoint, database, schema, broker, or runtime service.

## Implementation clarification gates

### Permission alignment for the current active services (2026-10-06)

Identity's authenticated service-token endpoint grants the existing
`portfolio.reservations.funds.reserve` operation permission only to
`trading-service`. The other configured callers (`api-gateway`,
`market-data-service`, and `portfolio-service`) receive an empty permissions
array because their approved internal routes currently authorize by service
identity and caller allowlist. Identity's separate wallet-provisioning token
carries `portfolio.account-wallet.provision`. Receivers translate signed
permission claims into authorities only after validating token type, scope,
subject/service-name agreement, and caller allowlist. No new operation name or
blanket cross-service grant is introduced by this bounded chore.

- **NEEDS CLARIFICATION — Portfolio reservation DTOs**: The existing Portfolio
  contract approves the six reservation route surfaces and ownership, but does
  not define the request/response field schemas for reserve, commit, release, or
  reconcile. PLAT-009 therefore implements the authenticated Trading transport
  client and route identities only; it does not invent Portfolio business DTOs or
  receiver state transitions.
- **NEEDS CLARIFICATION — execution WebSocket handshake**: The existing Market
  Data and Trading contracts approve the authenticated execution stream and event
  type `market-data.realtime-price.updated`, but do not name its route or
  handshake/subscription DTO. PLAT-009 implements the approved event DTO and
  browser/execution separation test only; it does not invent a WebSocket route or
  wire format.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Call an authenticated internal service (Priority: P1)

As a service owner, I want a participating service to call another service through an authenticated, versioned internal boundary so that only an explicitly authorized service can invoke the operation and the request can be traced safely.

**Why this priority**: Authenticated internal communication is the prerequisite for every dependent service workflow in PLAT-009 and Sprint 2.

**Independent Test**: Issue a valid and invalid internal request against a contract-test receiver and verify token validation, caller authorization, version, correlation, deadline handling, idempotency behavior, safe response, and safe error classification.

**Acceptance Scenarios**:

1. **Given** a configured caller identity and runtime-injected credential, **When** it requests a service token from Identity, **Then** Identity returns the approved short-lived service-token shape and does not expose the token endpoint through the Gateway.
2. **Given** a valid service token and approved `/internal/v1/**` DTO, **When** the caller invokes a permitted receiver operation, **Then** the receiver independently authenticates and authorizes the caller, validates the version and DTO, propagates correlation and deadline context, and returns the owning service’s approved DTO.
3. **Given** a missing, expired, malformed, incorrectly issued, incorrectly targeted, wrong-type, or disallowed-caller token, **When** the request reaches the receiver, **Then** the request is rejected with a safe `401` or `403` result and no domain effect occurs.
4. **Given** a browser or public Gateway caller, **When** it attempts `/internal/v1/**`, **Then** the request is unreachable or rejected and cannot substitute a user token, role, Gateway proof, or caller-supplied service header for service identity.

### User Story 2 - Deliver a versioned durable event safely (Priority: P1)

As a producer and consumer service owner, I want durable producer outbox and consumer inbox behavior so that a committed domain change is deliverable, retryable, inspectable, replayable, and deduplicated without creating a second business effect.

**Why this priority**: Durable delivery and recovery are the core reliability outcome of PLAT-009 and are required by the project’s financial correctness principle.

**Independent Test**: Execute a contract-test producer transaction for Market Data's approved producer outbox, run `frontend/tests/contract/plat009DeliveryHarness.test.js` from `frontend` with `npm test -- --run tests/contract/plat009DeliveryHarness.test.js`, deliver through the deterministic test-only consumer harness, interrupt delivery at each state transition, retry and replay the same event, and verify envelope/source/destination/schema validation, atomicity, claiming, bounded retry, failure inspection, and one observable test business effect. Apply equivalent production-consumer delivery-failure or replay evidence to Portfolio or Trading only after an approved production-consumer mapping exists.

**Acceptance Scenarios**:

1. **Given** a producer domain transaction that publishes an approved event, **When** the transaction commits, **Then** the domain change and producer-owned outbox record are both visible; if either fails, neither is reported as committed.
2. **Given** an eligible outbox record, **When** a worker claims and delivers it, **Then** the record has observable delivery state, attempt metadata, event ID, schema version, correlation ID, and a bounded next-attempt policy.
3. **Given** a business error, unsupported version, invalid event, or authorization failure, **When** delivery is attempted, **Then** it is classified as non-transient and is not automatically retried.
4. **Given** a timeout, dependency outage, discovery failure, or other approved transient failure, **When** delivery is attempted, **Then** it is retried only up to 5 attempts using 1 second, 5 seconds, 30 seconds, 2 minutes, and 5 minutes of backoff, never after `X-Deadline-At`, and does not repeat an unsafe non-idempotent effect.
5. **Given** the deterministic test-only consumer harness at `frontend/tests/contract/plat009DeliveryHarness.test.js` receives a `DeliveryEnvelopeV1`, **When** it is run with `npm test -- --run tests/contract/plat009DeliveryHarness.test.js` from `frontend` and validates event type, source, destination, schema version, and the `(eventId, schemaVersion)` identity, **Then** the first valid delivery produces one observable test business effect and a duplicate or approved replay produces no second effect; the harness is not a production domain consumer.
6. **Given** a failed or exhausted Market Data producer delivery or shared fixture scenario, **When** an authorized operator or test harness inspects or replays it, **Then** inspection returns no more than 100 records per page and replay targets one event per action with at most 3 replay attempts per event, using authorization, audit, idempotency, deduplication, and safe redaction. Equivalent production-consumer inspection or replay evidence is conditional on an approved production-consumer mapping and is not created unconditionally for Portfolio or Trading.

### User Story 3 - Complete Trading, Portfolio, and Market Data integration (Priority: P1)

As a delivery team, I want the approved service communication paths to be reusable by Trading, Portfolio, and Market Data so that reservation and valuation/context workflows preserve service ownership and authoritative outcomes.

**Why this priority**: Sprint 2 explicitly requires Trading–Portfolio reservation contracts and the service contracts require authenticated Market Data reads/coordination.

**Independent Test**: Run contract and integration fixtures for Trading reservation reserve/commit/release/reconcile calls, Portfolio valuation reads, and Trading–Market Data coordination, including duplicate, timeout, unavailable, and recovery cases.

**Acceptance Scenarios**:

1. **Given** a Trading order workflow, **When** Trading calls Portfolio reserve, commit, release, or reconcile, **Then** it uses the approved authenticated internal contract, operation-scoped idempotency, correlation, and Portfolio-authoritative outcomes; Trading never writes Portfolio data.
2. **Given** Portfolio needs valuation prices, **When** it calls Market Data, **Then** the call uses an authenticated internal read and returns requested identifiers, price, valuation timestamp, and freshness; Portfolio never reads Market Data PostgreSQL or Redis directly and does not consume a tick-level stream in v1.
3. **Given** Trading requires market validation or execution monitoring, **When** it uses Market Data, **Then** it uses only the approved service contract and authenticated execution WebSocket where realtime execution prices are required; realtime ticks are not delivered through the outbox, and browser display events cannot control Trading execution.
4. **Given** an ambiguous response from Portfolio or Market Data, **When** the caller retries or reconciles, **Then** it looks up the authoritative outcome before any further non-idempotent effect.

### User Story 4 - Operate and verify the shared boundary (Priority: P2)

As a platform operator and reviewer, I want shared contract fixtures, safe diagnostics, and boundary tests so that compatibility, security, failure handling, and ownership violations are detected before release.

**Why this priority**: The shared infrastructure makes the contract repeatable across four active services and supports the Sprint 2 CI and Compose gates.

**Independent Test**: Run the shared contract-test suite and inspect generated evidence for authentication, compatibility, correlation/deadline, error classification, idempotency, outbox/inbox recovery, redaction, Gateway/frontend boundaries, and schema ownership.

**Acceptance Scenarios**:

1. **Given** an additive DTO or event change, **When** compatibility tests run, **Then** supported consumers continue to validate it; a breaking change requires a new route or schema version, migration notes, dependent tests, and owner approval.
2. **Given** logs, errors, metrics, audit records, fixtures, or replay output, **When** they are inspected, **Then** service tokens, Basic credentials, authorization headers, secrets, and restricted domain payloads are absent or redacted.
3. **Given** a service attempts a cross-schema write or an unapproved broker dependency, **When** ownership/contract checks run, **Then** the check fails and provides evidence identifying the violation.

### Edge Cases

- A request arrives without correlation ID, with an invalid correlation ID, or with a propagated deadline that is already expired.
- A service token expires during a retry, the JWK endpoint is unavailable, or allowed-caller configuration disagrees between caller and receiver.
- An internal mutation returns `500` or times out after the receiver may have committed; the caller must use an authoritative lookup or approved reconciliation path.
- Two workers claim the same outbox record, a worker restarts after claiming, or delivery succeeds before the acknowledgement is lost.
- An event has an unknown type, unsupported schema version, duplicate event ID, incompatible duplicate payload, malformed payload, or poison data.
- Retry limits are exhausted, replay is requested twice, or an operator lacks permission to inspect/replay a failure.
- A delivery reaches the fifth attempt, a backoff would exceed the absolute deadline, an inspection page requests more than 100 records, or a replay action would exceed three attempts for the event.
- The `{consumer}` route segment differs from the receiving service identity, the envelope `destination` differs from the receiving service identity, or the two destinations disagree; the request is rejected as non-retryable with no business effect.
- An applicable delivery worker is live but not ready, stops emitting a required metric, reports an unsafe payload, or loses its correlation-safe diagnostic context.
- Service discovery returns no instance, an instance changes during delivery, or a dependency is unavailable beyond the request deadline.
- A frontend attempts to call an internal route or directly inspect service-owned delivery records.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST restrict service-to-service HTTP to approved `/internal/v1/**` routes using `X-Internal-Service-Token`; browsers and public Gateway callers MUST NOT invoke these routes.
- **FR-002**: Identity MUST issue short-lived signed service tokens through `POST /internal/v1/identity/token` only to configured service identities authenticated with runtime-injected Basic credentials; the endpoint MUST NOT be exposed by the Gateway.
- **FR-003**: Each active receiver MUST independently validate token signature, issuer, audience, standard time claims, `token_type=service`, `service_name`, `sub`, `scope=internal`, explicit allowed callers, and operation permission.
- **FR-004**: The system MUST reject user tokens, roles, Gateway proof headers, and caller-supplied identity headers as substitutes for service identity.
- **FR-005**: Every accepted internal request MUST carry the approved version marker, correlation ID, owning-service DTO, and an idempotency key for required mutations; unknown or server-owned request fields MUST be rejected.
- **FR-006**: The system MUST propagate correlation ID through downstream requests, responses/errors where defined, logs, delivery records, and outbox envelopes.
- **FR-007**: The system MUST propagate `X-Deadline-At` as an absolute UTC timestamp unchanged across internal calls, reject or stop work after the deadline, and not begin a retry that would exceed it.
- **FR-008**: The system MUST return the approved safe error envelope with stable code, status, message, correlation ID, retryable flag, and only non-sensitive details.
- **FR-009**: Business validation, authentication, authorization, unsupported-version, not-found, state, and idempotency failures MUST be classified as non-transient unless the owning contract explicitly states otherwise.
- **FR-010**: Dependency, discovery, database, timeout, and delivery-unavailability failures MAY be retried only under a bounded policy that respects deadline, idempotency, and authoritative-outcome lookup.
- **FR-011**: A producer MUST persist its approved domain change and producer-owned outbox record atomically in its own schema.
- **FR-012**: An outbox worker MUST claim eligible records safely, record attempts and outcomes, make pending work recoverable after restart, and stop automatic retries at the approved bound.
- **FR-013**: A consumer, including the deterministic test-only consumer harness, MUST validate event type, source, destination, schema version, envelope, and payload before recording delivery in its own inbox/deduplication boundary.
- **FR-014**: Consumer deduplication MUST prevent a duplicate business effect for the same approved event ID and schema version, including replay and acknowledgement-loss scenarios.
- **FR-015**: Outbox workers MUST deliver through authenticated `POST /internal/v1/{consumer}/inbox/events` on the consumer-owned ingress using the versioned `DeliveryEnvelopeV1` request DTO. The request MUST carry `X-Internal-Service-Token`, `X-Correlation-Id`, and `X-Deadline-At`; the endpoint MUST never be exposed through the public Gateway or browser. The receiver MUST verify that `{consumer}` matches its authenticated service identity and that the envelope `destination` matches the same identity; a mismatch MUST be non-retryable with no business effect. The receiver MUST return a safe acknowledgement containing `eventId`, `schemaVersion`, `correlationId`, `acceptedAtUtc`, and delivery status. Authorized operators MUST be able to inspect failed delivery and replay an approved event safely through service-local operational controls protected by administrative authorization and audit evidence; no public operator route or broker is permitted.
- **FR-016**: `DeliveryEnvelopeV1` MUST be versioned and include the approved event ID, event type, source, destination, aggregate identity where applicable, schema version, occurrence time, correlation ID, delivery status/attempt metadata, and approved payload. A consumer MUST validate the envelope and confirm route/destination identity consistency before applying a business effect.
- **FR-017**: Breaking contract changes MUST use a new route or schema version, migration notes, compatibility tests, and dependent-owner approval; additive compatibility MUST be proven by shared fixtures.
- **FR-018**: Trading MUST use the approved authenticated Portfolio reservation endpoints for cash/holdings reserve, state lookup, commit, release, and reconcile, with operation-scoped idempotency and Portfolio-authoritative outcomes.
- **FR-019**: Portfolio MUST use authenticated Market Data internal reads for valuation values and freshness and MUST NOT read Market Data’s PostgreSQL schema or Redis directly.
- **FR-020**: Trading MUST use authenticated Market Data communication where its service contract requires market validation or execution monitoring; browser display events MUST NOT be accepted as the execution contract.
- **FR-021**: Trading’s execution-monitoring path MUST use the approved authenticated internal execution WebSocket with Trading-owned subscription lifecycle, sequence/recovery handling, and `market-data.realtime-price.updated`; realtime tick delivery MUST remain outside the transactional outbox, and the path MUST remain independent of browser viewers and the browser display stream.
- **FR-022**: Portfolio MUST use `POST /internal/v1/market/valuations` with `MarketValuationRequestV1` and `MarketValuationResponseV1` under `Contract-Version: 1`; only `portfolio-service` may call it, it is read-only and requires no idempotency key, and unavailable prices MUST remain explicit through nullable `price`, freshness, and non-sensitive reason fields.
- **FR-023**: Identity, Market Data, Trading, and Portfolio MUST write only their own schemas and migration histories; API Gateway, Service Registry, frontend, and shared test infrastructure MUST NOT own business records.
- **FR-024**: Shared contract fixtures and test utilities MUST cover REST shapes, token requirements, receiver allowlists, DTO/event compatibility, error classification, correlation/deadline propagation, idempotency, duplicate delivery, replay, and no-unapproved-broker checks.
- **FR-025**: Security, integration, failure-path, concurrency/idempotency, migration/ownership, and service-boundary tests MUST provide evidence for every applicable acceptance scenario.
- **FR-026**: Logs, errors, metrics, audit records, fixtures, and replay output MUST exclude or redact tokens, Basic credentials, authorization material, secrets, and restricted domain payloads.
- **FR-027**: The frontend MUST consume only approved Gateway-visible `/api/v1/**` outcomes where needed; it MUST NOT call `/internal/v1/**`, read service delivery records, or access service databases.
- **FR-028**: Service Registry MUST be treated as the discovery dependency for locating service instances; this feature MUST NOT make the Registry an owner of business data or a substitute for receiver authentication.
- **FR-029**: Stateful delivery, inspection, replay, and reconciliation operations MUST create an append-only audit record containing actor, action, target, timestamp, outcome, correlation ID, and schema version; sensitive payloads MUST be excluded or redacted.
- **FR-030**: A receiver MUST reject any request where the `{consumer}` route segment or `DeliveryEnvelopeV1.destination` does not match the authenticated receiving service identity; these mismatches MUST be classified as non-retryable and MUST produce no business effect.

### Non-Functional Requirements

- **NFR-001 Security**: Receiver-side authentication and authorization MUST remain effective when Gateway controls, frontend controls, or caller headers are bypassed.
- **NFR-002 Compatibility**: A supported additive contract change MUST pass all existing consumer fixtures; a breaking change MUST be rejected until versioned migration evidence exists.
- **NFR-003 Reliability**: Restart, duplicate delivery, lost acknowledgement, dependency timeout, discovery failure, and exhausted retry cases MUST leave an inspectable and recoverable state without duplicate financial effects.
- **NFR-004 Observability**: Every request and delivery chain MUST be traceable by correlation ID with safe status, attempt, retry, and failure classification; no sensitive payload is required for diagnosis.
- **NFR-005 Data ownership**: No implementation or test fixture may require cross-schema writes, cross-service JPA entities, direct database access, or an unapproved broker.
- **NFR-006 Performance and boundedness**: Durable delivery MUST allow no more than 5 attempts with backoff delays of 1 second, 5 seconds, 30 seconds, 2 minutes, and 5 minutes; it MUST not retry after `X-Deadline-At`; inspection queries MUST return no more than 100 records per page; and one operator replay action MUST target one event and allow no more than 3 replay attempts for that event. No new unapproved SLO is introduced by PLAT-009.
- **NFR-007 Recovery**: Outbox and inbox processing MUST resume safely after worker/service restart and must expose enough non-sensitive state for reconciliation.
- **NFR-008 Worker operations**: Each applicable delivery worker MUST expose liveness and readiness health checks plus metrics for pending, claimed, retrying, failed, and exhausted delivery, claim age, retry count, and failure counters. Operational diagnostics MUST retain safe correlation IDs without tokens or sensitive payloads, and health/readiness/metrics verification MUST be included in release evidence.

### Key Entities

- **Service token**: Short-lived signed credential issued by Identity to a configured service identity and validated independently by each receiver.
- **Internal request context**: Version marker, correlation ID, deadline metadata, service identity, caller permission, and mutation idempotency key.
- **Versioned DTO**: Owning-service request or response shape with explicit compatibility and validation rules.
- **Outbox event envelope**: Producer-owned durable event metadata and approved payload linked atomically to the producer’s domain change.
- **Inbox/deduplication record**: Consumer-owned record of event receipt, validation, processing state, attempt/failure information, and duplicate protection.
- **Delivery attempt/failure**: Non-sensitive operational record of a claim, outcome, retry classification, next attempt, and correlation chain.
- **Reservation operation**: Trading-to-Portfolio operation identified by its approved order/reservation/operation idempotency scope and authoritative Portfolio result.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of contract-test internal requests without valid receiver-accepted service identity are rejected without a domain side effect.
- **SC-002**: 100% of accepted internal requests and delivery records in test evidence contain a correlation ID and explicit supported contract/schema version.
- **SC-003**: 100% of producer transaction tests show domain change and outbox record commit together or neither committed.
- **SC-004**: 100% of duplicate-delivery and approved-replay tests, including the deterministic test-only consumer harness, produce at most one observable consumer/test business effect.
- **SC-005**: 100% of business/non-transient failures in classification tests avoid automatic retry, while approved transient failures stop at 5 attempts using the 1-second, 5-second, 30-second, 2-minute, and 5-minute backoff sequence, never retry after the deadline, and remain inspectable within the 100-record page limit.
- **SC-006**: 100% of Trading–Portfolio reservation contract tests preserve idempotency and return the Portfolio-authoritative outcome under duplicate, timeout, and retry conditions.
- **SC-007**: 100% of applicable Market Data internal-call tests prove that Portfolio/Trading use approved contracts and do not access Market Data schema or Redis directly.
- **SC-008**: 100% of security and redaction tests find no token, Basic credential, authorization header, secret, or restricted domain payload in logs, errors, metrics, audit records, fixtures, or replay output.
- **SC-009**: 100% of compatibility, ownership, and no-unapproved-broker checks pass for the participating services before PLAT-009 is considered ready for implementation.

## Dependencies

- PLAT-002 Eureka service registration and discovery.
- PLAT-006 REST conventions, DTO validation, errors, and correlation.
- PLAT-007 service-boundary authentication and authorization.
- Identity service-token issuer and JWK endpoint.
- Identity, Market Data, Trading, and Portfolio service contracts and owner schemas.
- PostgreSQL service-owned schemas and migration support.
- API Gateway and frontend boundary contracts.
- Shared contract-test fixtures and infrastructure.

## Assumptions

- Durable delivery uses authenticated internal REST plus producer-owned outbox and consumer-owned inbox processing; no Kafka, RabbitMQ, or other broker is used for PLAT-009.
- The deterministic consumer harness is test-only shared contract infrastructure; it owns no production domain data, endpoint, schema, or business rule.
- Domain business rules remain in Identity, Market Data, Trading, and Portfolio feature stories; PLAT-009 standardizes communication and delivery behavior only.
- The Identity auth contract’s `expires_in: 60` token response and configured environment names remain authoritative until superseded by an approved contract.
- Idempotency keys are UUIDs where the project-level contract requires them; operation-specific scopes remain owned by the service contract.
- Service Registry provides discovery metadata only; receiver authentication and authorization remain service-local.
- Local and CI verification uses non-sensitive fixtures and runtime-injected secrets.

## Explicit Exclusions

- Notification and Market AI workflows, schemas, consumers, or delivery behavior; both are future-cycle services in the internal authentication contract.
- New domain business rules or endpoints for Identity, Market Data, Trading, or Portfolio beyond the communication contracts they require.
- Any browser call to `/internal/v1/**`, direct service/database access from frontend code, or Gateway ownership of service data.
- Cross-service schema writes, shared domain entities, cross-schema foreign keys, or substitute tables.
- Kafka, RabbitMQ, Redis Streams, or any other broker/transport dependency; operator inspection and replay are not exposed as a public route.
- Portfolio, Trading, Market Data, or Identity migrations whose concrete table names are not approved by the implementation plan.
- Changes to `docs/userstories/platform/PLAT-009.md` or unrelated frontend work.
