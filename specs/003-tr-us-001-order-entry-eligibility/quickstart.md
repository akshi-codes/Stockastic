# Quickstart Validation: TR-US-001 Order-Entry Eligibility Guard

**Feature**: [spec.md](./spec.md)
**Plan**: [plan.md](./plan.md)
**Contract**: [tr-001-eligibility-boundaries.md](./contracts/tr-001-eligibility-boundaries.md)

This guide validates the read-only order-preview eligibility gate. It does not submit an order, reserve Portfolio funds/holdings, or require a database migration.

## Prerequisites

- Java 21 LTS and Maven wrapper available.
- Node.js/npm available for the existing frontend.
- Repository dependencies installed from checked-in lockfiles.
- For full integration: API Gateway, Trading, Identity, and Market Data running with approved local service authentication and non-production fixtures.
- For isolated tests: contract-faithful Identity and Market Data doubles enabled behind the named adapters.
- Never place real credentials, tokens, KYC data, or provider keys in `.env.example`, fixtures, logs, or commands.

## Isolated backend checks

From `services/trading-service`:

```powershell
.\mvnw.cmd test
.\mvnw.cmd verify
```

Expected evidence:

- Valid eligible subject + active/supported/tradable stock reaches the OR-001 preview policy.
- Account rejection occurs before the Market Data adapter is called.
- Stock rejection occurs after account approval and before preview side effects.
- Missing, malformed, stale, contradictory, timeout, and unavailable dependency responses map to retryable `503`.
- Invalid authentication maps to `401`; invalid request shape maps to `400`.
- No order row, reservation call, Portfolio call, outbox event, or durable cache entry is created for rejection or unavailability.
- Correlation ID is preserved across the request, dependency calls, response, and safe diagnostics.

## Isolated frontend checks

From `frontend`:

```powershell
npm run lint
npm test
npm run build
```

Expected evidence:

- Preview uses only the Gateway `/api/v1/trading/orders/preview` route.
- Loading prevents duplicate preview actions without presenting a submitted order.
- Validation errors associate with fields and focus the first invalid control.
- Unauthorized, denied, unavailable, and unexpected states use safe actionable copy.
- Retry is available only for retryable unavailable preview results and never calls submit.
- Status announcements, visible focus, keyboard operation, non-color cues, 320 CSS pixel reflow, and 200% zoom remain usable.

## Full Gateway scenario

1. Start the approved local Gateway, Identity, Market Data, and Trading services, or start the contract-faithful doubles.
2. Authenticate as a non-production investor fixture.
3. Open the existing Trading order-entry route through the frontend at the Gateway origin.
4. Select a fixture with a canonical `stockId` and request a preview.
5. Capture the returned correlation ID and verify that the same safe ID appears in the downstream request evidence and response.
6. Repeat the scenario for each fixture below.

## Required fixture matrix

| Fixture | Expected result | Side-effect assertion |
|---|---|---|
| Active investor, approved KYC, eligible account; active/supported/tradable stock | Existing OR-001 preview success | No order submission or reservation |
| Blocked/inactive/deleted/pending account | `403 TRADING_ACCOUNT_INELIGIBLE` | Market Data not called; no Trading/Portfolio effect |
| Non-investor role | `403 TRADING_ACCOUNT_INELIGIBLE` | No stock-data disclosure or mutation |
| KYC not approved | `403 TRADING_ACCOUNT_INELIGIBLE` | No Market Data call where account rejection is known |
| `tradingEligible=false` | `403 TRADING_ACCOUNT_INELIGIBLE` | No order/reservation/outbox |
| Active account; inactive/unsupported/non-tradable stock | `403 STOCK_NOT_TRADABLE` | No order/reservation |
| Active account; missing stock | `404 STOCK_NOT_FOUND` when required by contract | No order/reservation and no existence leakage |
| Identity timeout/unavailable/malformed/stale/contradictory | `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE` | No Market Data call after failed Identity; no mutation |
| Market Data timeout/unavailable/malformed/stale/contradictory | `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE` | No order/reservation |
| Missing/expired/forged user authentication | `401 UNAUTHORIZED` | No dependency business decision or mutation |
| Unknown request field or malformed `stockId` | `400 VALIDATION_ERROR` | No dependency call or mutation |
| Forged body owner/account/KYC/eligibility fields | Reject unknown fields or ignore as non-authoritative per contract | Verified subject remains authoritative |

## Direct-service boundary check

When deployed settings enable Gateway-only enforcement, call the Trading service public preview port without the approved Gateway proof. The request must be rejected safely. A browser must never call the Trading service directly or call `/internal/v1` routes.

## Contract and no-side-effect evidence

Record:

- Request/response JSON and status/code mapping for OR-001 and every failure category.
- Identity and Market Data mock request counts, paths, correlation IDs, and safe response fixtures.
- Proof that Identity is called before Market Data and that rejected Identity decisions short-circuit.
- Proof that no Trading persistence, Portfolio client, reservation, outbox, or durable cache path is invoked.
- Redacted logs showing decision category, dependency outcome, latency, and correlation only.
- Frontend screenshots or test output for loading, validation, denied, unavailable, failure, retry, and success states.
- Accessibility and responsive test output from the existing frontend suites.

## Verification record (2026-09-17)

- Backend TR-US-001 targeted unit, contract, integration, security/error, adapter,
  retry, and metrics tests passed with the bundled Maven runtime. The adapter
  contract tests use Spring's in-memory REST transport, so they do not require
  loopback socket binding.
- Frontend `npm run test` passed: 20 test files and 41 tests. `npm run lint` and
  `npm run build` passed. The preview API uses only the existing Gateway path;
  preview state is separate from submit mutation state.
- Gateway security contract tests passed, including unauthenticated
  `POST /api/v1/trading/orders/preview` rejection and correlation-ID echo. The
  existing generic `/api/v1/trading/**` route is sufficient; no second public
  route was added. Trading's direct-service Gateway-only rejection coverage also
  remains in the existing security integration tests.
- The complete Trading Maven suite ran 79 tests with one pre-existing local
  profile failure in `TradingSecurityIntegrationTest.investorCanReachCurrentOrderBoundary`:
  the legacy submit path attempts audit persistence without a database and
  returns `500` instead of its expected `201`. This TR-US-001 change does not
  alter that submit/audit path; the feature-targeted suite remains green.
- `git diff --check` passed. No migration, new table/index, production seed,
  order/reservation/outbox/cache write, Portfolio call, credential, KYC payload,
  or raw dependency payload was added by this feature. The sensitive-log scan
  found no raw secret/dependency logging in the feature implementation.

## Rollback

No migration rollback is required. If dependency integration is unavailable, disable the new adapter configuration or redeploy the previous compatible Trading artifact. Do not treat a preview failure as an order result and do not run destructive database commands.
