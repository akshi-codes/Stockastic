# Trading Handoff

- Owner: Trading service team
- Journeys: order review/confirmation and activity history
- Gateway: `/api/v1/trading/orders`, `/api/v1/trading/orders/preview`, `/api/v1/trading/watchlists`, `/api/v1/trading/alerts`, `/api/v1/trading/automations` (v1)
- Auth: authenticated; financial mutations require review, confirmation, and authoritative result
- Preview ownership: Trading owns authoritative eligibility and preview orchestration; React does not duplicate account, KYC, or stock-tradability rules.
- Fixtures: deterministic eligible, account-ineligible, stock-not-tradable, stock-not-found, unavailable, validation, and failure outcomes.
- UX states: preview loading, success, validation, account denial, stock denial, unavailable/retry, and failure are separate from submit mutation state.
- Evidence: Gateway-only route, correlation propagation, redacted errors, no automatic submit replay, keyboard/focus/status semantics, 320 CSS pixel and 200% zoom checks.
- Limitations/contact: preview success is not submission or execution; execution and financial rules remain service-owned.

## Review details
- Prerequisites: Gateway available with a non-production trading fixture account.
- Run command: `npm run dev` from `frontend/`.
- Request/response examples: See the approved Trading Gateway contract; financial schemas and outcomes remain service-owned.
- Screenshots: Capture review, confirmation, pending, authoritative result, duplicate, denied, and failure states.
- Automated results: duplicate-submission, no-automatic-replay, redaction, and correlation checks.
- Accessibility evidence: confirmation semantics, focus return, form errors, and status announcements.
- Responsive evidence: primary action reachability at desktop, 320 CSS pixels, and 200% zoom.
- Contact: Trading service owner / Gateway contract reviewer.
