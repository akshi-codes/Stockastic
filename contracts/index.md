# Stockastic Contracts Index

Status: Approved  
Generated: 2026-09-11

This index is the top-level contract registry. It points implementation teams to the owning contract for every project-wide rule, public API, internal API, WebSocket channel, and asynchronous event surface.

The active internal service authentication contract is [`platform/internal-service-auth-v1.md`](platform/internal-service-auth-v1.md).

## Shared Platform Contracts

| Contract | Version | File | Scope |
| --- | --- | --- | --- |
| Audit event envelope | v1 | `contracts/platform/audit-event-v1.md` | Uniform service-local append-only audit records, propagation, ownership, retention/export expectations, and safe payload rules |
| Audit redaction policy | v1 | `contracts/platform/audit-redaction-policy-v1.md` | Required omissions, allowlists, masking, and export/log safety |
| Audit event JSON Schema | v1 | `contracts/platform/audit-event-v1.schema.json` | Machine-readable validation for the shared envelope |

Fixtures: `contracts/platform/fixtures/`.


## Deployable-Level Contracts

| Owner | Version | Contract File | Public REST | Internal REST | WebSocket | Events |
| --- | --- | --- | --- | --- | --- | --- |
| Frontend | v1 | `contracts/services/frontend.md` | Consumes Gateway `/api/v1` only | None | Consumes approved display-only sockets | None |
| API Gateway | v1 | `contracts/services/api-gateway.md` | Route, auth, CORS, error, correlation boundary | None | Proxies approved sockets only | None |
| Service Registry | v1 | `contracts/services/service-registry.md` | Actuator health/info only | Eureka registration/discovery | None | None |
| Identity Service | v1 | `contracts/services/identity-service.md` | Auth, profile, KYC, admin KYC | Auth/eligibility reads for trusted services | None | Identity notification and audit events |
| Market Data Service | v1 | `contracts/services/market-data-service.md` | Public stocks, quotes, history, indicators, rankings; future admin route reserved under `/api/v1/admin/market/stocks/**` | Market context reads plus authenticated execution-subscription coordination for Trading | Browser display stream; authenticated Trading execution stream | `MARKET_5M_CANDLE_CLOSED` and other approved market events |
| Portfolio Service | v1 | `contracts/services/portfolio-service.md` | Portfolio, wallet, banks, OTP, holdings, reports, settlement reads | Reservation, commit, release, reconcile, settlement, funding/withdrawal outcomes | None | Wallet, ledger, holding, settlement notification events |
| Trading Service | v1 | `contracts/services/trading-service.md` | Watchlists, orders, SIPs, alerts, automation | Execution workers plus Market Data execution-subscription registration/removal | None | Order, SIP, alert, automation notification events |

TR-US-001's approved feature-local eligibility boundary and preview integration
contract are recorded in `specs/003-tr-us-001-order-entry-eligibility/contracts/tr-001-eligibility-boundaries.md`.
It adds no public route beyond the existing Gateway-routed Trading namespace and
adds no event, persistence model, migration, or seed data.
| Notification Service | v1 | `contracts/services/notification-service.md` | Notification list/read/delete and WebSocket ticket | Event ingestion from producers | User notification stream | Consumes service-owned notification events |
| Market AI Service | v1 | `contracts/services/market-ai-service.md` | Read-only assistant query | Approved read contracts to Market Data and authorized Portfolio/Trading context | None | None |

## Contract Approval Rules

1. Approved service-owned contracts are the implementation authority for that service.
2. The consolidated API baseline remains the historical baseline and is superseded where an approved split contract differs.
3. Breaking changes require a version bump, migration notes, compatibility tests, and dependent-owner approval.
4. Controllers must expose DTOs or approved response wrappers only; JPA entities are never contract payloads.
5. Internal routes use `/internal/v1`, authenticate service identity, and are never called directly by browsers.
6. All money-, order-, reservation-, settlement-, automation-, and notification-affecting commands must define idempotency semantics before implementation.
7. Every contract change must update this index.

The Identity registration contract (`ID-AUTH-001`) returns a safe `201 Created` receipt containing
only `userId`, `role`, `accountStatus`, and `kycStatus`; normalized identity conflicts use
`409 DUPLICATE_REGISTRATION`.

## Resolved Decisions

| ID | Decision | Approved Resolution |
| --- | --- | --- |
| D-01 | Market stock search route conflict | Use `/api/v1/market/stocks` with the documented `q` query parameter. |
| D-07 | Notification service-owned contract approval | Notification v1 contract is approved; clients use the ticket-authenticated WebSocket with bounded polling fallback. |
| D-08 | Minimal current-user profile/eligibility endpoint | Use `/api/v1/identity/me`. |

## Remaining Open Decision Register

| ID | Decision Needed | Owning Area | Current Default |
| --- | --- | --- | --- |
| D-03 | Portfolio currency model | Portfolio | INR-only v1 unless FX snapshot model is approved |
| D-04 | Generic idempotency persistence | Trading / Portfolio | Required before order cancel, SIP status, and money mutations |
| D-05 | SIP version/update history | Trading | Required before SIP update/status implementation |
| D-06 | Market cap, indices, derived fundamentals | Market Data | Nullable or unavailable until provider/read model approval |
| D-09 | KYC bank command overlap | Identity / Portfolio | Onboarding commands operate over canonical Portfolio bank resources |
| D-10 | Face/e-sign admin statuses | Identity | Hide or return nullable until auditable workflow exists |
| D-12 | Market Data stock-master administration | Market Data / Identity | Reserve `/api/v1/admin/market/stocks/**`; defer endpoint implementation; require administrator authorization and Market Data audit events |
