# Implementation Plan: ID-US-001 Investor Account Registration Frontend

**Branch**: `feature/ID-US-001-register-investor-account-frontend` | **Date**: 2026-09-22 | **Spec**: [spec.md](spec.md)

## Summary

Complete the existing public Identity registration screen. The delivered backend and Gateway contract remain unchanged. The frontend will locally prevent incomplete submissions, include only accepted current-policy consent records, use project UI primitives, and make the existing service outcomes accessible and recoverable.

## Technical Context

| Area | Decision |
| --- | --- |
| Client | React with Vite, JavaScript, React Router |
| Feature ownership | `frontend/src/features/identity` |
| Network boundary | Existing Gateway client and approved `/api/v1/identity/auth/*` routes only |
| State | Component-local transient draft, policy, outcome, receipt, and errors; no browser persistence |
| UI | Existing shared Button, Input, Label, Checkbox, AsyncState, and FormError primitives |
| Tests | Existing Vitest integration, accessibility, and responsive registration suites |

## Constitution Check

- The frontend owns presentation and local interaction only; Identity continues to own registration rules and data.
- No service host, route, request, response, migration, or persistence change is planned.
- Sensitive values stay in memory only for the active request and are not rendered in receipts or diagnostics.
- Validation evidence includes focused frontend tests plus lint and production build. A full-suite baseline issue is recorded separately if unrelated tests fail.

## Project Structure

```text
frontend/
├── src/features/identity/
│   ├── api.js
│   └── screens/RegistrationScreen.jsx
├── src/components/
│   ├── accessibility/FormError.jsx
│   ├── feedback/AsyncState.jsx
│   └── ui/{button,checkbox,input,label}.jsx
└── tests/
    ├── integration/identityRegistration*.test.js
    ├── accessibility/identityRegistration.a11y.test.js
    └── responsive/identityRegistration.responsive.test.js
```

## Implementation Approach

1. Preserve the existing approved Gateway API adapter and public route.
2. Add a small local required-value/consent validator before any submit operation.
3. Build the payload from only accepted consent records using policy versions returned by the service.
4. Replace raw controls with the established accessible primitives while retaining labels, errors, and pending-state semantics.
5. Extend focused tests for local blocking, consent payload safety, shared-control usage, recovery, accessibility, and responsiveness.

## Supporting Artifacts

- [Research](research.md) records the selected frontend decisions.
- [Transient data model](data-model.md) records browser-side data handling.
- [Contract alignment](contracts/id-auth-001-register.md) records the unchanged Gateway boundary.
- [Quickstart](quickstart.md) records local validation commands and known runtime prerequisites.

## Complexity Tracking

No constitution exceptions or new complexity are required.
