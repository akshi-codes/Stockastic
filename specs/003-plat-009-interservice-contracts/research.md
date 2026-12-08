# Research Notes: PLAT-009 Inter-Service Contracts

## Decision 1: Reuse the repository's existing service platform

- **Decision**: Extend the existing Java 21, Spring Boot 4.0.0, Spring MVC/WebFlux Gateway, Spring Security, JPA, Flyway, PostgreSQL, Eureka, native WebSocket, Maven, JUnit, Spring Security test, Rest Assured, and JaCoCo patterns already present in the services.
- **Rationale**: The feature is a cross-service contract and delivery foundation, not a request to introduce a new runtime or deployment model. Reusing the current stack keeps the work compatible with the Sprint 2 service layout and existing local test commands.
- **Rejected alternatives**: A new shared runtime, a new broker deployment, or a new contract framework would add an unapproved operational dependency.

## Decision 2: Use authenticated internal REST for durable delivery

- **Decision**: Producers persist durable delivery intent in their own transaction/outbox and deliver to authenticated, consumer-owned internal REST ingress. Consumers persist inbox/deduplication state locally and provide service-local authorized inspection/replay capabilities.
- **Rationale**: The backlog and internal authentication contract explicitly select producer-owned PostgreSQL transactional outbox plus authenticated internal REST and consumer inbox idempotency. The existing contracts do not approve Kafka, RabbitMQ, Redis Streams, direct database polling, or cross-schema access.
- **Rejected alternatives**: A broker, direct database reads/writes between services, a shared delivery database, and public operator endpoints.

## Decision 3: Propagate absolute UTC deadlines unchanged

- **Decision**: Treat `X-Deadline-At` as an absolute UTC timestamp. A receiver propagates the same value on downstream calls, rejects or stops expired work, and does not start a retry that would exceed the deadline.
- **Rationale**: This is the clarified PLAT-009 decision and makes timeout behavior deterministic across hops.
- **Rejected alternatives**: Recomputing a relative timeout at each hop or silently extending a caller's deadline.

## Decision 4: Use the approved Market Data valuation contract

- **Decision**: Portfolio calls `POST /internal/v1/market/valuations` with `MarketValuationRequestV1` (`stockIds`) and receives `MarketValuationResponseV1` (`valuations` containing `stockId`, `currency`, nullable `price`, `valuationTimestampUtc`, `freshness`, and `reason`). The endpoint is read-only, caller-restricted to `portfolio-service`, uses `Contract-Version: 1`, and is not exposed through the Gateway.
- **Rationale**: This exact route and DTO shape were approved during clarification and are now part of the feature specification.
- **Rejected alternatives**: Inventing a different route, using a private database/Redis read, or exposing the valuation call to browsers.

## Decision 5: Keep persistence physically service-owned

- **Decision**: Model outbox, inbox, attempt, replay, and failure-inspection behavior conceptually in the feature artifacts, while leaving physical entity/table names and migration details to each owning service implementation.
- **Rationale**: Existing contracts require database ownership and no cross-schema writes but do not approve shared physical table names. The implementation plan can be measurable without inventing unapproved schema artifacts.
- **Rejected alternatives**: A shared `outbox`/`inbox` schema or a cross-service database repository.

## Decision 6: Use shared contract fixtures without a shared runtime

- **Decision**: Store non-sensitive contract fixtures under `contracts/platform/fixtures/plat-009/` and execute them from the existing service-local Maven/JUnit/Security/Rest Assured suites. The fixtures are test inputs and expected outcomes, not a new deployable.
- **Rationale**: Identity, Market Data, Trading, Portfolio, Gateway/platform integration, and contract-test infrastructure need repeatable evidence while preserving service ownership.
- **Rejected alternatives**: A new shared test service, credentials in the repository, or a common production data-access module.

## Research result

The repository contracts, Sprint 2 plan, backlog entry, existing service code, and the supplied `flow 1.md` provide enough information for implementation planning after the initial clarification decisions and owner-approved A1-A5 decisions recorded in `spec.md`. Durable delivery now has an approved consumer-owned REST ingress, envelope/acknowledgement, route/destination identity validation, bounded policy, test-only consumer harness, worker operations evidence, and ownership matrix. The finalized-candle production consumer remains conditional because no consumer has been explicitly approved. No web research is required. Notification and Market AI remain excluded because they are future-cycle services in the existing internal authentication contract.
