# Requirements Readiness Checklist: Create Portfolio Account and Wallet

**Purpose**: Validate that PF-US-001 requirements are complete, clear, consistent, measurable, and ready for implementation task generation.

**Created**: 2026-09-11

**Feature**: [spec.md](../spec.md)

**Audience / timing**: Reviewer; pre-task-generation and pre-implementation review.

## Requirement Completeness

- [X] CHK001 - Are the primary actor, owning service, intended outcome, priority, and story identifier explicitly documented? [Completeness, Traceability, Spec §Story Traceability and Constraints]
- [X] CHK002 - Are the approved account-and-wallet scope and the explicit absence of a browser route or client-owned business state stated together? [Completeness, Spec §Scope, Spec §FR-017]
- [X] CHK003 - Are all downstream dependencies and the Identity ownership boundary documented without assigning PF-US-001 responsibility to Identity? [Completeness, Dependency, Spec §Dependencies and Assumptions]
- [X] CHK004 - Are the required account, wallet, investor-reference, and audit-outcome entities defined with their ownership and purpose? [Completeness, Spec §Key Entities, Data Model §Logical entities]
- [X] CHK005 - Are the required creation, retrieval, duplicate, failure, timeout, and reconciliation outcomes represented? [Completeness, Spec §Preconditions and Postconditions, Spec §Edge Cases]
- [X] CHK006 - Are migration, audit, correlation, redaction, observability, and verification evidence requirements included rather than left only to implementation planning? [Completeness, Spec §FR-012–FR-016, Spec §Verification Approach]

## Requirement Clarity

- [X] CHK007 - Is the Identity-triggered internal boundary clearly selected and are its approved endpoint and wire details recorded in the contract profile? [Clarity, Spec §FR-008, Contract Profile §Approved concrete v1 operation]
- [X] CHK008 - Is the authoritative source of `userId` distinguishable from the authenticated service principal that invokes the operation? [Clarity, Spec §Access and Ownership Rules, Data Model §Investor identity reference]
- [X] CHK009 - Are “one account” and “one wallet” expressed as enforceable uniqueness and one-to-one ownership rules? [Clarity, Spec §FR-003, Data Model §Relationships and invariants]
- [X] CHK010 - Is the INR-only v1 decision unambiguous, including that currency is configured by the service and cannot be caller-supplied? [Clarity, Spec §FR-004, Research §Decision 2]
- [X] CHK011 - Are “safe result,” “approved duplicate response,” “integrity conflict,” and “reconciliation” defined by observable outcome expectations? [Clarity, Spec §Edge Cases, Contract Profile §Required boundary properties]
- [X] CHK012 - Is the distinction between a repeated request, a concurrent duplicate, and an ambiguous timeout explicit? [Clarity, Spec §FR-006, Spec §Failure, retry, and timeout postconditions]
- [X] CHK013 - Are exact physical names, precision/scale, lifecycle states, error codes, idempotency scope, and audit action naming identified as approval inputs rather than silently implied? [Clarity, Spec §Contract and Decision Boundaries, Data Model §Schema and migration constraints]

## Requirement Consistency

- [X] CHK014 - Do the selected internal boundary, no-browser-route exclusion, and future-public-access restriction remain consistent across scope, access rules, functional requirements, and the contract profile? [Consistency, Spec §Scope, Spec §Access and Ownership Rules, Contract Profile §Purpose]
- [X] CHK015 - Do the one-account/one-wallet invariant and the account-without-wallet no-auto-repair decision avoid contradictory recovery behavior? [Consistency, Spec §FR-003, Spec §Edge Cases, Data Model §Operation state outcomes]
- [X] CHK016 - Do server-owned INR and zero-balance requirements align across functional requirements, entities, postconditions, and success criteria? [Consistency, Spec §FR-004, Data Model §Wallet, Spec §Success Criteria]
- [X] CHK017 - Does the transaction requirement align with the audit-failure rule and the unresolved-outcome reconciliation rule? [Consistency, Spec §FR-005 and §FR-012, Plan §Summary, Contract Profile §Transaction and audit behavior]
- [X] CHK018 - Are common safe error-envelope requirements consistent with the approved PF-US-001-specific codes and duplicate semantics? [Consistency, Spec §FR-011, Contract Profile §Required boundary properties]

## Acceptance Criteria Quality

