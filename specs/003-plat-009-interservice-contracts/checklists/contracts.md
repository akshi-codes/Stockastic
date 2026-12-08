# Contracts and Reliability Requirements Checklist: PLAT-009

**Purpose**: Review whether the PLAT-009 requirements are complete, clear, consistent, measurable, and bounded before implementation handoff.
**Created**: 2026-09-16
**Reviewed**: 2026-09-17
**Feature**: [spec.md](../spec.md)

**Note**: This checklist validates the quality of the written requirements. It is not an implementation or runtime test plan.

## Requirement Completeness

- [x] CHK001 Are all participating actors explicitly identified as Identity, Market Data, Trading, Portfolio, API Gateway/platform integration, Service Registry discovery, and shared contract-test infrastructure? [Completeness, Spec §Traceability and validation basis]
- [x] CHK002 Are Notification and Market AI explicitly excluded as future-cycle services rather than implicitly treated as current participants? [Completeness, Spec §Explicit Exclusions]
- [x] CHK003 Are authenticated internal REST, service-token issuance, receiver validation, correlation, deadline, DTO versioning, error classification, outbox, inbox, reservation, valuation, ownership, testing, redaction, and Gateway/frontend boundary requirements all represented? [Completeness, Spec §FR-001–FR-030 and §NFR-008]
- [x] CHK004 Does the specification distinguish Identity's token issuance responsibility from every receiver's independent token-validation responsibility? [Completeness, Spec §FR-002–FR-003]
- [x] CHK005 Are both caller-side request context requirements and receiver-side validation requirements defined? [Completeness, Spec §FR-003–FR-008]
- [x] CHK006 Are producer atomicity, outbox claiming, restart recovery, attempt tracking, retry bounds, failure inspection, and replay all covered as separate requirement concerns? [Completeness, Spec §FR-011–FR-015]
- [x] CHK007 Are consumer inbox validation, claiming, deduplication, duplicate delivery, replay, and acknowledgement-loss behavior explicitly covered? [Completeness, Spec §FR-013–FR-015 and US2 harness scenarios]
- [x] CHK008 Are Trading-to-Portfolio reserve, state lookup, commit, release, and reconcile operations all named without introducing an unapproved alternative surface? [Completeness, Spec §FR-018]
- [x] CHK009 Does the specification define both Portfolio's Market Data valuation read and Trading's approved Market Data execution/monitoring communication boundary? [Completeness, Spec §FR-019–FR-022]
- [x] CHK010 Are database ownership, migration ownership, no cross-schema writes, no direct dependency-storage reads, and no broker dependency stated as requirements rather than only assumptions? [Completeness, Spec §FR-023, NFR-005]

## Requirement Clarity

- [x] CHK011 Is the meaning, format, propagation rule, and expiry behavior of `X-Deadline-At` unambiguous? [Clarity, Spec §FR-007, Clarifications]
- [x] CHK012 Is the source of authenticated service identity unambiguous, including the prohibition on trusting caller-supplied identity headers? [Clarity, Spec §FR-003–FR-004]
- [x] CHK013 Are the required token claims and the distinction between authentication failure and authorization failure stated precisely enough to avoid competing interpretations? [Clarity, Spec §FR-003–FR-004]
- [x] CHK014 Are required versus optional headers defined consistently for read-only calls and mutations, especially the idempotency-key exception for valuation reads? [Clarity, Spec §FR-005, FR-022]
- [x] CHK015 Is the boundary between approved existing contracts and PLAT-009's approved Market Data valuation contract clearly identified? [Clarity, Spec approved contract surfaces and approved valuation REST contract]
- [x] CHK016 Are `MarketValuationRequestV1` and `MarketValuationResponseV1` fields, nullability, freshness values, caller restriction, and unknown-field behavior sufficiently specified? [Clarity, Spec §FR-022]
- [x] CHK017 Is the phrase "approved event type" tied to an identifiable source contract wherever an event is required, without inventing an event name? [Clarity, Spec §FR-016, FR-021 and owning service contracts]
- [x] CHK018 Are "business/non-transient," "transient," "ambiguous," "expired," and "terminal" defined consistently across response errors, delivery failures, and retry behavior? [Clarity, Spec §FR-008–FR-010 and Edge Cases]
- [x] CHK019 Does the specification clearly distinguish service-local authorized inspection/replay controls from public operator routes? [Clarity, Spec §FR-015 and clarification scope]
- [x] CHK020 Are "authoritative outcome," "lookup," and "reconcile" bounded by the owning Trading/Portfolio contract rather than left to PLAT-009 interpretation? [Clarity, Spec §FR-018 and Edge Cases]

