# Gateway Capability Mapping Contract

## Boundary

The frontend accesses public HTTP and display WebSocket capabilities only through the
API Gateway. Direct domain-service URLs, database access, and monolith fallbacks are
not valid frontend integration paths.

## Version and ownership rules

- Initial namespace: `/api/v1`.
- Canonical shape: `/api/v1/{domain}/{resource}`.
- Domain groups: `identity`, `market`, `trading`, and `portfolio`.
- Every entry has exactly one owning service, one canonical frontend route, an auth
  gate, a contract version, a compatibility window, and a deprecation/replacement path
  when applicable.
- Service-owned contract artifacts are authoritative for final resource names and
  response schemas. The mapping below is the frontend consolidation baseline.

| Domain | Initial Gateway group | Baseline capabilities | Frontend ownership |
|---|---|---|---|
| Identity | `/api/v1/identity` | auth, current user, profile, KYC, admin users | Identity routes and session shell |
| Market Data | `/api/v1/market` | stocks, quotes, history, indicators, display streams | Market discovery and stock detail |
| Trading | `/api/v1/trading` | orders, watchlists, alerts, automations | Order activity and automation views |
| Portfolio | `/api/v1/portfolio` | summary, holdings, wallet, bank accounts, ledger | Portfolio, holdings, and wallet views |

## Request behavior

Requests use the approved cookie session boundary, include correlation information as
defined by the Gateway contract, normalize safe error categories, and never expose
credentials, internal URLs, stack traces, or sensitive payloads in UI or diagnostics.
An expiry response may establish a recovery state, but must not automatically replay a
non-idempotent financial or identity mutation.

## Compatibility behavior

Compatible contract versions may be consumed within their declared window. A breaking
change requires a replacement mapping or documented migration before the old mapping is
removed. Temporary service-demo aliases must have an owner, redirect behavior, migration
window, and removal criteria in the route registry.

## Phase 7 reconciliation record

The Phase 7 frontend reconciliation follows the approved v1 service-owned resource
names below. No frontend-owned resource or direct-service fallback was introduced.

| Owner | Reconciled v1 resources | Frontend adapter interpretation |
|---|---|---|
| Identity | `auth`, `me`, `profile`, `kyc`, `admin/kyc` | Session, profile, KYC, and reviewer flows use the approved Identity resources |
| Market Data | `indices`, `overview`, `stocks`, `quotes`, `history`, `indicators`, `stream` | Symbol-specific quote/history/indicator requests are parameterized views under the approved resource paths; display stream remains Gateway-only |
| Trading | `orders`, `watchlists`, `alerts`, `automations` | Order activity reads the service-owned `orders` resource; review/submit uses `orders` and does not invent an activity endpoint |
| Portfolio | `portfolio`, `allocation`, `performance`, `holdings`, `wallet`, `bank-accounts`, `wallet/ledger` | Overview, holdings, wallet, bank, and ledger adapters use the approved resource names |

All reconciled mappings consume contract version `v1` with compatibility window `v1`.
Service owners remain the authority for final schemas, response fields, and any future
resource rename; Frontend/Platform Architecture Review must approve a replacement path
before a breaking mapping is adopted.
