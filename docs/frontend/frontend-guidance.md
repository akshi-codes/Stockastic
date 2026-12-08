# Frontend Development Guidance

This document is the working guide for frontend development in Stockastic. It
defines where code belongs, which project-level components must be reused, how
frontend code integrates with backend services, and which design, accessibility,
security, and validation rules apply to every frontend change.

The frontend is a React/Vite application. It communicates with backend services
through the API Gateway and does not call domain services or databases directly.

## 1. Frontend architecture

The approved source structure is:

```text
frontend/src/
├── app/              # Application bootstrap and global lifecycle
├── api/              # Gateway client, errors, configuration, capabilities
├── components/       # Project-wide reusable UI components
│   ├── accessibility/
│   ├── feedback/
│   ├── layout/
│   └── ui/
├── design/           # Design tokens and theme mappings
├── features/         # Domain-specific screens, state, and API adapters
├── hooks/             # Optional cross-feature browser and UI hooks
├── integration/      # Cross-domain handoff and contract helpers
├── routes/           # Route registry, guards, and fallback pages
└── store/            # Global session and preference state
```

Domain ownership follows backend service boundaries:

| Frontend feature | Responsibility |
|---|---|
| `features/identity/` | Authentication, registration, profile, account status, and KYC |
| `features/portfolio/` | Portfolio summary, holdings, wallet, transactions, P&L, and portfolio reports |
| `features/market/` | Market discovery, stocks, quotes, history, indicators, and market display data |
| `features/trading/` | Orders, order review, trading activity, alerts, and trading watchlists |
| `features/notifications/` | Notification inbox and notification updates |
| `features/administration/` | Administrator-only cross-domain workflows |
| `features/assistant/` | Read-only market assistant experiences |

Authentication, profile, KYC, wallet, and reports are capabilities inside their
own owning domains. They are not separate top-level service folders.

## 2. Shared components and feature components

Use project-level components whenever a component is reusable across two or more
domains or screens. Check these folders before creating a new component:

```text
frontend/src/components/accessibility/
frontend/src/components/feedback/
frontend/src/components/layout/
frontend/src/components/ui/
```

Examples of shared components include buttons, inputs, dialogs, tables, loading
states, error states, confirmation panels, focus management, status announcements,
and responsive layout primitives.

Rules:

- Reuse an existing shared component before creating another equivalent component.
- Add a project-level component only when it has a clear reusable purpose.
- Keep business rules and service-specific data out of shared components.
- Keep domain-specific components under their owning feature.
- Do not duplicate buttons, forms, dialogs, loaders, tables, or error treatments.
- Prefer extending a shared component with a controlled prop or variant rather
  than creating a visually similar copy.

Feature folders should contain the domain-specific parts of a screen:

```text
features/<domain>/
├── components/        # Components specific to this domain
├── hooks/             # Hooks specific to this domain's screens and state
├── screens/           # Route-level screens
├── api.js             # Domain API adapters using the shared Gateway client
├── state.js           # Domain presentation/state helpers
└── routes.jsx         # Domain route declarations
```

## 2.1 Hooks and ownership

Create `frontend/src/hooks/` only when a hook is genuinely reusable across two
or more domains or is application-wide. Do not add an empty root hooks folder.

Project-level hooks may cover browser or presentation concerns such as responsive
media queries, theme selection, clipboard access, or debouncing. They must not
import feature API adapters, domain Redux state, or service-specific data.

Keep a hook inside `features/<domain>/hooks/` when it coordinates that domain's
screens, state, or API adapters. Keep one-screen behavior local to its component
unless extracting a hook makes a repeated lifecycle or state concern clearer.

Rules:

- Name hooks with the `use` prefix in camelCase.
- Reuse an existing project-level hook before creating an equivalent hook.
- Do not move a feature hook to `src/hooks/` until it is proven reusable without
  domain knowledge.
- Do not put domain business rules in a project-level hook.

## 3. Screen development rules

Every screen must:

- Live under its owning `features/<domain>/` folder.
- Use the shared project components where applicable.
- Define loading, success, empty, validation, denied, unavailable, and failure
  states where the screen can encounter them.
- Distinguish zero, unavailable, delayed, stale, and not-yet-loaded values.
- Keep temporary form drafts, dialogs, tabs, sorting, and one-off request state local.
- Use Redux only for approved global state such as session status and preferences.
- Support keyboard operation, responsive layouts, visible focus, and accessible errors.
- Expose a safe recovery or next action for recoverable failures.
- Never render a client-side success state as the authoritative business outcome
  of a mutation.

Screens must not:

- Call a backend service directly.
- Access a database.
- Implement authorization decisions or financial business rules.
- Persist passwords, tokens, OTP values, KYC documents, bank details, or private
  financial payloads.
- Hide fees, locked funds, stale data, rejection reasons, or unavailable values.

## 4. API and service integration

All browser HTTP and display WebSocket traffic must use the API Gateway.

Shared Gateway infrastructure belongs in:

```text
frontend/src/api/
```

Domain-specific adapters belong in their feature folder:

```text
features/identity/api.js
features/market/api.js
features/trading/api.js
features/portfolio/api.js
```

Developers must:

- Use the existing Gateway client and feature API adapter pattern.
- Use approved `/api/v1/...` Gateway paths only.
- Never create direct service URLs or database fallbacks.
- Preserve correlation IDs and use the shared safe error normalization.
- Use idempotency keys for documented idempotent mutations.
- Do not automatically replay non-idempotent mutations after session recovery.
- Treat owning-service responses as authoritative for durable mutations.
- Keep credentials in the approved cookie-session boundary.
- Redact tokens, passwords, private payloads, internal URLs, and stack traces from
  diagnostics and test evidence.

