# Portfolio Handoff

- Owner: Portfolio service team
- Journeys: summary, holdings, wallet, and ledger views
- Gateway: `/api/v1/portfolio`, `/api/v1/portfolio/allocation`, `/api/v1/portfolio/performance`, `/api/v1/portfolio/holdings`, `/api/v1/portfolio/wallet`, `/api/v1/portfolio/wallet/ledger` (v1)
- Auth: authenticated; sensitive values never persist in browser state
- Fixtures: zero, populated, stale, delayed, unavailable, and failure fixtures
- UX states: all seven normalized states with zero/stale/delayed/unavailable distinctions
- Evidence: privacy clearing, accessible table alternatives, responsive checks, and Gateway-only routing
- Limitations/contact: balances and ledger schemas remain service-owned

## Review details
- Prerequisites: Gateway available with zero, populated, stale, delayed, and unavailable fixtures.
- Run command: `npm run dev` from `frontend/`.
- Request/response examples: See the approved Portfolio Gateway contract; balances and ledger schemas remain service-owned.
- Screenshots: Capture holdings, wallet, zero, stale, delayed, and unavailable states.
- Automated results: privacy-clearing, accessible-table, responsive, and Gateway-only checks.
- Accessibility evidence: semantic data tables, text alternatives, labels, and keyboard operation.
- Responsive evidence: table reflow/controlled scrolling at 320 CSS pixels and 200% zoom.
- Contact: Portfolio service owner / Gateway contract reviewer.
