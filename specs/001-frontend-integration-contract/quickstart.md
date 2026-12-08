# Quickstart: FE-SPEC-001 Validation

This guide validates the shared frontend integration contract after the frontend shell
and service demos are available. It is a validation guide, not an implementation recipe.

## Prerequisites

1. Approved Gateway environment using the versioned mappings in
   [`contracts/gateway-capability-mapping.md`](contracts/gateway-capability-mapping.md).
2. Accepted Identity, Market Data, Trading, and Portfolio handoff packages.
3. Role-appropriate deterministic fixtures and test accounts; no real credentials or
   financial records.
4. Frontend local run command documented by the initialized `frontend/README.md`.

## Validation sequence

1. Start the Gateway and frontend using the repository’s documented local commands.
2. From a clean browser session, open each public route and confirm no private request
   is made.
3. Open each protected route while anonymous; confirm safe sign-in redirect and return
   behavior without sensitive query data.
4. Sign in with the approved fixture account; exercise identity/profile/KYC, market
   discovery/detail, trading/order activity, and portfolio/holdings/wallet routes.
5. For each domain, provide success, empty, validation, denied, unavailable, and failure
   fixtures and record the outcome against
   [`contracts/ux-state-contract.md`](contracts/ux-state-contract.md).
6. Expire or revoke the session while viewing data and during a mutation; confirm safe
   recovery, private-state clearing, no redirect loop, and no mutation replay.
7. Refresh canonical deep links, switch between two tabs, and verify route ownership,
   authorization, and cross-tab privacy behavior.
8. Run the documented unit, integration, contract, accessibility, responsive, and
   end-to-end checks. Record correlation-safe output and known limitations in each
   demo handoff package.
9. Repeat the core keyboard and responsive pass at keyboard-only operation, 320 CSS
   pixels, and 200% zoom. Confirm chart/table/live-data text alternatives.

## Expected evidence

- Route registry and Gateway capability mapping with owner and contract version.
- Four accepted handoff notes with fixtures, run instructions, state matrix, and test
  results.
- Automated results for route/session/state/privacy behavior and contract compatibility.
- Accessibility and responsive evidence for representative core flows.
- A list of known limitations with owners and follow-up decisions.