## Requirement Consistency

- [x] CHK021 Do the internal-route restrictions remain consistent with the requirement that frontend and public Gateway callers cannot invoke `/internal/v1/**`? [Consistency, Spec §FR-001, FR-027]
- [x] CHK022 Do the service-token issuance rules remain consistent with the Gateway exclusion and receiver-side validation rules? [Consistency, Spec §FR-002–FR-004]
- [x] CHK023 Are correlation ID and deadline propagation requirements consistent across synchronous REST calls, delivery records, outbox envelopes, errors, and downstream calls? [Consistency, Spec §FR-006–FR-007, NFR-004]
- [x] CHK024 Are retry rules consistent with idempotency, authoritative lookup/reconciliation, terminal business failures, and deadline enforcement? [Consistency, Spec §FR-009–FR-010, NFR-003]
- [x] CHK025 Are event ID/schema-version deduplication requirements consistent between producer outbox records, consumer inbox records, replay, and lost acknowledgement? [Consistency, Spec §FR-011–FR-017]
- [x] CHK026 Are "no broker" and "internal authenticated REST" consistent across the user story, planning assumptions, feature-local contract, and explicit exclusions? [Consistency, Spec §FR-015, Assumptions, Explicit Exclusions]
- [x] CHK027 Are service ownership requirements consistent with Gateway, Registry, frontend, and shared test infrastructure being non-owners of business data? [Consistency, Spec §FR-023, FR-028, NFR-005]
- [x] CHK028 Are Portfolio-authoritative reservation outcomes consistent with Trading being responsible for orchestration rather than reservation business rules? [Consistency, Spec §FR-018 and Assumptions]

## Acceptance Criteria Quality and Measurability

- [x] CHK029 Can each security rejection category be objectively distinguished in acceptance evidence without exposing sensitive failure details? [Measurability, Spec §SC-001, SC-008]
- [x] CHK030 Are the atomicity outcomes for producer domain change plus outbox record expressed as a measurable all-or-nothing result? [Measurability, Spec §SC-003]
- [x] CHK031 Are "at most one consumer business effect," duplicate delivery, and approved replay measurable for the same event ID and schema version? [Measurability, Spec §SC-004 and the executable harness]
- [x] CHK032 Are retry bounds, deadline stopping, and non-transient classification measurable without requiring an unapproved performance SLO? [Measurability, Spec §SC-005, NFR-006]
- [x] CHK033 Are Trading-to-Portfolio idempotency and Portfolio-authoritative outcomes measurable under duplicate, timeout, and retry scenarios? [Measurability, Spec §SC-006]
- [x] CHK034 Are ownership and no-unapproved-broker outcomes defined in a way that can produce objective release evidence? [Measurability, Spec §SC-009, NFR-005]

## Scenario and Edge-Case Coverage

- [x] CHK035 Are primary authenticated-call requirements complete for token issuance, permitted internal calls, valuation reads, and reservation calls? [Coverage, Spec US1 and US3]
- [x] CHK036 Are alternate-call requirements defined for missing correlation ID, invalid correlation ID, unsupported contract version, unknown fields, unavailable valuation, and stale valuation? [Coverage, Spec Edge Cases, FR-005, FR-022]
- [x] CHK037 Are exception requirements complete for invalid credentials, disallowed callers, insufficient permission, malformed payloads, business conflicts, dependency outage, discovery failure, timeout, and lost acknowledgement? [Coverage, Spec Edge Cases, FR-003, FR-008–FR-010]
- [x] CHK038 Are recovery requirements complete for worker restart, competing claims, pending work recovery, retry exhaustion, authorized replay, and reconciliation after ambiguous mutation outcomes? [Coverage, Recovery Flow, Spec NFR-003, NFR-007]
- [x] CHK039 Are duplicate and poison-data scenarios distinguished from transient dependency failures so that retry behavior is not ambiguous? [Coverage, Spec FR-009–FR-015 and US2 tests]
- [x] CHK040 Are browser/public Gateway attempts and direct service-database or delivery-record access covered as explicit boundary scenarios? [Coverage, Spec FR-001, FR-023, FR-027]

## Non-Functional, Security, and Observability Requirements

