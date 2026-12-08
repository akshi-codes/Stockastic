# PLAT-009 Planning and Verification Quickstart

This quickstart describes the evidence expected after implementation. It does not add runtime endpoints or credentials.

## Implemented PLAT-009 transport artifacts

The current implementation adds the approved Market Data valuation boundary and
owner-local transport clients without defining missing domain reservation DTOs or
creating a production durable consumer:

- Market Data: `MarketValuationController`, `MarketValuationRequestV1`,
  `MarketValuationResponseV1`, valuation service, bounded delivery policy, and
  opt-in producer-worker health/metrics support.
- Portfolio: authenticated `MarketDataValuationClient` using Service Registry
  discovery and local valuation DTOs.
- Trading: authenticated `PortfolioReservationClient` for the six approved
  routes, with UUID mutation idempotency validation, plus the approved execution
  event DTO. Portfolio reservation business DTOs/state remain owner-story work.
- Shared fixtures: the deterministic harness remains test-only and is the exact
  executable evidence for duplicate/replay/destination validation.

The Market Data producer worker remains opt-in until an approved finalized-candle
consumer mapping exists. Portfolio and Trading do not receive unconditional
delivery workers, inbox tables, inspection endpoints, or replay controls.

Two owner-contract gates remain explicit: Portfolio reservation business DTOs and
the Market Data/Trading execution WebSocket route/handshake are **NEEDS
CLARIFICATION** in the existing contracts. Do not fill either gap with guessed
fields, routes, or domain behavior.

## Prerequisites

- Java 21 and the repository Maven wrappers where available.
- Local PostgreSQL through the repository's Compose setup for persistence/integration tests.
- Runtime-injected service-token issuer credentials and test-only signing/JWK configuration; never commit credentials.
- The approved contracts in `contracts/` and the feature-local contract in `specs/003-plat-009-interservice-contracts/contracts/`.

## Verify the package

```powershell
Get-Content .\specs\003-plat-009-interservice-contracts\spec.md
Get-Content .\specs\003-plat-009-interservice-contracts\plan.md
Get-Content .\specs\003-plat-009-interservice-contracts\data-model.md
Get-Content .\specs\003-plat-009-interservice-contracts\contracts\plat-009-internal-communication-v1.md
```

Confirm that the approved A1-A3 decisions are present before implementation: `POST /internal/v1/{consumer}/inbox/events` with `DeliveryEnvelopeV1`, the safe acknowledgement fields and required headers, the 5-attempt/backoff/deadline policy, and the approved ownership matrix. No unresolved clarification marker should remain for these decisions.

## Service-local test commands

Run the existing unit/contract/security suites for each participant:

```powershell
.\mvnw.cmd -f services/identity-service/pom.xml -B test
.\mvnw.cmd -f services/market-data-service/pom.xml -B test
mvn -f services/portfolio-service/pom.xml -B test
.\mvnw.cmd -f services/trading-service/pom.xml -B test
mvn -f services/api-gateway/pom.xml -B test
```

Where a service's README requires the wrapper or local Maven instead, follow that service's existing command. Do not add a second build system.

## Integration and boundary evidence

1. Start the repository PostgreSQL dependency with the existing Compose profile and run each service's documented PostgreSQL integration suite.
2. Issue a test-only Identity service token and call an approved internal route with `X-Correlation-Id`, absolute `X-Deadline-At`, `Contract-Version: 1`, and the required idempotency key for mutation.
3. Verify receiver-side rejection for missing, expired, malformed, wrong-audience, wrong-type, wrong-caller, and insufficient-scope tokens.
4. Verify Portfolio can call `POST /internal/v1/market/valuations` and receives `MarketValuationResponseV1`; verify unknown fields, invalid IDs, unavailable prices, freshness, and redaction behavior.
5. Verify Trading can exercise the approved Portfolio reserve/state/commit/release/reconcile surfaces with duplicate, timeout, and ambiguous-response fixtures, using authoritative lookup before another non-idempotent effect.
6. Verify internal calls cannot be reached through browser/frontend paths or the public Gateway and that no Gateway route is added for the token or valuation endpoints.
7. Verify Service Registry discovery failure is classified as transient while receiver authentication remains service-local.
8. Verify durable delivery uses `POST /internal/v1/{consumer}/inbox/events` with `DeliveryEnvelopeV1`, the three required headers, and the safe acknowledgement fields `eventId`, `schemaVersion`, `correlationId`, `acceptedAtUtc`, and delivery status.
9. Run the shared deterministic consumer harness with valid, duplicate, replay, route-consumer mismatch, envelope-destination mismatch, and route/envelope disagreement fixtures; confirm one observable test effect and non-retryable no-effect mismatches. The harness is test-only.

Run the executable harness from the frontend package:

```powershell
cd frontend
npm test -- --run tests/contract/plat009DeliveryHarness.test.js
```

This Vitest harness is fixture-driven and in-memory. It does not create a production consumer, endpoint, database, schema, broker, or runtime service.

## Durable delivery evidence

For Market Data's approved producer outbox flow and the shared deterministic test-only consumer harness, use service-local test fixtures to demonstrate:

- atomic domain change plus producer-owned outbox commit and rollback;
- safe claiming, restart recovery, attempt metadata, bounded retry, and deadline stop;
- maximum-five-attempt backoff of 1 second, 5 seconds, 30 seconds, 2 minutes, and 5 minutes, with no retry after `X-Deadline-At`;
- consumer inbox claim, duplicate delivery, lost acknowledgement, compatible replay, and one business effect;
- inspection pages capped at 100 records and one-event replay actions capped at 3 replay attempts per event;
- business versus transient classification, poison/unsupported version handling, and failure inspection;
- authorized replay with audit evidence and safe redaction;
- liveness/readiness and safe metrics for pending, claimed, retrying, failed, exhausted delivery, claim age, retry count, and failure counters;
- no cross-schema writes, no direct dependency database access, and no broker dependency.

Portfolio or Trading delivery-failure, inspection, replay, and delivery-worker evidence is conditional on a future approved production-consumer mapping. Do not add those production controls or workers unconditionally.

## Expected handoff evidence

- Contract tests for headers, token claims, DTOs, errors, and compatibility.
- Security tests for receiver authorization and Gateway/frontend exclusion.
- Integration tests for Identity, Market Data, Trading, Portfolio, and discovery paths.
- Concurrency/idempotency and failure-path tests for outbox/inbox behavior.
- Ownership/migration checks proving each service writes only its own schema.
- Logs and diagnostics reviewed for absence of tokens, credentials, authorization headers, secrets, and restricted payloads.
