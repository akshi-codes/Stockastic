# Quote Requirements Checklist: Display Current Quote and Data Timestamp

**Purpose**: Review the completeness, clarity, consistency, measurability, and edge-case coverage of MD-US-004 quote, resilience, and accessible-state requirements before implementation.
**Created**: 2026-09-28
**Feature**: [spec.md](../spec.md)

**Review depth**: Standard PR/reviewer gate, focused on public API/error semantics, provider recovery, and inclusive presentation requirements.

## Requirement Completeness

- [x] CHK001 Are the allowed canonical-symbol characters, maximum decoded length, case-normalization rule, and URL-decoding failure behavior explicitly defined? [Gap, Spec §FR-002]
- [x] CHK002 Are the exact active/supported stock-master status values or eligibility predicate documented for the `STOCK_NOT_FOUND` decision? [Gap, Spec §FR-006, §FR-008]
- [x] CHK003 Are all required `UNAVAILABLE` response fields, including identity, `marketStatus`, and `providerTimestampUtc`, explicitly defined when no provider timestamp or market status can be supplied? [Gap, Spec §FR-003, §FR-007, §FR-014]
- [x] CHK004 Are accepted formats, precision/scale, non-negative rules, and nullability defined for every numeric quote field, especially `volume` and optional OHLC fields? [Gap, Spec §FR-003, §FR-013]
- [x] CHK005 Are the configured cache TTL, LIVE/DELAYED/STALE thresholds, and their relationship to one another constrained so no age can have ambiguous freshness? [Gap, Spec §FR-009, §FR-014]
- [x] CHK006 Are the public response and safe error-envelope field sets consistently specified, including the generated UTC error timestamp and contract-approved `details` contents? [Completeness, Spec §FR-005, contracts/quote-api-v1.md]
- [x] CHK007 Are requirements defined for a cache entry that deserializes successfully but fails the latest validation rules? [Gap, Spec §FR-009, §FR-011]

## Requirement Clarity and Consistency

- [x] CHK008 Is the distinction between a “reachable provider with no usable price” and an “invalid or incomplete provider response” objectively defined for borderline cases such as missing timestamp plus missing price? [Ambiguity, Spec §FR-007, §FR-012, §FR-015]
- [x] CHK009 Are the meanings and permissible values of `marketStatus` defined independently of `freshness`, including `UNAVAILABLE` and closed-market cases? [Gap, Spec §FR-003, §FR-014]
- [x] CHK010 Does the clarified v1 field schema consistently supersede legacy `price`, `change`, `dayHigh`, `dayLow`, `sourceTime`, `market`, and public `exchange` names in every relevant requirement and example? [Consistency, Spec Clarifications, contracts/quote-api-v1.md]
- [x] CHK011 Is “latest valid chart close” defined with a deterministic selection rule when multiple valid closes or equal timestamps exist? [Gap, Spec §FR-012]
- [x] CHK012 Are provider-symbol matching and timestamp validity specified precisely enough to distinguish equivalent formatting from a mismatched instrument or invalid time value? [Clarity, Spec Edge Cases, §FR-012]
- [x] CHK013 Are `503 PROVIDER_UNAVAILABLE` and `503 MARKET_DATA_UNAVAILABLE` selection rules deterministic for each dependency/coordination failure class? [Ambiguity, Spec §FR-007, §FR-015]
- [x] CHK014 Are rate/concurrency-policy denial and Gateway edge rate limiting clearly differentiated in status, code, retryability, and client message requirements? [Gap, Spec §FR-016, contracts/services/api-gateway.md]

## Acceptance Criteria and Measurability

