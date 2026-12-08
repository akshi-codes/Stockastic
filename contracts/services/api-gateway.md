# API Gateway Service Contract

Status: Approved  
Version: v1  
Owner: Platform / API Gateway

## Ownership

The API Gateway is the only public HTTP and WebSocket entry point. It owns routing, CORS policy, correlation ID creation/forwarding, public/protected route classification, and gateway-level unavailable/error behavior. It owns no business records and must not implement domain rules.

## Public Boundary

| Route Family | Upstream Owner | Gateway Rule |
| --- | --- | --- |
| `/api/v1/identity/**` | Identity Service | Forward public auth routes and protected identity routes according to Identity contract |
| `/api/v1/admin/kyc/**` | Identity Service | Require admin/reviewer authentication before forwarding |
| `/api/v1/market/**` | Market Data Service | Allow explicitly public market reads; forward authenticated market features when required |
| `/api/v1/admin/market/stocks/**` | Market Data Service | Reserved future route; require administrator authentication when implemented; no endpoint is active in the current scope |
| `/api/v1/trading/**` | Trading Service | Require authenticated investor/admin role as owning endpoint defines |
| `/api/v1/portfolio/**` | Portfolio Service | Require authenticated user and forward subject context only through trusted auth headers/token validation |
| `/api/v1/notifications/**` | Notification Service | Require authenticated user for inbox and ticket issue endpoints |
| `/api/v1/ai/**` | Market AI Service | Require authenticated user where portfolio context may be used; public mode is not assumed |

## WebSocket Proxy Contract

| Public Path | Owner | Gateway Responsibility |
| --- | --- | --- |
| `/api/v1/market/stream` | Market Data | Route upgrade, preserve correlation where available, enforce configured origin policy |
| `/api/v1/notifications/ws` | Notification | Route upgrade only after Notification validates the single-use ticket |

## Required Behavior

1. Create `X-Correlation-Id` when absent and forward it to downstream services.
2. Preserve `Authorization` and approved security context headers without exposing secrets to logs.
3. Apply CORS only for approved frontend origins per environment.
4. Return the common error envelope for Gateway-generated failures where practical.
5. Return `503` for unavailable downstream services without leaking registry or network internals.
6. Expose health/readiness endpoints for local and deployment checks.

## Forbidden Behavior

1. No repository, JPA entity, or domain schema in Gateway.
2. No direct business validation beyond route/security preconditions.
3. No mutation logic for orders, wallet, KYC, notifications, market data, or AI actions.

## Verification

- Route table contract tests for each service route family.
- CORS tests for allowed and rejected origins.
- Correlation propagation tests.
- Protected route tests for missing/invalid credentials.
- Downstream unavailable tests returning safe `503` errors.
