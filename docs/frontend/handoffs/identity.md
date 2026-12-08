# Identity Handoff

- Owner: Identity service team
- Journeys: sign-in, profile, and KYC eligibility
- Gateway: `/api/v1/identity/auth`, `/api/v1/identity/me`, `/api/v1/identity/profile`, `/api/v1/identity/kyc`, `/api/v1/admin/kyc` (v1)
- Auth: public sign-in; authenticated profile; KYC-gated KYC flow
- Fixtures: approved anonymous, standard, KYC, and admin accounts in `fixtureManifest.js`
- UX states: loading, success, empty, validation, denied, unavailable, failure
- Evidence: route/session, accessibility, responsive, redaction, and mutation-safety checks
- Limitations/contact: final resource schemas remain service-owned; Identity service owner is the contract contact

## Review details
- Prerequisites: Gateway available and the fixture accounts loaded.
- Run command: `npm run dev` from `frontend/`.
- Request/response examples: See the approved Identity Gateway contract; this handoff does not invent service schemas.
- Screenshots: Capture sign-in, profile, and KYC states during acceptance.
- Automated results: `npm test -- --run frontend/tests/integration/routeAndSession.test.js` (when the route suite is present).
- Accessibility evidence: keyboard-complete forms, associated errors, focus movement, and status announcements.
- Responsive evidence: desktop, 320 CSS pixel mobile, and 200% zoom checks.
- Contact: Identity service owner / Gateway contract reviewer.
