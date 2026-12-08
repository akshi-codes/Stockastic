# Research: Shared Frontend Integration and UX Normalization Contract

## Decision 1: Use the repository-defined frontend stack

- **Decision**: Initialize the frontend as a React 18/Vite JavaScript + JSX SPA using
  React Router, Redux Toolkit with redux-persist, Axios, Tailwind CSS, Radix-style
  primitives, and the listed charting libraries only where domain contracts require.
- **Rationale**: These choices are the approved project baseline in
  `docs/requirements/PROJECT-REQUIREMENTS.md` §17.1 and align with the constitution’s
  frontend architecture constraint.
- **Alternatives considered**: A new framework or a second frontend application was
  rejected because it would create an unapproved compatibility exception and split
  the shared UX contract.

## Decision 2: Treat the Gateway mapping as a versioned frontend contract

- **Decision**: Use `/api/v1/{domain}/...` as the initial canonical path shape, with
  Identity, Market Data, Trading, and Portfolio ownership explicitly recorded in a
  capability mapping. Resource details remain service-owned and require handoff
  confirmation.
- **Rationale**: Domain prefixes make ownership and compatibility reviewable while
  preserving the constitution’s single public Gateway boundary and no-monolith rule.
- **Alternatives considered**: Flat paths were rejected for collision and ownership
  ambiguity; per-service version prefixes were rejected because the initial platform
  contract defines a shared public version namespace.

## Decision 3: Use cookie-based browser sessions

- **Decision**: Require HttpOnly, Secure, SameSite session and refresh cookies. The
  frontend stores only non-sensitive session status and preferences; it does not
  persist access/refresh tokens or private domain caches.
- **Rationale**: This minimizes browser-readable credential exposure and matches the
  clarification recorded in FE-SPEC-001. Server-side issuance, rotation, and
  revocation remain Identity/Gateway responsibilities.
- **Alternatives considered**: Browser storage for tokens was rejected for exposure
  risk; a frontend-managed access token was rejected because the feature explicitly
  excludes production token handling and prefers a cookie boundary.

## Decision 4: Centralize policy, decentralize domain presentation

- **Decision**: Centralize routes, Gateway mapping, session status, persistence policy,
  error normalization, design tokens, and reusable UX states. Keep screen-local form,
  modal, sorting, pagination, and chart-control state local to each feature.
- **Rationale**: This prevents service-demo drift while avoiding a global store that
  becomes a second business-data owner.
- **Alternatives considered**: Persisting all Redux slices was rejected because it
  increases stale and cross-user data risk; fully local state was rejected because
  route/session/accessibility policy must remain consistent.

## Decision 5: Make evidence a first-class handoff artifact

- **Decision**: Each demo must include reproducible run instructions, fixtures or test
  accounts, route/version mapping, state coverage, accessibility/responsive evidence,
  automated results, screenshots where useful, and known limitations.
- **Rationale**: The four demos are independently developed and the main frontend
  cannot safely consolidate behavior that is not contract-visible or reproducible.
- **Alternatives considered**: Screenshot-only review was rejected because it cannot
  establish Gateway routing, authorization, state transitions, privacy, or keyboard
  behavior.

## Deferred planning decisions

- Exact latency, throughput, uptime, and browser-version targets are not defined by
  this feature and must be established by the application/service performance baseline.
- Final resource names and response schemas must come from approved service contracts;
  the frontend must not invent incompatible payloads.
- The exact implementation of cookie rotation, CSRF protection, and server-side
  session storage belongs to the Identity/Gateway security design.
