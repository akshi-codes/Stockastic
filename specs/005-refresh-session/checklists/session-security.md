# Session Security and Recovery Requirements Checklist: ID-US-003

**Purpose**: Review whether the session-refresh, current-user, browser-recovery, security, and failure requirements are complete, unambiguous, consistent, and objectively measurable before task generation and implementation.
**Created**: 2026-09-25
**Feature**: [Refresh and Restore User Session](../spec.md)

**Note**: This checklist evaluates the quality of the written requirements. It does not test the implementation.

## Requirement Completeness

- [x] CHK001 Are all account states that permit or deny refresh explicitly enumerated, including the treatment of `PENDING`, `BLOCKED`, `INACTIVE`, `DELETED`, and future unknown states? [Completeness, Spec §FR-001, Spec §FR-005]
- [x] CHK002 Is the exact scope of “related active refresh-session chain” defined so reviewers can distinguish one family, all sessions for the user, and unrelated device sessions? [Completeness, Spec §FR-006, Spec §Key Entities—Session Family]
- [x] CHK003 Are requirements documented for clearing or expiring the browser refresh cookie after every terminal refresh outcome, including replay, expiry, revocation, and account ineligibility? [Gap, Spec §FR-004–FR-006, Spec §FR-028]
- [x] CHK004 Are the complete current-user fields, nullability rules, allowed values, and role-specific applicability documented as a versioned response contract? [Completeness, Spec §FR-013–FR-017, Contract §GET `/api/v1/identity/me`]
- [x] CHK005 Are requirements defined for every supported role that can receive an access credential, including how an unsupported or newly introduced role is handled? [Coverage, Spec §FR-015, Spec §Edge Cases]
- [x] CHK006 Are refresh request protections fully specified for cookie attributes, approved origins, Gateway-only access, caching, and direct-service rejection? [Completeness, Spec §FR-009–FR-011, Plan §Constraints]
- [x] CHK007 Are audit requirements complete for actor, action, target, outcome, correlation, timestamp, schema version, and redaction across success, rejection, replay, denial, and technical failure? [Completeness, Spec §FR-012, Constitution §V]

## Requirement Clarity

- [x] CHK008 Is “currently eligible account” defined by an explicit authoritative policy rather than examples or an open-ended phrase? [Ambiguity, Spec §FR-001, Spec §FR-005]
- [x] CHK009 Is “immediately unusable” defined in terms of transaction completion and concurrent presentation so the rotation boundary has one interpretation? [Clarity, Spec §FR-002, Spec §FR-007]
- [x] CHK010 Is the authoritative outcome for a server-side rotation that commits while the browser loses the response stated separately from the required browser fail-closed outcome? [Clarity, Spec §FR-007, Spec §FR-035]
- [x] CHK011 Is “read-only request” mapped to an explicit set of eligible methods or operation classes, including the treatment of HEAD and OPTIONS? [Ambiguity, Spec §FR-024, Spec §FR-027, Frontend Contract §Runtime `401` Recovery and Replay]
- [x] CHK012 Is “temporary recovery unavailability” distinguished from terminal expiry, revocation, denial, malformed data, and unsupported browser capability with an unambiguous user-facing state? [Clarity, Spec §FR-017, Spec §FR-026, Spec §FR-030]
- [x] CHK013 Is “approved internal return destination” defined with sufficient origin, path, query, fragment, and fallback constraints to prevent open redirects? [Clarity, Spec §FR-029, Spec §User Story 3.1]
- [x] CHK014 Is the derivation of `tradingEligible` and `reviewRequired` defined for every investor account/KYC combination, including unknown future values? [Ambiguity, Spec §FR-013, Spec §FR-015, Data Model §CurrentUserContext]

## Requirement Consistency

- [x] CHK015 Is the scenario describing a “reload with a valid in-memory access credential” reconciled with the requirement that access credentials are transient and do not survive reload? [Conflict, Spec §User Story 2.1, Spec §FR-019, Spec §FR-021]
- [x] CHK016 Is the status for a verified JWT subject with an existing `accountStatus=DELETED` row versus no account row reconciled between the forbidden-account clarification and the API contract’s unauthenticated missing-account treatment? [Conflict, Spec §Clarifications, Spec §User Story 3.5, API Contract §GET `/me` Failure Behavior]
- [x] CHK017 Are the requirement to redirect a protected page once to sign-in and the planned expired/revoked recovery states consistent about which terminal outcomes redirect versus display an intermediate recovery action? [Consistency, Spec §User Story 3.1, Spec §FR-028–FR-030, Frontend Contract §Session States]
- [x] CHK018 Are refresh failure semantics consistent between transaction rollback, generic client errors, ambiguous network outcomes, and the rule that no failed operation is represented as success? [Consistency, Spec §FR-007, Spec §FR-035, API Contract §Atomicity]
- [x] CHK019 Are the stable current-user field names and account-status terminology consistent across the specification, login-compatible refresh response, `/me` contract, and frontend normalized session model? [Consistency, Spec §FR-013–FR-015, API Contract §Success Responses, Frontend Contract §Authority]
- [x] CHK020 Is ephemeral cross-tab access-token sharing consistent with the prohibition on browser-persisted credentials and clearly distinguished from persistent storage? [Consistency, Spec §FR-009, Spec §FR-021, Frontend Contract §Cross-tab Coordination]

