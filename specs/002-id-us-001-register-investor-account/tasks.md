# Tasks: ID-US-001 Investor Account Registration Frontend

**Input**: Design documents from `specs/002-id-us-001-register-investor-account/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/id-auth-001-register.md, quickstart.md

## Phase 1: Setup

- [x] T001 Confirm the existing registration API adapter uses only the approved Gateway paths in `frontend/src/features/identity/api.js`
- [x] T002 Confirm the public registration route and existing shared primitives remain the feature’s integration points in `frontend/src/features/identity/screens/RegistrationScreen.jsx`

## Phase 2: Foundational safety

- [x] T003 Add focused expectations for local submission blocking and accepted-consent payload construction in `frontend/tests/integration/identityRegistration.test.js`
- [x] T004 [P] Add focused expectations for accessible field feedback and shared controls in `frontend/tests/accessibility/identityRegistration.a11y.test.js`
- [x] T005 [P] Add focused expectations for the narrow-screen registration layout contract in `frontend/tests/responsive/identityRegistration.responsive.test.js`

## Phase 3: User Story 1 - Complete registration from the public screen (Priority: P1)

**Goal**: Let a visitor make one valid, policy-backed registration attempt and receive a safe completion state.

**Independent Test**: A valid draft with both accepted consents reaches the approved submit adapter and renders only safe receipt content.

- [x] T006 [US1] Build the registration payload from accepted, policy-versioned consent records only in `frontend/src/features/identity/screens/RegistrationScreen.jsx`
- [x] T007 [US1] Use the established Button, Input, Label, and Checkbox primitives while preserving the public form fields and safe success state in `frontend/src/features/identity/screens/RegistrationScreen.jsx`

## Phase 4: User Story 2 - Correct incomplete data and consent (Priority: P1)

**Goal**: Explain missing required values locally and prevent an incomplete request without duplicating Identity’s business validation.

**Independent Test**: Each omitted field or consent produces associated guidance and no submit; correcting the draft permits one valid attempt.

- [x] T008 [US2] Add a required-value and required-consent validator that blocks incomplete drafts before calling the submit adapter in `frontend/src/features/identity/screens/RegistrationScreen.jsx`
- [x] T009 [US2] Associate local and service field errors with the corresponding controls and summary in `frontend/src/features/identity/screens/RegistrationScreen.jsx`

## Phase 5: User Story 3 - Recover safely from registration outcomes (Priority: P1)

**Goal**: Preserve safe service outcome handling and status-first recovery while a request is pending or uncertain.

**Independent Test**: Pending, validation, conflict, rate-limit, unavailable, and uncertain fixtures show the specified safe action; uncertain recovery checks status before a retry.

- [x] T010 [US3] Preserve pending duplicate-prevention and status-first uncertain recovery behavior while integrating local validation in `frontend/src/features/identity/screens/RegistrationScreen.jsx`
- [x] T011 [P] [US3] Extend recovery outcome coverage in `frontend/tests/integration/identityRegistrationRecovery.test.js`

## Phase 6: Polish and verification

- [x] T012 Run focused registration tests from `frontend/tests/integration/identityRegistration.test.js`
- [x] T013 Run accessibility and responsive registration tests from `frontend/tests/accessibility/identityRegistration.a11y.test.js` and `frontend/tests/responsive/identityRegistration.responsive.test.js`
- [x] T014 Run frontend lint and production build from `frontend/package.json`
- [x] T015 Review the final registration diff and validate no direct Identity host, browser persistence, or sensitive receipt rendering was introduced in `frontend/src/features/identity/screens/RegistrationScreen.jsx`

## Dependencies and Execution Order

- T001-T005 establish the existing contract and test safety net.
- T006-T007 deliver the valid public path.
- T008-T009 depend on T006-T007 and deliver local correction behavior.
- T010-T011 depend on the shared screen behavior and complete recovery coverage.
- T012-T015 run after implementation.

## Parallel Opportunities

- T004 and T005 can run in parallel after the screen behavior is known.
- T011 can run in parallel with the accessibility and responsive expectations.

## Implementation Strategy

1. Complete the P1 public path, then the P1 omission/consent path, then the P1 recovery path.
2. Keep API and backend files unchanged unless an analysis finding proves contract drift.
3. Validate focused suites first, followed by lint, build, and a scoped final diff review.
