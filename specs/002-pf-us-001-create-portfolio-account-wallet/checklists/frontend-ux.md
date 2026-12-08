# Frontend UX Checklist: Create Portfolio Account and Wallet

**Purpose**: Validate that the PF-US-001 frontend requirements are complete, clear, consistent, and ready for review.
**Created**: 2026-09-21
**Feature**: [spec.md](../spec.md)

**Note**: This checklist evaluates requirements quality, not implementation behavior.

## Requirement Completeness

- [ ] CHK001 Are the existing protected `/portfolio/wallet` route and the prohibition on adding a new route explicitly defined? [Completeness, Spec §FR-018]
- [ ] CHK002 Are all required wallet meanings—loading, success, empty, validation, denied, unavailable, failure, zero, delayed, stale, and not-yet-loaded—specified? [Completeness, Spec §FR-019]
- [ ] CHK003 Are read-only boundaries explicit for account/wallet creation, initialization, repair, reconciliation, balance calculation, and mutation? [Completeness, Spec §FR-017, §FR-020]
- [ ] CHK004 Are privacy requirements complete for balances, account IDs, wallet IDs, request metadata, credentials, tokens, and private financial data across Redux, browser storage, URLs, logs, and diagnostics? [Completeness, Spec §FR-021]
- [ ] CHK005 Are accessibility requirements specified for semantic structure, accessible names, keyboard operation, visible focus, announcements, non-color cues, and reduced motion? [Completeness, Spec §FR-022]
- [ ] CHK006 Are 320 CSS pixel and 200% zoom requirements defined for dense wallet information, labels, scrolling, reflow, and reachable actions? [Completeness, Spec §FR-022]

## Requirement Clarity

- [ ] CHK007 Is the schema enablement gate defined with each required Portfolio-owned approval: versioned response fields, authorization semantics, empty semantics, availability/freshness meanings, safe errors, and approved fixtures? [Clarity, Spec §FR-018]
- [ ] CHK008 Is the distinction between an authoritative zero balance, empty/not-yet-created, unavailable, delayed, stale, and not-yet-loaded information unambiguous? [Clarity, Spec §FR-019, Edge Cases]
- [ ] CHK009 Is the rule that Portfolio supplies availability and freshness meanings, while the frontend only presents them, explicit enough to prevent client-side inference? [Clarity, Spec §FR-019]
- [ ] CHK010 Are safe retry and support conditions distinguished from unsafe mutation replay and timeout ambiguity? [Clarity, Spec §FR-020, Edge Cases]
- [ ] CHK011 Are safe error presentation limits explicit enough to exclude stack traces, SQL details, internal URLs, tokens, secrets, and sensitive identity information? [Clarity, Spec §FR-011, §FR-019]

## Requirement Consistency

- [ ] CHK012 Are the internal Identity-triggered creation boundary and the future read-only Gateway wallet capability consistently separated across scope, user stories, exclusions, and contract decisions? [Consistency, Spec §FR-008, §FR-009, §FR-018]
- [ ] CHK013 Do the frontend requirements consistently preserve Portfolio as the source of truth for identifiers, currency, balances, statuses, timestamps, duplicate/retrieved outcomes, availability, freshness, and safe errors? [Consistency, Spec §FR-018, §FR-019]
- [ ] CHK014 Are the requirements consistent about keeping wallet data ephemeral while allowing only approved session status and preferences to persist? [Consistency, Spec §FR-021]
- [ ] CHK015 Are design-system reuse requirements consistent with the prohibition on new fonts, icons, external UI libraries, duplicate components, and competing styling systems? [Consistency, docs/frontend/frontend-guidance.md §2–§3]

## Acceptance Criteria Quality

- [ ] CHK016 Can SC-007 objectively determine whether every approved wallet outcome is classified without presenting a non-authoritative client value as current? [Measurability, Spec §SC-007]
- [ ] CHK017 Can SC-008 objectively determine that browser traffic uses only approved Gateway paths and that wallet data is not persisted? [Measurability, Spec §SC-008]
- [ ] CHK018 Can SC-009 objectively determine the accessibility, responsive, focus, announcement, non-color, and reduced-motion obligations, including the gated case? [Measurability, Spec §SC-009]
- [ ] CHK019 Are the acceptance scenarios explicit about behavior both before and after the Portfolio schema gate opens? [Acceptance Criteria, Spec §User Story 2]

## Scenario and Edge-Case Coverage

- [ ] CHK020 Are protected entry, authorized read-only display, zero balance, legitimate empty result, and safe recovery scenarios all represented? [Coverage, Spec §User Story 2]
- [ ] CHK021 Are denied, validation, unavailable, delayed, stale, general failure, incomplete payload, and account-without-wallet integrity conditions addressed without implying browser repair? [Coverage, Spec §Edge Cases, §FR-019a]
- [ ] CHK022 Are requirements clear about preserving safe known data only when Portfolio’s approved semantics permit it? [Clarity, Spec §User Story 2 / Acceptance Scenario 3]
- [ ] CHK023 Are retry, support guidance, and no-request behavior defined for the closed schema-gate state? [Recovery, Spec §FR-018, frontend wallet gate contract]

## Dependencies and Assumptions

- [ ] CHK024 Are Portfolio schema approval, Gateway route approval, authorization behavior, safe error mapping, and approved fixtures identified as release dependencies rather than frontend assumptions? [Dependency, Spec §Dependencies]
- [ ] CHK025 Are the Gateway client, capability registry, correlation handling, shared error normalization, session lifecycle, and protected-route guard identified as preserved architecture boundaries? [Dependency, Plan §Project Structure]
- [ ] CHK026 Is the absence of a browser mutation contract explicit enough to prevent implementation from creating substitute backend behavior? [Assumption, Spec §FR-020]

## Ambiguities and Conflicts

- [ ] CHK027 Is the phrase “safe known data” constrained by an owner-approved response/error contract rather than left to frontend judgment? [Ambiguity, Spec §User Story 2 / Acceptance Scenario 3]
- [ ] CHK028 Is the status of the wallet schema gate clearly distinguished from a legitimate empty wallet result and from an unavailable Portfolio service? [Ambiguity, Spec §FR-018, §FR-019a]
- [ ] CHK029 Are all frontend acceptance claims explicitly conditional when the Portfolio-owned schema, authorization semantics, or fixtures remain unapproved? [Consistency, Spec §SC-007, §SC-009]