## Acceptance Criteria Quality

- [x] CHK021 Can the “one authoritative outcome” requirement be objectively assessed with explicit commit, rollback, and response boundaries? [Measurability, Spec §FR-007]
- [x] CHK022 Are the workload, tab count, browser set, network conditions, and observation point defined for the “exactly one renewal” concurrency target? [Measurability, Spec §SC-002]
- [x] CHK023 Are “normal test conditions,” measurement start/end points, and the safely-signed-out terminal state defined for the two-second recovery target? [Ambiguity, Spec §SC-004]
- [x] CHK024 Is the evidence required to establish zero credential exposure bounded across logs, audit storage, browser storage, URLs, HTTP payloads, tracing, and diagnostics? [Measurability, Spec §SC-006]
- [x] CHK025 Are the supported desktop/mobile widths, assistive technologies, and recovery states identified for the 100% accessibility target? [Measurability, Spec §SC-009]
- [x] CHK026 Does the release-traceability criterion define the required evidence artifact and responsible reviewer for each functional, contract, security, concurrency, accessibility, and end-to-end category? [Completeness, Spec §SC-010]

## Scenario and Recovery Coverage

- [x] CHK027 Are requirements complete for the primary flow, including initial unauthorized current-user result, one refresh, fresh-header replay, authoritative revalidation, and route restoration? [Coverage, Spec §User Story 2.2, Spec §FR-018–FR-025]
- [x] CHK028 Are public-page requirements defined for both startup and runtime session failures without unwanted redirects, repeated notifications, or inaccessible recovery controls? [Coverage, Spec §User Story 3.2, Spec §FR-029–FR-030]
- [x] CHK029 Are all waiting-tab outcomes specified when the leader succeeds, is denied, receives a technical failure, times out ambiguously, signs out, or closes before publishing a result? [Coverage, Spec §FR-023, Spec §FR-032, Spec §Edge Cases]
- [x] CHK030 Is fail-closed behavior explicitly required when the browser lacks or blocks the capabilities needed for safe cross-tab coordination? [Gap, Spec §FR-023, Spec §Edge Cases, Plan §Delivery Approach 8]
- [x] CHK031 Are requirements defined for changes to account/KYC state between refresh success and the repeated current-user read, including the terminal state and absence of further renewal? [Coverage, Spec §FR-016–FR-017, Spec §Edge Cases]
- [x] CHK032 Are requirements defined for concurrent legitimate rotation and predecessor replay so the required family outcome is deterministic rather than timing-dependent? [Coverage, Spec §FR-002, Spec §FR-006–FR-007, Spec §Edge Cases]

## Edge Cases and Boundary Conditions

- [x] CHK033 Are clock-skew and exact-expiry-boundary semantics defined for access expiry, refresh absolute expiry, and response timing? [Gap, Spec §FR-003–FR-004]
- [x] CHK034 Are malformed and contradictory `/me` results defined precisely enough to cover missing fields, invalid nullability, unknown enum values, identity mismatch, and unsupported role/status combinations? [Coverage, Spec §FR-017, Spec §Edge Cases]
- [x] CHK035 Are requirements explicit about how duplicate startup, sign-out, cross-tab invalidation, and a newer sign-in are ordered when their results arrive simultaneously? [Coverage, Spec §FR-031–FR-032, Spec §SC-008]
- [x] CHK036 Is behavior defined when browser cookie protections prevent the refresh credential from being sent, including whether the outcome is anonymous, expired, unavailable, or configuration failure? [Gap, Spec §FR-004, Spec §Edge Cases]

## Non-Functional Requirements and Dependencies

- [x] CHK037 Are throttling requirements for the cookie-authenticated refresh boundary quantified or explicitly delegated to an existing approved Gateway policy? [Gap, Constitution §III, Spec §FR-026]
- [x] CHK038 Are privacy and retention expectations documented for refresh-session lineage, audit evidence, correlation identifiers, and family-revocation records? [Gap, Spec §FR-009–FR-012, Constitution §III and §V]
- [x] CHK039 Are availability and degraded-mode expectations stated separately for Identity, Gateway, current-user lookup, signing, persistence, and browser coordination dependencies? [Completeness, Spec §FR-017, Spec §FR-026, Spec §Assumptions]
- [x] CHK040 Are migration compatibility and rollback requirements explicit for both clean databases and databases containing active V4 refresh sessions? [Completeness, Plan §Delivery Approach 2, Data Model §Migration Sequence]

## Notes

- Check items off as the requirements are reviewed and amended: `[x]`.
- Record decisions or links inline beside the relevant item.
- Resolve `[Conflict]` and `[Ambiguity]` items before generating implementation tasks when they can materially change behavior.
- `[Gap]` does not automatically require new scope; it requires an explicit requirement or an intentional exclusion.
- Review completed 2026-09-25. The eight approved resolutions are encoded in `spec.md`, `plan.md`, `research.md`, `data-model.md`, both contracts, `quickstart.md`, and the canonical `ID-US-003.md` story.
- Numeric throttling remains owned by the approved Gateway policy. Because no exact Identity/platform retention duration is approved, the feature explicitly introduces no automated purge, archive, export, or deletion and retains minimum necessary lineage and audit/correlation evidence append-only pending separate lifecycle approval.
