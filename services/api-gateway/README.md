# Stockastic API Gateway

The API Gateway is the only public HTTP and WebSocket entry point. It owns route
selection, CORS, correlation IDs, edge JWT validation, role gates, rate limiting,
and safe gateway/dependency errors. It owns no business records and exposes no
`/internal/v1` route.

## Routes

Public routes are explicitly mapped to Eureka service names:

| Public path | Owner |
| --- | --- |
| `/api/v1/identity/**` | `identity-service` |
| `/api/v1/admin/kyc/**` | `identity-service` |
| `/api/v1/market/**` | `market-data-service` |
| `/api/v1/market/stream` | `market-data-service` WebSocket |
| `/api/v1/trading/**` | `trading-service` |
| `/api/v1/portfolio/**` | `portfolio-service` |
| `/api/v1/notifications/**` | `notification-service` |
| `/api/v1/notifications/ws` | `notification-service` WebSocket |
| `/api/v1/ai/**` | `market-ai-service` |

Routes use `lb://` service identifiers and never embed service host addresses.
Internal service paths are rejected with a non-disclosing 404 response.

## Authentication boundary

The Gateway validates enabled JWTs using the configured issuer or JWK set, audience, signature,
and standard time claims. Public routes are explicitly allow-listed; protected routes require a
valid authenticated principal, and admin KYC routes require an admin or reviewer authority. The
Gateway returns the safe error envelope for authentication and authorization failures.

When downstream services enable Gateway-only access, set `GATEWAY_SERVICE_IDENTITY_ENABLED=true`
and provide `GATEWAY_REQUEST_TOKEN` through the deployment secret mechanism. The Gateway removes
client-supplied Gateway, internal-service, and authenticated-service headers, then adds the
configured `X-Gateway-Request` proof and `X-Authenticated-Service` marker as defense in depth.
For authenticated application requests it also obtains a short-lived signed service JWT from
Identity using `INTERNAL_CLIENT_ID`/`INTERNAL_CLIENT_SECRET` and forwards it as
`X-Internal-Service-Token`. Downstream services independently validate the signature, issuer,
audience, expiry, service type, and caller allowlist; Gateway routing alone is not authorization.

Refresh-session revocation remains owned by Identity. The Gateway rejects expired, malformed,
wrong-issuer, wrong-audience, and signature-invalid access tokens; it does not maintain a second
identity database or persist user/session data.

## Local run

Java 21 is required. The local profile starts without Eureka or JWT issuer
configuration, while protected routes still require authentication. To run with
discovery and JWT validation, configure `EUREKA_CLIENT_ENABLED=true` and either
`JWT_ISSUER_URI` or `JWT_JWK_SET_URI`, plus the approved `CORS_ALLOWED_ORIGINS`.

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
..\identity-service\mvnw.cmd -f pom.xml spring-boot:run
```

Health probes are available at `http://localhost:8080/actuator/health`,
`/actuator/health/liveness`, and `/actuator/health/readiness`.

## Verification

```powershell
..\identity-service\mvnw.cmd -f pom.xml test
..\identity-service\mvnw.cmd -f pom.xml verify
```

The gateway returns the common `{code,message,correlationId,fieldErrors,retryable}`
error envelope for gateway-generated failures and propagates a safe
`X-Correlation-Id` to every downstream request.