- [X] CHK019 - Can AC-001 objectively distinguish creation from retrieval and detect a second wallet or financial effect? [Acceptance Criteria, Spec §AC-001]
- [X] CHK020 - Can AC-002 objectively identify zero available balance, zero locked balance, configured INR, and rejection of caller overrides? [Acceptance Criteria, Spec §AC-002]
- [X] CHK021 - Can AC-003 objectively distinguish safe rejection from unauthorized or partial persistence? [Acceptance Criteria, Spec §AC-003]
- [X] CHK022 - Can AC-004 objectively measure the account count, wallet count, and financial-effect count under concurrent requests? [Measurability, Spec §AC-004, Spec §SC-003]
- [X] CHK023 - Can AC-005 distinguish safe retry/reconciliation from blind mutation replay when a dependency or response is ambiguous? [Acceptance Criteria, Spec §AC-005]
- [X] CHK024 - Do SC-001 through SC-006 provide measurable thresholds or zero/100% conditions without adding an unapproved performance target? [Measurability, Spec §Success Criteria, Plan §Technical Context]

## Scenario and Edge Case Coverage

- [X] CHK025 - Are primary and existing-record flows both independently described and bounded to the same business operation? [Scenario Coverage, Spec §User Scenarios & Testing, Spec §FR-001]
- [X] CHK026 - Are invalid, missing, mismatched, unauthorized, inactive, not-found, and ineligible identity cases differentiated sufficiently for safe outcomes? [Exception Coverage, Spec §Edge Cases, Spec §FR-007]
- [X] CHK027 - Are account-without-wallet and conflicting-wallet states both defined without an automatic financial repair? [Edge Case Coverage, Spec §Edge Cases, Spec §FR-006]
- [X] CHK028 - Are repeated requests, uniqueness races, concurrent requests, and ambiguous responses covered as separate recovery/duplicate scenarios? [Recovery Coverage, Spec §AC-001, Spec §AC-004, Spec §AC-005]
- [X] CHK029 - Are dependency unavailability, persistence failure, transaction timeout, and audit-write failure covered with explicit no-partial-state expectations? [Exception Coverage, Spec §FR-005, Spec §FR-012, Spec §Failure, retry, and timeout postconditions]
- [X] CHK030 - Are clean installation, upgrade, and approved backout expectations stated for the owner-schema change? [Recovery Coverage, Spec §FR-015, Data Model §Schema and migration constraints]

## Non-Functional Requirements

- [X] CHK031 - Are authentication, caller authorization, ownership enforcement, and the prohibition on client-selected ownership identifiers specified at both boundary and service responsibilities? [Security, Spec §FR-002, Spec §Access and Ownership Rules]
- [X] CHK032 - Are prohibited sensitive values and safe response/log/audit data boundaries explicitly listed? [Security, Privacy, Spec §FR-010–FR-013, Contract Profile §Required boundary properties]
- [X] CHK033 - Are correlation, trace, request, structured operational evidence, and audit metadata requirements consistent and actionable? [Observability, Spec §FR-012–FR-013, Contract Profile §Transaction and audit behavior]
- [X] CHK034 - Are decimal-safe monetary values, non-negative balances, and configured currency precision identified as domain constraints while exact precision remains an approval input? [Financial Correctness, Spec §FR-004 and §FR-014, Data Model §Wallet]
- [X] CHK035 - Is the absence of user-facing accessibility/responsive scope explicitly justified rather than omitted? [Scope, Spec §FR-017, Spec §Verification Approach]
- [X] CHK036 - Are bounded lookup expectations and the absence of story-specific latency, throughput, retention, and availability targets stated without vague “fast” or “high-volume” language? [Performance Clarity, Plan §Technical Context]

## Dependencies, Assumptions, and Boundaries

- [X] CHK037 - Are ID-US-001, PF-SPEC-001, PLAT-005, PLAT-006, PLAT-011, and internal authentication/correlation configuration named with their required roles? [Dependencies, Spec §Dependencies]
- [X] CHK038 - Are stable logical identity, configured INR, one-operation create/retrieve, and synthetic-data assumptions explicit? [Assumptions, Spec §Assumptions]
- [X] CHK039 - Does the contract profile enumerate the approved endpoint, event exclusion, payload, and idempotency scope without inventing additional boundary behavior? [Boundary Control, Contract Profile §Compatibility and rollout gate]
- [X] CHK040 - Are all excluded workflows—funding, withdrawal, OTP, reservations, holdings, ledger, settlement, P&L, reports, notifications, and provider integration—kept outside the acceptance outcome? [Scope Control, Spec §Exclusions]

## Notes

- This checklist validates requirements quality, not implementation behavior or test execution.
- Items should be marked complete only when the specification and its design artifacts answer the question clearly and without unapproved assumptions.
