# Data Model: PLAT-009 Inter-Service Contracts

This model is logical. Each service owns its physical persistence and migration. No shared table, shared schema, or cross-schema write is approved by this feature.

## Service token

- `token`: signed service credential issued by Identity.
- `serviceName`: authenticated service identity used for allowlisting and authorization.
- `subject`: token subject identifying the calling service principal.
- `issuer`, `audience`, `issuedAt`, `expiresAt`: claims checked by the receiver.
- `tokenType`: internal service-token marker.
- `scopes`: permissions available to the caller.
- Sensitive token material is never logged.

## Internal request context

- `correlationId`: caller-supplied or generated trace identifier; propagated unchanged.
- `deadlineAt`: absolute UTC timestamp from `X-Deadline-At`; propagated unchanged.
- `contractVersion`: version selected by `Contract-Version`.
- `idempotencyKey`: required for approved mutation operations; not used for the read-only valuation call.
- `callerService`: authenticated service identity derived from the token, never trusted from an ordinary request header.

## Versioned DTO

- `contractVersion`: explicit wire version.
- `requestPayload` or `responsePayload`: schema validated at the service boundary.
- Compatibility rule: additive, optional response fields may be introduced within a compatible version; incompatible changes require a new version and explicit consumer tests.
- DTOs are transport types, not shared domain entities.

## Versioned delivery envelope

- `contractVersion`: internal transport contract version.
- `eventId`: stable delivery identity.
- `eventType`: only an event type already approved by the owning service contract.
- `source`, `destination`: producer and consumer service identities.
- `aggregateReference`: producer-owned aggregate identity where applicable.
- `schemaVersion`: payload schema version used for compatibility and deduplication.
- `occurrenceTime`: producer event occurrence timestamp.
- `correlationId`: propagated request/delivery correlation identifier.
- `deliveryStatus`, `attemptMetadata`: safe delivery state and attempt information.
- `payload`: approved, versioned, non-sensitive transport payload.
- Durable delivery ingress is the consumer-owned `POST /internal/v1/{consumer}/inbox/events` route. The request DTO is `DeliveryEnvelopeV1`.
- The safe acknowledgement contains only `eventId`, `schemaVersion`, `correlationId`, `acceptedAtUtc`, and delivery status. The ingress requires `X-Internal-Service-Token`, `X-Correlation-Id`, and `X-Deadline-At` and is never public Gateway- or browser-visible.
- The `{consumer}` route segment and envelope `destination` must each equal the authenticated receiving service identity; either mismatch is non-retryable and produces no business effect.
- Automatic delivery permits at most 5 attempts with backoff delays of 1 second, 5 seconds, 30 seconds, 2 minutes, and 5 minutes; no retry starts after `X-Deadline-At`.
- Inspection is limited to 100 records per page. One operator replay action targets one event and permits at most 3 replay attempts for that event; replay is authorized, audited, idempotent, and deduplicated.

The shared fixture at `contracts/platform/fixtures/plat-009/delivery-envelope-v1.json` checks required metadata without becoming a shared production DTO or event implementation.

## Delivery acknowledgement and policy

- `eventId`, `schemaVersion`, `correlationId`, `acceptedAtUtc`, and `deliveryStatus`: the only acknowledgement fields required by the shared durable-delivery ingress.
- `maximumAttempts`: `5`.
- `backoffDelays`: `1 second`, `5 seconds`, `30 seconds`, `2 minutes`, `5 minutes`.
- `inspectionPageSize`: maximum `100` records.
- `replayScope`: one event per operator action; maximum `3` replay attempts per event.
- `deadlineRule`: do not start or retry work after `X-Deadline-At`.

## Test-only consumer harness

- `harnessIdentity`: deterministic shared-fixture receiver identity; it is not a production service identity or deployable consumer.
- `validation`: validate `DeliveryEnvelopeV1`, event type, source, route/destination identity, destination, schema version, and payload before recording delivery.
- `deduplicationIdentity`: `(eventId, schemaVersion)`.
- `observableEffect`: one deterministic test business effect for the first valid identity; duplicate delivery and approved replay produce no second effect.
- `scope`: shared PLAT-009 contract-test fixtures only; it owns no production endpoint, database, schema, broker, or domain rule.

## Delivery-worker operations

- Applicable workers expose liveness and readiness health checks.
- Applicable workers emit safe metrics for pending, claimed, retrying, failed, and exhausted delivery, plus claim age, retry count, and failure counters.
- Operational diagnostics retain correlation IDs and safe classifications only; tokens and sensitive payloads are excluded or redacted.

## Producer outbox record

- `eventId`: stable delivery identity.
- `schemaVersion`: event/DTO version used for deduplication and compatibility.
- `eventType`: only an already approved event type may be used; no new event name is invented by this plan.
- `aggregateReference`: producer-owned business reference where applicable.
- `payload`: versioned, non-sensitive transport payload.
- `status`: pending, claimed, delivered, or failed according to the owning service's implementation.
- `attemptCount`, `nextAttemptAt`, `lastErrorClass`, `lastAttemptAt`: bounded delivery state.
- `createdAt`, `updatedAt`: audit timestamps.

