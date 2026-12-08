# Feature Specification: Investor Account Registration Frontend

> 2026-09-28 amendment: [PF-US-001 registration wallet trigger](../006-registration-wallet-trigger/spec.md) supersedes the receipt-page acceptance below. Successful registration now replaces the route with public `/market/discovery`; no separate confirmation/sign-in page is rendered. The safe backend registration response is unchanged.

**Feature Branch**: `feature/ID-US-001-register-investor-account-frontend`

**Created**: 2026-09-22

**Status**: Draft

**Input**: Complete the ID-US-001 investor-account registration frontend using the approved story and frontend guidance. The Identity backend and its approved public Gateway contract are already delivered; this feature must complete the visitor-facing experience without changing that contract.

**Primary requirements sources**: [ID-US-001](../../docs/userstories/identity-service/ID-US-001.md), [frontend guidance](../../docs/frontend/frontend-guidance.md)

## Scope

**In scope**: The public registration screen, clear local guidance for required inputs and consent, accessible pending/success/error/recovery states, and frontend tests for the completed visitor journey.

**Out of scope**: Identity persistence, credential protection, identity normalization, rate limits, Gateway routing, public API changes, login, KYC, verification, and notification delivery. Those remain owned by their existing backend and platform work.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Complete registration from the public screen (Priority: P1)

As a visitor, I want to submit valid registration details and required consent so that I can begin the investor onboarding journey with a valid account.

**Why this priority**: Account creation is the first Identity-owned step in the investor journey and is required before authentication and KYC.

**Independent Test**: From a clean public registration screen, enter a valid approved registration fixture, accept the required consent, submit once, and confirm the safe completion message.

**Acceptance Scenarios**:

1. **Given** the public registration screen is available, **When** a visitor supplies all approved registration data and accepts the required consent, **Then** the visitor can submit one registration request and receives a safe creation confirmation when it succeeds.
2. **Given** registration completes, **When** the confirmation is shown, **Then** it identifies the next safe step without exposing a password, token, or another person’s account information.

### User Story 2 - Correct incomplete data and consent (Priority: P1)

As a visitor, I want clear guidance when registration data is incomplete or invalid so that I can correct it without guessing or accidentally creating an account.

**Why this priority**: Visitors should be able to correct obvious omissions before a request is sent, while the Identity service remains authoritative for all business validation.

**Independent Test**: Attempt submission with each required field or consent omitted, verify associated guidance and no outbound registration request, then correct the draft and submit it.

**Acceptance Scenarios**:

1. **Given** one or more required values or consent choices are missing, **When** the visitor submits the form, **Then** the screen identifies the omissions, moves focus to the summary, and does not send a registration request.
2. **Given** the service rejects a submitted value, **When** field-specific safe guidance is available, **Then** the screen associates that guidance with the affected fields so the visitor can correct and resubmit the same draft.

### User Story 3 - Recover safely from registration outcomes (Priority: P1)

As a visitor, I want duplicate and temporary-failure outcomes to be honest and recoverable so that retries do not create multiple accounts or expose another person’s information.

**Why this priority**: A public account flow must communicate failure honestly and prevent hurried retries from creating confusing or unsafe outcomes.

**Independent Test**: Exercise validation, conflict, rate-limit, unavailable, and uncertain-result responses; confirm the screen presents the approved safe action and prevents duplicate requests while pending.

**Acceptance Scenarios**:

1. **Given** a request is pending, **When** the visitor tries to submit again, **Then** the screen prevents an additional request and communicates that the first request is in progress.
2. **Given** the service returns a validation, conflict, rate-limit, or unavailable outcome, **When** the screen shows it, **Then** the outcome is safe, understandable, and offers only the applicable corrective action.
3. **Given** a timeout or dependency failure leaves the result uncertain, **When** the visitor asks the screen to recover, **Then** it checks the authoritative registration result before offering another submission.

### Edge Cases