- [x] CHK015 Are provider timeout, retry count, backoff cap, join wait, flight lease, rate, concurrency, and circuit thresholds assigned environment-specific values or acceptance ranges rather than left solely as configurable controls? [Gap, Spec §FR-016–§FR-018]
- [x] CHK016 Can “at most one bounded refresh” be measured unambiguously across a lease expiry, leader crash, Redis failover, or request cancellation? [Measurability, Spec §FR-018, SC-003]
- [x] CHK017 Are the expected outcome and timing defined for a caller whose bounded join wait expires while the shared refresh later succeeds? [Gap, Spec §FR-018, SC-003]
- [x] CHK018 Is the required cache-hit observation sufficiently specified to prove that a fresh read did not make a provider request without relying on an implementation-specific metric? [Measurability, Spec §FR-011, SC-002]
- [x] CHK019 Are the 320 CSS-pixel and 200% zoom acceptance requirements accompanied by measurable content-priority/reflow expectations for quote values, timestamp, freshness, and retry action? [Gap, Spec §FR-021, SC-005]

## Scenario and Edge-Case Coverage

- [x] CHK020 Are requirements defined for provider success arriving after the cache freshness window but before the request completes, including which timestamp determines the returned freshness? [Gap, Spec §FR-009, §FR-014]
- [x] CHK021 Are requirements defined for a stale cache entry whose canonical identity, currency, or provider listing code no longer agrees with the currently resolved stock-master record? [Gap, Spec §FR-004, §FR-009]
- [x] CHK022 Are circuit-opening, half-open probe, successful recovery, and circuit-state reset requirements specified with bounded behavior across Market Data instances? [Gap, Spec §FR-017]
- [x] CHK023 Are requirements defined for contradictory provider values, including negative volume, high below low, or last price outside the day range, and do they specify whether each field or the whole snapshot becomes invalid? [Gap, Spec §FR-012, Edge Cases]
- [x] CHK024 Are requirements defined for retryable provider responses without `Retry-After`, malformed `Retry-After`, and values exceeding the configured backoff cap? [Gap, Spec §FR-017]
- [x] CHK025 Are requirements defined for provider/caller cancellation and service restart while a refresh flight or global permit is held? [Gap, Spec §FR-018]

## Non-Functional, Security, and Accessibility Requirements

- [x] CHK026 Are metric names, allowed bounded label values, retention/alert ownership, and operational thresholds specified sufficiently to make the observability requirements actionable without identifiers as labels? [Gap, Spec Observability and Safe Logging]
- [x] CHK027 Are safe logging requirements explicit about whether canonical symbols and correlation IDs may appear in structured log fields, even though they are forbidden as unbounded metric labels? [Ambiguity, Spec Observability and Safe Logging]
- [x] CHK028 Are the public-route and direct-service-bypass requirements consistent about which boundary produces the safe error and which correlation ID it returns? [Consistency, Spec §FR-001, §FR-006, §FR-021a]
- [x] CHK029 Are screen-reader announcement priorities and wording requirements defined for loading completion, STALE, UNAVAILABLE, and retryable-error transitions without excessive repeated announcements? [Gap, Spec §FR-020, §FR-021]
- [x] CHK030 Are non-color freshness/status cues and timestamp-format/timezone requirements specified consistently enough for LIVE, DELAYED, STALE, and UNAVAILABLE states? [Completeness, Spec §FR-020, §FR-021]
- [x] CHK031 Is the manual-retry requirement explicit about whether it is available only for retryable error envelopes, whether it supersedes an in-flight request, and whether it creates an additional refresh flight? [Gap, Spec §FR-020, §FR-021]

## Dependencies and Scope Boundaries

- [x] CHK032 Is the approved Redis deployment/coordination capability identified as an implementation prerequisite, including an explicit safe behavior when it is intentionally unavailable in local environments? [Dependency, Spec Assumptions and Environment Configuration]
- [x] CHK033 Are Yahoo Chart API availability, licensing/best-effort status, expected response-version stability, and provider escalation ownership documented as release dependencies? [Dependency, Spec Assumptions and Dependencies]
- [x] CHK034 Are the exclusions for history/chart placeholders, profile fields, polling, and browser WebSockets stated consistently across the user story, specification, API contract, and frontend requirements? [Consistency, Spec Goals and Non-Goals, §FR-020, contracts/quote-api-v1.md]

## Notes

- This is a requirements-quality review checklist, not an implementation or QA test plan.
- Record requirement clarifications in `spec.md` before implementation when an item exposes an ambiguity or missing decision.
