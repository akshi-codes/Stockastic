# Frontend Contract

The frontend owns shared integration metadata, route policy, session status, UX state
semantics, and presentation orchestration. Identity, Market Data, Trading, and
Portfolio services own business rules, resource schemas, credentials, and durable
records.

## Design references

- [Stockastic design system](design/DESIGN.md) — Stockastic visual tokens, brand rules, and component guidance.
- [Stockastic experience spine](design/EXPERIENCE.md) — information architecture, interaction behavior, UX states, accessibility, responsive behavior, and key journeys.

These documents are draft design references. The shared UX state contract,
frontend governance rules, and service handoff contracts remain the enforceable
technical requirements when implementation details conflict.

## Ownership boundaries

| Concern | Frontend owner | Service-owned boundary |
|---|---|---|
| Canonical routes and aliases | `src/routes/routeRegistry.js` | Service handoff approves capability/resource details |
| Gateway requests | `src/api/gatewayClient.js` and feature adapters | Gateway and domain services own HTTP/WebSocket implementation |
| Session routing status | Redux session slice and bootstrap effects | Identity/Gateway Security owns cookie issuance, refresh, and revocation |
| Domain data and request orchestration | Feature-local state and presentation screens | Services own business rules, schemas, freshness, and authoritative results |
| UX states and design roles | `src/components/feedback/`, `src/components/accessibility/`, `src/components/layout/`, `src/components/ui/`, and `src/design/` | No domain-specific status semantics may override the shared contract |
| Durable browser state | Only `session.status` and `preferences` | Domain data, drafts, request metadata, caches, and secrets remain in memory |

## Route ownership

Every canonical route has one owner, visibility, authorization gate, and deep-link
outcome in [routeRegistry.js](../../frontend/src/routes/routeRegistry.js). Temporary
`/demo/*` routes are aliases only and include migration-window removal criteria.
Protected content must not render until session bootstrap has resolved.

## State ownership and persistence

Redux is limited to session lifecycle/status, safe identity summary and claims,
preferences, and explicitly approved cross-route metadata. Screen-local state owns
form drafts, validation, dialogs, tabs, sorting, chart controls, and one-off request
state. The persistence allowlist is:

- `session.status`
- `preferences`

No access or refresh credential, KYC document, bank detail, private payload, domain
cache, or form draft may be persisted.

## Contract-version change policy

The initial contract namespace is v1 and every consumed capability must declare its
contract version, compatibility window, replacement path, owner, route, and safe error
behavior in [capabilityRegistry.js](../../frontend/src/api/capabilityRegistry.js).
Service owners approve resource schemas and names. Frontend/Platform Architecture
Review approves Gateway compatibility and migration changes.

A breaking change requires a compatible replacement mapping and migration evidence before
the old mapping is removed. A temporary alias is removed only after its owning handoff
confirms the migration window has ended and canonical-route acceptance passes. The
frontend does not silently reinterpret a changed service schema or add a direct-service
fallback.

See the [handoff acceptance matrix](handoffs/acceptance-matrix.md), [evidence matrix](evidence-matrix.md),
[security review](security-review.md), [accessibility review](accessibility-review.md),
[audit boundary](audit-boundary.md), and [quickstart](../../specs/001-frontend-integration-contract/quickstart.md).