Relevant references:

- [Frontend service contract](../../contracts/services/frontend.md)
- [API Gateway contract](../../contracts/services/api-gateway.md)
- [Gateway capability mapping](../../specs/001-frontend-integration-contract/contracts/gateway-capability-mapping.md)
- [UX state contract](../../specs/001-frontend-integration-contract/contracts/ux-state-contract.md)

## 5. State ownership and persistence

Redux is for state needed across routes or by the application shell. The current
global state boundary is:

- Session lifecycle and safe identity claims
- User preferences
- Explicitly approved cross-route metadata

Keep the following local to a screen or feature:

- Form drafts
- Field validation
- Dialog and disclosure state
- Tabs and sorting
- Chart controls
- One-off request state
- Domain caches unless explicitly approved for cross-route use

Only non-sensitive session status and preferences may be persisted. Do not persist
domain data, request metadata, form drafts, credentials, tokens, KYC documents,
bank details, or private financial records.

## 6. Design system usage

Use the existing design system before introducing new visual values:

- [Stockastic design system](./design/DESIGN.md)
- [Stockastic experience spine](./design/EXPERIENCE.md)
- [Brand colour reference](./design/BRAND_COLOURS.md)
- CSS tokens in `frontend/src/design/tokens.css`
- JavaScript mappings in `frontend/src/design/theme.js`

Use the shared:

- Color roles
- Typography roles
- Spacing scale
- Border and radius values
- Focus styles
- Status colors
- Responsive breakpoints
- Reduced-motion behavior

Do not introduce arbitrary colors, fonts, spacing, status meanings, or competing
design-token systems. Financial values must remain aligned and easy to scan.
Color must never be the only way to communicate a market, order, KYC, risk, or
alert meaning.

## 7. Brand assets

Repository brand assets are located under:

```text
frontend/public/assets/
├── fonts/
├── icons/
├── illustrations/
└── logos/
```

Use the repository assets before introducing alternatives. The canonical brand
rules are documented in [BRAND_COLOURS.md](./design/BRAND_COLOURS.md).

Rules:

- Do not recreate an existing Stockastic logo, icon, or illustration.
- Do not use random online icons, logos, or fonts without approval.
- Do not edit the original brand source files.
- Preserve approved logo proportions, clear space, and intended color treatment.
- Use `tokens.css` and `theme.js` for application colors instead of hard-coded
  color values in components.
- Use data-visualization colors only for charts and data visualizations.
- Use illustration colors only within approved illustrations.
- Do not add motion-production files or unused source artwork to the frontend.
- Confirm licensing or usage restrictions before adding any external asset.

Static assets referenced by stable URLs should use `/assets/...` paths.

## 8. Naming conventions

Use the following conventions:

| Item | Convention | Example |
|---|---|---|
| React component | PascalCase | `OrderReview.jsx` |
| Screen | PascalCase with `Screen` suffix | `WalletScreen.jsx` |
| Hook | camelCase with `use` prefix | `useSessionStatus.js` |
| API adapter | `api.js` inside its feature | `features/portfolio/api.js` |
| State helper | `state.js` inside its feature | `features/market/state.js` |
| Route module | `routes.jsx` | `features/trading/routes.jsx` |
| CSS token | kebab-case semantic variable | `--color-text-primary` |
| Static asset | lowercase descriptive name | `search.svg` |
| Route | lowercase URL segments | `/portfolio/wallet` |

Avoid generic names such as `helpers`, `common`, or `shared` when a more precise
ownership name is available.

## 9. Testing and completion checklist

Run these commands from `frontend/` for every frontend change:

```powershell
npm run lint
npm test
npm run build
```

Developers must report existing failures rather than silently ignoring them.

Depending on the change, verify:

- Public and protected route behavior
- Sign-in, expiry, revocation, and sign-out behavior
- Gateway-only request routing
- Correlation and safe error handling
- Loading, success, empty, validation, denied, unavailable, and failure states
- Duplicate-submission prevention and authoritative mutation results
- No sensitive persistence or diagnostic leakage
- Keyboard navigation and focus behavior
- Accessible names, field errors, announcements, and text alternatives
- 320 CSS pixel and 200% zoom behavior
- Responsive tables, charts, and primary actions
- Correct use of repository brand assets

## 10. Authoritative references

Use these documents when requirements or implementation choices are unclear:

- [Frontend governance](./README.md)
- [Frontend service contract](../../contracts/services/frontend.md)
- [API Gateway contract](../../contracts/services/api-gateway.md)
- [Identity service contract](../../contracts/services/identity-service.md)
- [Portfolio service contract](../../contracts/services/portfolio-service.md)
- [Frontend integration specification](../../specs/001-frontend-integration-contract/spec.md)
- [Frontend implementation plan](../../specs/001-frontend-integration-contract/plan.md)
- [Frontend quickstart](../../specs/001-frontend-integration-contract/quickstart.md)
- [UX state contract](../../specs/001-frontend-integration-contract/contracts/ux-state-contract.md)
- [Capability mapping](../../specs/001-frontend-integration-contract/contracts/gateway-capability-mapping.md)
- [Handoff acceptance matrix](./handoffs/acceptance-matrix.md)
- [Security review](./security-review.md)
- [Accessibility review](./accessibility-review.md)
- [Audit boundary](./audit-boundary.md)

When a service contract conflicts with an implementation convenience, follow the
approved service contract and raise the discrepancy with the owning service team.
