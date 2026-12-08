# Data Model: Shared Frontend Integration and UX Normalization Contract

This feature defines frontend contract metadata and transient UI state. It does not
create or own business records in Identity, Market Data, Trading, or Portfolio schemas.

## Demo Handoff Package

| Field | Description | Required |
|---|---|---|
| domain | Identity, Market Data, Trading, or Portfolio | Yes |
| owner | Service/demo owner and contact | Yes |
| journeys | Primary demo journeys and acceptance scenarios | Yes |
| runInstructions | Prerequisites and local run command | Yes |
| fixtures | Deterministic data and role-appropriate test accounts | Yes |
| gatewayMappings | References to capability mappings and contract versions | Yes |
| stateCoverage | Applicable loading, success, empty, validation, denied, unavailable, and failure states | Yes |
| evidence | Automated results, accessibility/responsive evidence, and screenshots/recordings where useful | Yes |
| limitations | Known limitations, owner, and follow-up decision | Yes |

## Gateway Capability Mapping

| Field | Description | Required |
|---|---|---|
| capability | User-facing capability name | Yes |
| domainOwner | Owning domain service | Yes |
| frontendRoute | Canonical user-facing route | Yes |
| gatewayPath | `/api/v1/{domain}/...` path or display stream | Yes |
| contractVersion | Consumed request/response contract version | Yes |
| compatibilityWindow | Supported prior/current versions | Yes |
| replacementPath | Deprecation and migration destination, if applicable | Conditional |
| authGate | Public, authenticated, KYC-gated, or admin-only | Yes |
| errorBehavior | Correlation, safe message, retry, denied, unavailable, and failure mapping | Yes |

## Route Registry Entry

| Field | Description | Required |
|---|---|---|
| route | Stable canonical frontend path | Yes |
| owner | One domain owner | Yes |
| visibility | Public or protected | Yes |
| authorization | Authentication, KYC, or admin requirement | Yes |
| deepLinkOutcome | Refresh, sign-in, denied, unavailable, not-found, or success behavior | Yes |
| alias | Temporary demo route, if any | Conditional |
| removalCriteria | Migration-window end and alias removal condition | Conditional |

## Session State

Allowed lifecycle values are `bootstrapping`, `anonymous`, `authenticated`, `expired`,
`revoked`, and `signed-out`. The state contains only non-sensitive status, user identity
summary, and authorization claims needed for routing. Session and refresh credentials
are cookie-bound and are not model fields in frontend state.

## UX State Contract

Each screen/request declares one observable outcome: `loading`, `success`, `empty`,
`validation`, `denied`, `unavailable`, or `failure`. An outcome includes a safe message,
the affected region, a recovery/next action where applicable, and data freshness meaning
where applicable. `zero`, `delayed`, `stale`, `unavailable`, and `not-yet-loaded` are
distinct data meanings, not interchangeable errors.

## Shared Design Token Set

Token groups are named roles rather than domain-specific values: color and contrast,
typography, spacing, sizing, border/radius, elevation, focus, motion preference, status
semantics, and responsive breakpoints. Domain screens consume roles; they do not create
conflicting semantic status colors or focus treatments.
