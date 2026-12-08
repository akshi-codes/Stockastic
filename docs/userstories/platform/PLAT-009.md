# PLAT-009 - Implement authenticated inter-service REST plus versioned outbox/inbox contracts

## Story Metadata and Traceability

- Epic/capability: Platform Integration and Service Communication
- Sprint/status: Sprint 2 / To Do
- Priority/estimate: High / 8 points
- Owner(s): Harsha, Pallav; Chaitanya, Aishwarya; Aparna, Nandini; Akshay, Naveen
- Owning service: All core services
- Backlog source: [PLAT-009 in backlog.md](../../planning/backlog.md#plat-009--implement-authenticated-inter-service-rest-plus-versioned-outboxinbox-contracts)
- Plan source: [Stockastic delivery plan](../../planning/plan.md)
- Contract sources: [Internal service authentication v1](../../../contracts/platform/internal-service-auth-v1.md), [Project-level contracts](../../../contracts/project-level-contracts.md), [Contracts index](../../../contracts/index.md)
- Template source: [userstory-template.md](../../templates/userstory-template.md)
- Last reviewed: 2026-09-16
- Additional developer requirements: Follow the specification-first workflow; keep each service's persistence service-owned; use only approved `/internal/v1` contracts; do not introduce an unapproved broker or cross-schema writes.

## User Story

As a delivery team,
I want authenticated inter-service REST plus versioned outbox/inbox contracts,
so that service communication is secure, reliable, observable, retryable, and compatible across independently deployed services.

## Scope

Repository: Stockastic
Module: Platform integration contracts and participating service communication boundaries
Frontend: Consume approved Gateway-visible outcomes where required; browser code must not call `/internal/v1` or access service outboxes/inboxes
Backend: Identity service-token issuance/validation dependency, authenticated internal REST clients and receivers, correlation/deadline propagation, error classification, producer-owned outbox processing, consumer inbox processing, retry/replay, and deduplication for Identity, Market Data, Trading, and Portfolio
Database: Service-owned outbox/inbox and delivery metadata only where required; each service writes only its own schema and migration history
External Services: Identity token issuer/JWK endpoint, Eureka service discovery where configured, PostgreSQL-owned service schemas; no unapproved broker

## Functional Flow

1. A participating service obtains a short-lived service token from Identity using its configured service identity and runtime-injected credential.
2. The caller sends an approved `/internal/v1/**` request with the service token, correlation context, deadline metadata, versioned DTOs, and an idempotency key for mutations.
3. The receiving service independently validates the service token, allowed caller, request version, authorization, and domain input, then returns a safe response or classified error.
4. When a workflow publishes an event, the producer writes its domain change and producer-owned outbox record in one transaction.
5. An outbox worker claims eligible records, delivers them through the approved transport, records success or failure, and retries only within the configured bounded policy.
6. The consumer validates the event type and schema version, records the event in its own inbox/deduplication boundary, and applies the consumer-side effect at most once.
7. Operators can inspect failed delivery, replay an approved event safely, and trace the workflow using the correlation ID without exposing credentials or sensitive payloads.

## Preconditions and Postconditions

### Preconditions

- PLAT-002 service discovery, PLAT-006 REST conventions, and PLAT-007 service authentication are available or explicitly fixture-backed.
- The caller and receiver have configured service identities, allowed callers, token issuer/JWK settings, and runtime-injected credentials.
- The owning service contract defines the endpoint or event name, DTOs, version, validation, authorization, idempotency behavior, and persistence owner.
- PostgreSQL and the participating service-owned schemas are available for transaction and delivery tests.

### Postconditions

- Every accepted internal request has authenticated service identity, correlation context, explicit contract version, and safe business/transient outcome handling.
- A producer domain change and its outbox record commit atomically, or neither is visible as successful.
- A delivery attempt is bounded, observable, and recoverable; duplicate delivery cannot duplicate the consumer-side effect.
- No service writes another service's schema, and no browser or public Gateway route can invoke an internal route directly.

## Business Rules and Invariants

- Internal service REST uses `/internal/v1/**` and `X-Internal-Service-Token`; browsers and public Gateway callers cannot use internal routes.
- Receivers validate token signature, issuer, audience, expiry, token type, service name, scope, and configured caller allowlist independently of Gateway routing.
- A user access token, role, Gateway proof header, or caller-supplied service header cannot substitute for an authenticated service identity.
- Correlation IDs are propagated to downstream requests, logs, errors, and outbox records. Deadline metadata is propagated and enforced according to the approved internal-client contract.
- Business failures are not retried automatically. Transient dependency failures may be retried only with bounded backoff and without replaying unsafe non-idempotent effects.
- Outbox events are producer-owned, versioned, and deduplicated by `eventId` and `schemaVersion` at the consumer boundary.
- Breaking changes require a new route or schema version, migration notes, compatibility tests, and dependent-owner approval.
- Token values, Basic credentials, authorization headers, secrets, and sensitive domain payloads are excluded from logs, errors, metrics, audit records, and replay output.
- Notification and Market AI remain excluded unless their approved service stories explicitly add them to this delivery scope.

## API Contract

### Endpoint

Service-token dependency:

```text
POST /internal/v1/identity/token
```

Approved internal REST endpoint family:

```text
METHOD /internal/v1/{service-area}/{resource}
```

Representative Trading-to-Portfolio reservation endpoints are defined by the Portfolio contract:

```text
POST /internal/v1/portfolio/reservations/cash
POST /internal/v1/portfolio/reservations/holdings
GET  /internal/v1/portfolio/reservations/{reservationId}
POST /internal/v1/portfolio/reservations/{reservationId}/commit
POST /internal/v1/portfolio/reservations/{reservationId}/release
```

PLAT-009 defines the authenticated transport, versioning, propagation, error, retry, and delivery rules. Domain request and response fields remain owned by the service-specific contract.

### Request

Service-token request:

```text
Authorization: Basic <runtime-injected-service-credentials>
Content-Type: application/json
```

Authenticated internal request requirements:

```text
X-Internal-Service-Token: <short-lived-service-token>
X-Correlation-Id: <correlation-id>
X-Idempotency-Key: <uuid-for-required-mutations>
Contract-Version: 1
```

The exact deadline metadata name and propagation format must be finalized in the PLAT-009 contract before implementation. Domain request bodies must use the owning service's approved DTO and must reject unknown or server-owned fields.

### Success Response

Service-token response:

```json
{
  "access_token": "<short-lived-service-token>",
  "token_type": "Bearer",
  "expires_in": 60
}
```

Internal REST success responses use the owning service's versioned DTO and include the propagated correlation context where defined by that contract.

Outbox event envelope:

```json
{
  "eventId": "uuid",
  "eventType": "trading.order.executed",
  "source": "trading-service",
  "destination": "notification-service",
  "aggregateType": "ORDER",
  "aggregateId": "orderId",
  "schemaVersion": "1.0.0",
  "occurredAtUtc": "2026-08-31T10:15:30Z",
  "correlationId": "corr-8c9f2d",
  "status": "PENDING_DELIVERY",
  "retryCount": 0,
  "lastError": null,
  "payload": {}
}
```

### Error Response

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "status": 503,
  "code": "DEPENDENCY_UNAVAILABLE",
  "message": "The required service is temporarily unavailable.",
  "fieldErrors": [],
  "correlationId": "correlation-id",
  "retryable": true,
  "details": {}
}
```

Error response requirements:

- `timestamp`: UTC time when the error was generated.
- `status`: HTTP status code.
- `code`: Stable, machine-readable business, validation, authentication, or dependency code.
- `message`: Safe human-readable message with no secrets or internal implementation details.
- `fieldErrors`: Optional field-level validation errors.
- `correlationId`: Identifier propagated across the request and delivery chain.
- `retryable`: Whether a bounded safe retry may be attempted.
- `details`: Optional non-sensitive, contract-approved context.

### Error Cases

- `400 Bad Request`: Invalid DTO, unsupported version, malformed propagation metadata, or validation failure; not retryable.
- `401 Unauthorized`: Missing, malformed, expired, wrong-issuer, wrong-audience, wrong-type, or invalid service token; not retryable until credentials/configuration are corrected.
- `403 Forbidden`: Authenticated service is not an allowed caller or lacks the required service permission; not retryable automatically.
- `404 Not Found`: Resource or event target is absent when the owning contract defines a non-disclosing not-found response; not retryable automatically.
- `409 Conflict`: Idempotency mismatch, duplicate incompatible version, invalid state transition, or concurrent ownership conflict; requires reconciliation or caller correction.
- `429 Too Many Requests`: Rate or delivery limit exceeded; retry only according to server-provided bounded policy.
- `500 Internal Server Error`: Unexpected service failure; safe retry depends on operation idempotency and authoritative outcome lookup.
- `503 Service Unavailable`: Dependency, discovery, database, or delivery unavailability; retryable only within the bounded policy.

## Database Changes

- Migration: Add service-local outbox/inbox and delivery-state migrations only in the owning service schemas; migration names and tables must be finalized by the implementation plan.
- Tables: Producer-owned outbox records; consumer-owned inbox/deduplication records; delivery-attempt or failure metadata where required.
- Indexes: Unique `(eventId, schemaVersion)` or the approved consumer deduplication key; indexes for pending/claimable status, next-attempt time, correlation ID, and bounded inspection queries.
- Seed data: None. Test fixtures must be deterministic and non-sensitive.

## Security

- Token or session type: Short-lived signed service JWT in `X-Internal-Service-Token`; Basic credentials are used only for service-token issuance and are runtime-injected.
- Required permissions: Receiver-side service identity, explicit allowed-caller configuration, endpoint permission, and domain authorization where applicable.
- Ownership rules: Each service owns its data, outbox, inbox, and delivery records; cross-service workflows use approved DTOs/events and scalar identifiers only.

### Authentication and Authorization

- Access classification: Authenticated service-to-service only; never public and never browser-accessible.
- Authentication behavior: Identity issues service tokens; every active receiver validates signature, issuer, audience, expiry, token type, service name, scope, and caller allowlist.
- Authorization behavior: The receiver independently authorizes the caller and operation. Gateway routing is not sufficient authorization.
- Unauthorized behavior: Return safe `401` response, do not process the request, and do not disclose token-validation details.
- Forbidden behavior: Return safe `403` response when the service is authenticated but not permitted for the operation.

## Acceptance Criteria

- [ ] Internal request/response calls authenticate service identity, propagate correlation IDs and approved deadline metadata, use versioned DTOs, and map business versus transient failures explicitly.
- [ ] The standard producer-owned outbox and consumer-owned inbox support atomic writes, claiming, bounded retry, failure inspection, approved replay, and consumer deduplication.
- [ ] Contract tests cover schema-version compatibility, authentication failures, caller allowlists, correlation propagation, retry classification, duplicate delivery, and prove that no service writes another schema or depends on an unapproved broker.
- [ ] Trading-to-Portfolio reservation communication uses the approved authenticated internal contract and preserves idempotency and authoritative outcomes.
- [ ] Sensitive credentials, authorization material, and restricted domain data are absent from logs, errors, metrics, audit records, fixtures, and replay output.

## Tests

- Unit tests: Service-token client/provider behavior, receiver authentication and allowlists, correlation/deadline propagation, DTO version validation, business/transient error classification, outbox state transitions, retry limits, and inbox deduplication.
- Integration tests: Atomic domain-plus-outbox transaction, outbox claiming and recovery, Portfolio reservation request/result flow, dependency failure handling, authoritative outcome lookup, and service-owned schema enforcement.
- Contract tests: Internal REST request/response shapes, service-token requirements, error envelope, event envelope/schema compatibility, additive and breaking-version behavior, idempotency semantics, and no-unapproved-broker checks.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

- PLAT-009 standardizes communication infrastructure and contracts; domain business rules remain in Identity, Market Data, Trading, and Portfolio stories.
- The approved transport is authenticated internal REST plus producer-owned outbox/inbox processing. No broker is added without an approved architecture decision.
- Notification and Market AI are future-cycle services and are not implemented as part of this story unless their scope is explicitly approved.

### Dependencies

- PLAT-002: Eureka registration and service discovery.
- PLAT-006: Versioned REST DTO, validation, error, and correlation conventions.
- PLAT-007: Gateway and service-boundary authentication framework.
- Identity internal service-auth contract and JWK endpoint.
- Service-specific Portfolio, Trading, Market Data, and Identity contracts.
- PostgreSQL service-owned schemas and migration support.

### Environment Configuration

- Variable or setting: `INTERNAL_AUTH_ENABLED`, `INTERNAL_AUTH_HEADER`, `INTERNAL_AUTH_ISSUER_URI`, `INTERNAL_AUTH_JWK_SET_URI`, `INTERNAL_AUTH_AUDIENCE`, `INTERNAL_AUTH_TOKEN_TTL`, `INTERNAL_AUTH_ALLOWED_CALLERS`, `INTERNAL_CLIENT_ID`, and `INTERNAL_CLIENT_SECRET`.
- Required value/source: Environment or approved secret provider; secrets must not be committed or placed in client bundles.
- Local development behavior: Use non-sensitive local fixtures and Compose-provided service connectivity; missing required secrets must fail safely.
- Secret handling: Never log, persist in frontend state, include in fixtures, expose in errors, or place in build artifacts.

## Out of Scope

- Browser access to `/internal/v1/**` or direct service/database access from the frontend.
- Cross-service database writes, shared domain entities, or a shared business schema.
- Implementing domain features that belong to PF-US-002, PF-US-003, TR-US-002, TR-US-003, MD-US-002, MD-US-004, or ID-US-002/003 beyond the communication contracts they require.
- Notification and Market AI business workflows unless separately approved.
- Introducing Kafka, RabbitMQ, or another broker not approved by the architecture and contract owners.

## Implementation Notes

- Keep shared envelope definitions, fixtures, and contract-test utilities at repository level; keep clients, controllers, workers, repositories, and security enforcement inside the owning service.
- Complete and review the contract artifacts before implementing service adapters. Update `contracts/index.md` whenever a new PLAT-009 contract is added.
- Implement and test the internal REST and outbox/inbox foundations before enabling Trading-to-Portfolio business calls.
- Preserve the existing frontend teammate's work. Frontend changes, if required by the approved task list, should consume Gateway-visible outcomes only.
- Record each completed task, commit, merge request, and validation result in the delivery tracker and final evidence.
