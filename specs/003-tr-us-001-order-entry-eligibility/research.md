# Research: TR-US-001 Order-Entry Eligibility Guard

**Feature**: [spec.md](./spec.md)
**Date**: 2026-09-16

## Decision 1: Keep the existing OR-001 public boundary

**Decision**: Add eligibility to `POST /api/v1/trading/orders/preview`; do not create a public `/eligibility` endpoint.

**Rationale**: The Trading contract and TR-US-001 identify OR-001 as the approved Gateway operation. A separate route would create a second public contract and allow clients to drift from the authoritative preview path.

**Alternatives considered**:

- A separate `POST /api/v1/trading/eligibility` endpoint was rejected because it duplicates the preview boundary and is explicitly out of scope.
- Frontend-only eligibility was rejected because Identity and Market Data remain authoritative and client state is untrusted.

## Decision 2: Use a reusable service-level guard

**Decision**: Implement a typed eligibility policy/port outside the controller and persistence code. The preview orchestration invokes it before preview rules; the later submit orchestration can invoke the same policy.

**Rationale**: The constitution requires business logic outside controllers and the story requires reuse by OR-002. A policy result makes `ELIGIBLE`, `ACCOUNT_INELIGIBLE`, `STOCK_NOT_TRADABLE`, and `DEPENDENCY_UNAVAILABLE` explicit and testable.

**Alternatives considered**:

- Inline checks in `TradeOrderController` were rejected because they would mix transport, dependency, and business logic.
- Reusing the current submit method directly was rejected because the scaffold currently maps a submit request to an order-shaped result and has side-effect/audit behavior not appropriate for read-only preview.

## Decision 3: Use typed synchronous internal adapters

**Decision**: Use blocking request/response clients appropriate for the existing Spring MVC service. Isolate Identity and Market Data behind typed ports and map transport, status, timeout, and contract errors centrally.

**Rationale**: The preview request needs a current decision before it can continue. Synchronous calls make ordering and fail-closed behavior explicit, while ports allow deterministic contract-faithful mocks in Sprint 1.

**Alternatives considered**:

- Direct database access was rejected by service ownership and cross-schema rules.
- Redis or a durable eligibility cache was rejected because the story forbids cached authority and durable eligibility state.
- Asynchronous events were rejected because they cannot provide a current decision for the request without adding state and replay complexity.

## Decision 4: Internal read boundaries use minimal owner-approved equivalents

**Decision**: Model Identity as a minimal current-subject eligibility read and Market Data as a minimal canonical-stock eligibility read. Use the approved Identity route `/internal/v1/identity/users/{userId}/eligibility` and Market Data route `/internal/v1/market/stocks/{stockId}/eligibility` with their approved six-field response shapes and approved dependency behavior; retain the approved public DTO shape and OR-001 public route unchanged.

**Rationale**: The repository's Identity contract defines `GET /api/v1/identity/me` and the consolidated contract resolves D-08 to that logical operation, while the internal-auth contract requires service-to-service traffic on `/internal/v1`. The approved feature-local Market Data read path avoids forwarding browser traffic, avoids trusting client headers, and keeps stock authority in Market Data without direct schema access.

**Alternatives considered**:

- Trading reading the Identity or Market Data database was rejected.
- Trading calling a public endpoint through browser/Gateway semantics was rejected because browsers must be the only public caller and internal calls require service identity.
- Inventing a broad dependency API was rejected; the feature contract limits the read to the fields required for this story.

## Decision 5: Fail closed with bounded read retry

**Decision**: Treat timeout, unavailable service, malformed response, invalid schema, missing required fields, stale result, or contradictory fields as retryable dependency unavailability. Permit at most one bounded retry for retryable transport failures and no retry for business responses or malformed contracts.

**Rationale**: An uncertain eligibility result cannot safely authorize order entry. A single bounded read retry can absorb transient connection failure without creating an unbounded dependency burst. Preview remains side-effect-free, and no order mutation is automatically replayed.

**Alternatives considered**:

- Mapping all failures to `403` was rejected because it hides operational failure and gives incorrect user guidance.
- Unlimited retries/circuit behavior was rejected because no story-specific availability policy exists and it could amplify an outage.
- Treating stale or contradictory responses as eligible was rejected on security and trading-safety grounds.

## Decision 6: No persistence or migration

**Decision**: Add no entity, table, index, migration, seed, outbox, or durable cache.

**Rationale**: OR-001 is explicitly side-effect-free and TR-US-001 requires rejected and unavailable requests to leave no Trading, Portfolio, or reservation effect. The current Trading schema and scaffold do not provide an approved persisted preview model.

**Alternatives considered**:

- Persisting an eligibility decision was rejected because it could become stale and is explicitly out of scope.
- Writing a provisional order was rejected because preview must not be treated as submission.

## Decision 7: Preserve existing frontend mutation safety

**Decision**: Add a preview lifecycle separate from the existing submit mutation lifecycle. Use Gateway Axios calls and normalized UX states; expose retry only for read-only preview.

**Rationale**: The existing frontend already has separate mutation state and shared asynchronous/accessibility components. Keeping preview separate prevents a failed preview retry from calling `submitOrder` or creating an idempotency-key confusion.

**Alternatives considered**:

- Reusing the submit mutation state for preview was rejected because the UX and replay semantics differ.
- Adding account/KYC/stock rules to React was rejected because server-side ownership and current-state authority must remain intact.

## Resolved Unknowns

- Backend baseline: Java 21 LTS and Spring Boot 4.x MVC are established by the constitution and service scaffold.
- Public route: OR-001 is established by the Trading and consolidated contracts.
- Subject authority: verified security context and Identity current eligibility are authoritative.
- Stock authority: Market Data and canonical `stockId` are authoritative.
- Persistence: none for this story.
- Local dependency behavior: contract-faithful mocks are allowed and required for unavailable/malformed matrix coverage.

## Approval Gate Resolution

The current repository has the internal authentication foundation but not complete Identity and Market Data business-read controllers. Both routes, response field sets, values, authentication, correlation, retry, freshness, and error behavior are approved in [tr-001-eligibility-boundaries.md](contracts/tr-001-eligibility-boundaries.md). This is a contract integration record, not a reason to expand TR-US-001 into dependent-service implementation.