- [x] CHK041 Are security requirements explicit for receiver-side enforcement even when Gateway, frontend, or caller-header controls are bypassed? [Security, Spec NFR-001]
- [x] CHK042 Are least-privilege caller allowlists and operation permissions required for each approved internal surface? [Security, Spec FR-003, NFR-001]
- [x] CHK043 Are redaction requirements applied consistently to logs, errors, metrics, audit records, fixtures, and replay output? [Security, Spec FR-026, SC-008]
- [x] CHK044 Are observability requirements limited to safe correlation, status, attempt, retry, and classification information rather than requiring restricted payloads? [Observability, Spec NFR-004 and NFR-008]
- [x] CHK045 Are boundedness requirements defined for calls, claims, retries, inspection queries, and replay operations? [Non-Functional, Spec NFR-006]
- [x] CHK046 Are restart and recovery requirements stated without implying duplicate financial effects are acceptable? [Reliability, Spec NFR-003, NFR-007]

## Dependencies, Assumptions, and Exclusions

- [x] CHK047 Are PLAT-002, PLAT-006, PLAT-007, Identity/JWK, service contracts, PostgreSQL ownership, Gateway/frontend contracts, and shared fixtures identified as dependencies with clear relevance? [Dependencies, Spec Dependencies]
- [x] CHK048 Are Service Registry discovery responsibilities separated from receiver authentication and business-data ownership? [Dependency, Spec FR-028, Assumptions]
- [x] CHK049 Are assumptions about short-lived Identity tokens, runtime-injected secrets, UUID idempotency keys, and non-sensitive fixtures explicitly labeled as assumptions rather than requirements? [Assumption, Spec Assumptions]
- [x] CHK050 Are concrete physical outbox/inbox table names, new broker choices, and new domain rules excluded rather than silently deferred as implementation decisions? [Boundary, Spec Explicit Exclusions, Plan Structure Decision]
- [x] CHK051 Is unrelated frontend work protected from scope expansion while the Gateway/frontend boundary remains documented? [Boundary, Spec Explicit Exclusions, FR-027]

## Ambiguities and Conflicts

- [x] CHK052 Does the specification avoid implying that PLAT-009 owns Portfolio, Trading, Market Data, or Identity business rules? [Boundary, Spec Assumptions, Explicit Exclusions]
- [x] CHK053 Does the specification avoid implying that a shared DTO/domain library, shared schema, or direct database repository is required? [Conflict, Spec FR-023, NFR-005]
- [x] CHK054 Are newly approved route/DTO details limited to the clarified A1-A3 contracts, with the finalized-candle consumer remaining conditional on explicit approval and all other domain fields owned by their service contracts? [Ambiguity, Spec Clarifications, FR-015–FR-022]
- [x] CHK055 Does the plan's implementation sequence preserve the specification's explicit exclusions and avoid adding Notification, Market AI, a broker, a public operator route, or Gateway-owned internal data? [Consistency, Plan Summary and Implementation Sequence/Gates]
- [x] CHK056 Are append-only audit requirements explicit for actor, action, target, timestamp, outcome, correlation ID, schema version, and sensitive-payload redaction? [Completeness, Spec FR-029]
- [x] CHK057 Are the `{consumer}` route segment and envelope `destination` both required to match the authenticated receiver, with non-retryable mismatch fixtures? [Security/Consistency, Spec FR-015, FR-030]
- [x] CHK058 Is the deterministic consumer harness explicitly test-only, and are applicable worker health/readiness, metrics, correlation, and redaction checks planned? [Testability/Observability, Spec NFR-008, executable Vitest runner]

## Review notes

- CHK001–CHK010 were checked against the actor list, exclusions, FR-001–FR-030, NFR-005/NFR-008, the ownership matrix, and the service-specific sections in `spec.md`, `data-model.md`, and the feature contract.
- CHK011–CHK020 were checked against the explicit A1–A3 decisions, versioned DTO sections, error-classification table, valuation contract, reservation contract, and the clarification record in `spec.md`.
- CHK021–CHK028 were checked across `spec.md`, `plan.md`, `data-model.md`, `contracts/plat-009-internal-communication-v1.md`, and the approved repository contracts. Gateway/frontend, Registry, broker, and ownership exclusions remain consistent.
- CHK029–CHK046 were checked against the measurable success criteria, edge cases, quickstart evidence, tasks T013–T058, the shared delivery fixture, and the executable deterministic harness.
- CHK047–CHK055 were checked against the dependency list, assumptions, explicit exclusions, implementation sequence, and conditional production-consumer language. No item in this review was not applicable; therefore no separate N/A reason was required.
- CHK056–CHK058 were checked against FR-029/FR-030, NFR-008, the audit/redaction requirements, the three destination-mismatch fixture cases, and `frontend/tests/contract/plat009DeliveryHarness.test.js`.
- Exact harness runner: from `frontend`, run `npm test -- --run tests/contract/plat009DeliveryHarness.test.js`. The harness is fixture-driven, test-only, in-memory, and creates no production consumer, endpoint, database, schema, broker, or runtime service.