- Required policy text is not available when the screen first loads.
- A visitor changes policy consent after completing other form fields.
- A password is syntactically valid but is rejected by the service’s authoritative policy.
- A visitor double-submits, refreshes, uses browser back navigation, or retries after a network timeout.
- A duplicate identity, public rate limit, or unavailable dependency is reported by the service.
- An error, log, diagnostic, or confirmation might contain a password, token, or other sensitive value.
- The form is used at 320 CSS pixels wide, at 200% zoom, or with keyboard-only navigation.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The registration screen MUST let an unauthenticated visitor enter every approved registration field and accept the currently required terms and privacy consent.
- **FR-002**: The screen MUST not send a registration request until every required local value and consent choice is present, and it MUST provide associated, actionable guidance for omissions.
- **FR-003**: The screen MUST treat the Identity service as authoritative for formats, password policy, identity uniqueness, consent validity, account creation, and account state.
- **FR-004**: The screen MUST submit only accepted required consent records and their current policy versions; it MUST not invent, persist, or submit an unaccepted consent.
- **FR-005**: While a request is pending, the screen MUST prevent duplicate submission and communicate the pending state without losing the visitor’s non-sensitive draft.
- **FR-006**: The screen MUST display safe success, validation, conflict, rate-limit, unavailable, and uncertain-result states with a corrective or recovery action appropriate to the outcome.
- **FR-007**: For an uncertain result, the screen MUST check the authoritative registration status before presenting another submission option.
- **FR-008**: The screen MUST not expose or persist passwords, tokens, or other sensitive response data in the interface, browser storage, logs, or user-visible diagnostics.
- **FR-009**: The screen MUST use the approved public registration boundary and MUST NOT bypass the platform entry point by calling an Identity service host directly.
- **FR-010**: The screen MUST support keyboard operation, visible focus, labelled controls, associated errors, non-color status cues, a usable 320 CSS-pixel layout, and 200% zoom.
- **FR-011**: Frontend evidence MUST cover the valid submission, locally blocked omissions, consent payload, duplicate-submission prevention, service outcomes, recovery path, and accessibility/responsive checks.

### Key Entities

- **Registration draft**: The transient, in-memory values a visitor enters before and during one registration attempt; it is never stored as a durable browser record.
- **Registration policy**: The service-provided required consent documents and versions that the visitor may accept for this attempt.
- **Registration receipt**: The safe, non-sensitive confirmation shown after the service creates an account.
- **Registration outcome**: The user-visible pending, validation, conflict, rate-limit, unavailable, uncertain, or resolved state used to guide the next action.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In the frontend acceptance suite, 100% of valid registration fixtures submit the approved data and show only a safe completion receipt.
- **SC-002**: In the frontend acceptance suite, 100% of attempts missing a required local value or consent are blocked before any registration request and receive associated guidance.
- **SC-003**: In the frontend acceptance suite, 100% of accepted-consent submissions contain only accepted consent records at the current required versions.
- **SC-004**: In the frontend acceptance suite, 100% of pending, validation, conflict, rate-limit, unavailable, and uncertain-result fixtures show a safe, actionable state and prevent an unsafe duplicate request.
- **SC-005**: In sampled interface, browser-storage, and user-visible diagnostic evidence, 0 passwords, tokens, or other sensitive response values are exposed or persisted.
- **SC-006**: The registration flow passes the agreed keyboard, focus, field-association, responsive 320 CSS-pixel, and 200% zoom checks without a critical accessibility defect.

## Assumptions

- The approved Identity contract already provides the registration request, policy, status, success, and safe-error behavior; this frontend feature does not modify it.
- The visitor is unauthenticated and the registration experience is public, subject to existing Gateway and service controls.
- The browser keeps the draft only in component memory. It does not store passwords, tokens, consent choices, or registration receipts across sessions.
- The registration screen uses the existing project frontend conventions and reusable primitives when they satisfy the interaction need.
- Login, refresh, logout, KYC, verification, notification delivery, Gateway routing, and backend availability remain out of scope.