## Consumer inbox/deduplication record

- `eventId`: producer delivery identity.
- `schemaVersion`: version validated for the consumer.
- `consumerService`: local consumer identity.
- `status`: received, claimed, processed, retryable-failure, or terminal-failure according to implementation.
- `attemptCount`, `claimedAt`, `nextRetryAt`, `lastErrorClass`, `lastErrorSafeSummary`: local processing state with redacted failure details.
- `processedAt`: successful completion timestamp.
- Unique invariant: a consumer processes the same `(consumerService, eventId, schemaVersion)` at most once for its business effect.

## Delivery attempt and failure inspection

- `eventId`, `attemptNumber`, `startedAt`, `finishedAt`.
- `outcome`: success, transient failure, business failure, expired, or duplicate.
- `safeErrorCode`, `safeErrorSummary`, `correlationId`.
- `replayCount` and `replayedBy` where authorized replay exists.
- Credentials, raw bearer/service tokens, secrets, and sensitive payload fields are excluded or redacted.
- Every state-changing delivery, inspection, replay, or reconciliation operation produces an append-only audit record containing `actor`, `action`, `target`, `timestamp`, `outcome`, `correlationId`, and `schemaVersion`.

## Reservation operation reference

- `operationId` or approved idempotency identity for a Trading-to-Portfolio mutation.
- `accountId`, `assetId`, `quantity`, and other domain fields only where already defined by the owning Portfolio/Trading contract.
- `state`: request/response state owned by the receiving business service; PLAT-009 transports it and does not redefine reservation business rules.
- A duplicate operation returns the owner's documented idempotent result and does not apply the business effect twice.

## Ownership matrix

| Concept | Owner | PLAT-009 responsibility |
|---|---|---|
| Service credentials and issuance | Identity | Issue approved internal service tokens and expose the existing token contract only |
| Token receiver validation | Each receiving service | Validate issuer, audience, type, expiry, service identity, scope, and allowlist |
| Market valuation data | Market Data | Serve the approved read-only valuation DTO |
| Reservation business state | Portfolio | Own reservation semantics and mutation result |
| Trading intent/orchestration | Trading | Call Portfolio using the approved authenticated contract |
| Outbox records | Producing service | Atomically persist delivery intent with producer business work |
| Inbox/deduplication records | Consuming service | Claim, deduplicate, process, retry, inspect, and replay locally |
| Test-only consumer harness | Shared contract-test infrastructure | Validate the durable envelope and prove one test effect without owning production data or a production consumer |
| Gateway/frontend access | API Gateway and frontend boundary | Keep internal routes unreachable from public/browser paths |
| Contract fixtures | Shared contract-test infrastructure | Publish non-sensitive inputs/expected outcomes without owning runtime data |

## Approved-flow ownership mapping

The following mapping records the approved A3 boundaries. A service is not made a producer or consumer merely because it participates in PLAT-009.

| Approved flow | Producer/caller | Consumer/receiver | Event/DTO identity | Status |
|---|---|---|---|---|
| Trading → Portfolio reservation | Trading | Portfolio | Portfolio-owned reservation REST surfaces; domain DTOs remain in the owning service contract | Approved authenticated internal REST; Portfolio owns ingress and reservation state |
| Portfolio → Market Data valuation | Portfolio | Market Data | `MarketValuationRequestV1` / `MarketValuationResponseV1` at `POST /internal/v1/market/valuations` | Approved authenticated read-only REST; not an inbox event |
| Market Data → Trading realtime execution prices | Market Data | Trading | `market-data.realtime-price.updated` over the approved authenticated execution WebSocket | Approved stream; not routed through the outbox |
| Market Data finalized candle | Market Data | No approved consumer yet | `MARKET_5M_CANDLE_CLOSED` | Market Data owns the producer outbox; implement a consumer only after an approved consumer is explicitly defined |

## Implementation clarification gates

- **NEEDS CLARIFICATION**: Portfolio's approved reservation paths do not define
  the business request/response DTO fields in the current service contract.
  PLAT-009 transports owner-defined JSON and does not create a generic production
  receiver that could bypass Portfolio rules.
- **NEEDS CLARIFICATION**: The authenticated Market Data execution WebSocket
  route and subscription handshake are not defined by the current contracts.
  Only the approved event shape and transport separation can be implemented until
  the owning stories publish those details.

## State transitions and invariants

1. Producer transaction commits business state and its outbox record together, or neither is committed.
2. A delivery worker claims only eligible local records and sends an authenticated REST request with correlation ID, unchanged deadline, contract version, and approved idempotency identity where required.
3. The receiver authenticates the request and verifies the route `{consumer}` and envelope `destination` match its own service identity before validating the DTO or applying a business effect.
4. The consumer claims/records the inbox identity before applying a deduplicated effect, using a local transaction/locking strategy selected by that service.
5. Business failures are terminal unless the owning contract explicitly allows correction; transient failures can retry only within the deadline and policy.
6. Expired work is not started or retried. Authorized replay creates a new controlled attempt against the same deduplication identity and records an audit outcome.
7. No service writes another service's database, schema, or delivery records.
