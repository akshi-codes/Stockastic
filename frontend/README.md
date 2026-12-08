# Stockastic Frontend

React 18/Vite frontend for the shared Gateway integration contract.

## Prerequisites

- Node.js 18 or newer and npm.
- A running API Gateway exposing the versioned Identity, Market Data, Trading, and Portfolio capabilities.
- Approved deterministic demo fixtures and test accounts supplied by the service handoff packages. Never use real credentials or financial records.

Fixture accounts are defined in [`tests/fixtures/fixtureManifest.js`](tests/fixtures/fixtureManifest.js): anonymous, standard authenticated, KYC-approved, and admin roles. Use only the approved non-production fixture identities.

## Gateway configuration

Create a local `.env` file when the Gateway is not available at the default `/api` path:

```dotenv
VITE_GATEWAY_BASE_URL=http://localhost:8080
VITE_CONTRACT_NAMESPACE=v1
```

`VITE_GATEWAY_BASE_URL` is the only public HTTP boundary used by the frontend. Do not put credentials, cookies, API keys, or other secrets in environment variables exposed to the browser. Session credentials are managed by the Gateway through cookies.

## Local run

From this directory, install dependencies and start the development server:

```powershell
npm install
npm run dev
```

The Vite server prints the local URL, normally `http://localhost:5173`.

During `npm run dev`, Vite proxies `/api` to `http://localhost:8080` by default.
For a remote or shared Gateway, set `VITE_GATEWAY_BASE_URL` to its origin, for
example `http://192.168.1.20:8080` (not an origin ending in `/api`).

## Checks

```powershell
npm run lint
npm run build
npm test
```

The full feature validation sequence, demo prerequisites, and evidence expectations are documented in [`../specs/001-frontend-integration-contract/quickstart.md`](../specs/001-frontend-integration-contract/quickstart.md).

## Source organization

```text
src/
├── app/              # Application bootstrap and providers
├── api/              # Gateway client, errors, configuration, and capabilities
├── components/       # Project-wide UI, layout, feedback, and accessibility primitives
├── design/           # Shared design tokens and theme
├── features/         # Domain-specific presentation, API adapters, and state
├── integration/      # Cross-domain handoff and contract helpers
├── routes/           # Route registry, guards, and fallback pages
└── store/            # Global session and preference state
```

Domain screens belong under `features/<domain>/screens/`. Domain API adapters,
state models, and route declarations stay with their feature. Reusable UI belongs
under `components/`; do not place business-domain rules in shared components.

`app/SiteShell.jsx` assembles the single shared `components/layout/Navbar.jsx`
and `Footer.jsx` for every route. `app/publicNavbar.js` owns the common
navigation and market-search configuration. Shared shell styles live in
`components/layout/layout.css`; feature-specific styles remain with their feature.

Feature ownership follows the backend service boundaries:

| Frontend feature | Owns |
|---|---|
| `features/identity/` | Authentication, registration, profile, account status, and KYC |
| `features/portfolio/` | Portfolio summary, holdings, wallet, transactions, P&L, and portfolio reports |
| `features/market/` | Discovery, stocks, quotes, history, indicators, and watchlists where applicable |
| `features/trading/` | Orders, order review, trading activity, alerts, and trading watchlists |
| `features/notifications/` | Notification inbox and notification updates |
| `features/administration/` | Administrator-only cross-domain workflows |
| `features/assistant/` | Read-only market assistant experiences |

Authentication, profile, KYC, wallet, and reports are capabilities within their
own owning domains; they are not separate top-level service folders.

## Contract and evidence references

- [Evidence matrix](../docs/frontend/evidence-matrix.md) — requirement and success-criterion traceability.
- [Handoff acceptance matrix](../docs/frontend/handoffs/acceptance-matrix.md) — Identity, Market Data, Trading, and Portfolio acceptance coverage.
- [Gateway capability contract](../specs/001-frontend-integration-contract/contracts/gateway-capability-mapping.md) — canonical paths, owners, and compatibility rules.
- [UX state contract](../specs/001-frontend-integration-contract/contracts/ux-state-contract.md) — seven normalized outcomes and data-meaning rules.
- [Quickstart validation](../specs/001-frontend-integration-contract/quickstart.md) — clean-environment, route, privacy, accessibility, and responsive evidence sequence.
- [Frontend governance](../docs/frontend/README.md) — route/state ownership, persistence allowlist, and version-change policy.
- [Security review](../docs/frontend/security-review.md), [accessibility review](../docs/frontend/accessibility-review.md), and [audit boundary](../docs/frontend/audit-boundary.md).

Keep domain data, request metadata, form drafts, caches, and sensitive session data out of durable browser storage, URLs, screenshots, and diagnostics.
