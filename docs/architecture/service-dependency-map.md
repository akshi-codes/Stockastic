# Active service dependency map

This map records the repository state for the internal-service-authentication
implementation on `feature/PLAT-11-internal-service-auth`. The scope is the six
active application services plus the service registry. `notification-service` and
`market-ai-service` are intentionally excluded from this work and were not
modified.

## Runtime flow

```text
React client
    |
    | end-user Bearer JWT, X-Correlation-Id
    v
API Gateway :8080
    |-- validates end-user JWT and edge authorization
    |-- strips client-supplied identity/proof headers
    |-- obtains a short-lived signed service JWT from Identity via Eureka
    |-- forwards X-Internal-Service-Token to active downstream routes
    v
Eureka :8761  <---------------- active services register/discover here

Identity :8081       Market Data :8082       Trading :8083       Portfolio :8084
    |                     |                       |                  |
    | JWK set             | validates signed      | validates signed  | validates signed
    | token issuer        | service JWTs          | service JWTs      | service JWTs
    v                     v                       v                  v
identity schema     market_data schema      trading schema     portfolio schema

No active Sprint 1 business service-to-service REST client, event producer,
consumer, broker, or cross-service database write exists in the scaffold.
Those business calls are governed by the later PLAT-009 scope and were not
invented by this change.
```

## Service inventory

| Service | Responsibility / entry point | Technology | Public/internal APIs | Data ownership | Dependencies / messaging | Auth and configuration | Tests / health |
|---|---|---|---|---|---|---|---|
| `service-registry` | Eureka control plane; `com.stockastic.registry.ServiceRegistryApplication` | Spring Boot + Eureka Server | Eureka registration/discovery; Actuator | None | No business dependency; no broker/events | Intentionally control-plane scoped; environment-configured port/URL | `src/main/resources/application.yml`; Actuator health/readiness |
| `api-gateway` | External API and WebSocket entry point; Gateway application | Spring Cloud Gateway WebFlux | `/api/v1/identity/**`, `/api/v1/admin/kyc/**`, `/api/v1/market/**`, `/api/v1/trading/**`, `/api/v1/portfolio/**`; excluded notification/AI routes remain untouched | None | Eureka/load-balanced routes to Identity, Market Data, Trading, Portfolio; no broker/events | Validates user JWT; strips spoofed identity headers; `InternalServiceTokenProvider` obtains Identity token and `InternalServiceTokenWebFilter` forwards it | Gateway security/configuration/filter tests; `/actuator/health/**` |
| `identity-service` | User identity and JWT/JWK issuer; `com.stockastic.identity.IdentityServiceApplication` | Spring Boot MVC + Spring Security OAuth2 Resource Server | Login/authentication APIs, JWK `GET /.well-known/jwks.json`, `POST /internal/v1/identity/token`, identity scaffold routes | `identity` | Eureka; no active business client; no broker/events | Separate end-user JWT and service JWT validation; Basic-authenticated service-token issuance; env-backed client secrets | Identity security/configuration/controller tests; Actuator health/readiness |
| `market-data-service` | Market stock/price scaffold and market stream boundary | Spring Boot MVC + Spring Security; provider integration is optional | `POST/GET /api/v1/market/stocks`, readiness route, market WebSocket boundary | `market_data` | Eureka; optional external provider/file/cache/schedule; no broker/events | End-user JWT for public API policy plus signed internal JWT on `/internal/v1/**`; env-backed provider/discovery/security settings | Unit/config/security/local profile tests; Actuator health/readiness |
| `trading-service` | Trading order scaffold and order boundary | Spring Boot MVC + Spring Security | `POST /api/v1/trading/orders`, `GET /internal/v1/trading/health` | `trading` | Eureka; no active business client; no broker/events | End-user JWT and method authorization; signed internal JWT on `/internal/v1/**`; Gateway-only proof for public boundary | Unit/security/configuration tests; existing audit-persistence integration gap; Actuator health/readiness |
| `portfolio-service` | Portfolio scaffold and future reservation/holdings boundary | Spring Boot MVC + Spring Security + JPA/Flyway | `POST/GET /api/v1/portfolio/scaffold`, `/health/readiness`, protected `/internal/v1/**` boundary | `portfolio` | Eureka; PostgreSQL only in database profile; no broker/events | End-user JWT and signed internal JWT; canonical `stockastic.security.internal` configuration; Gateway-only proof for public boundary | Unit/config/security/local smoke tests; local smoke profile still needs environment/profile cleanup |

## Internal-authentication contract

The full versioned contract is in
[`contracts/platform/internal-service-auth-v1.md`](../../contracts/platform/internal-service-auth-v1.md).
The important dependency edges are:

1. Gateway authenticates the external user with the user JWT configuration.
2. Gateway calls `POST /internal/v1/identity/token` over `lb://identity-service` with Basic credentials from runtime configuration.
3. Identity signs a short-lived JWT with its configured RSA key and returns `access_token`, `token_type`, and `expires_in`.
4. Gateway forwards that token only as `X-Internal-Service-Token`.
5. Identity, Market Data, Trading, and Portfolio validate signature, issuer, audience, time claims, `token_type=service`, `scope=internal`, and an explicit caller allowlist before creating `SERVICE_IDENTITY`.

## Configuration consistency

Active receivers use the same property namespace and environment names:
`stockastic.security.internal`, `INTERNAL_AUTH_ENABLED`,
`INTERNAL_AUTH_HEADER`, `INTERNAL_AUTH_ISSUER_URI`,
`INTERNAL_AUTH_JWK_SET_URI`, `INTERNAL_AUTH_AUDIENCE`,
`INTERNAL_AUTH_TOKEN_TTL`, and `INTERNAL_AUTH_ALLOWED_CALLERS`.

Identity additionally owns `INTERNAL_CLIENT_SECRET_*`; the Gateway owns
`INTERNAL_CLIENT_ID`, `INTERNAL_CLIENT_SECRET`, token endpoint, timeout, and
refresh-skew settings. Local profiles disable external discovery/database/JWT or
internal auth as appropriate; base/database profiles require the corresponding
production values. No real secret or private key is committed.

## Runtime boundary and remaining wiring

The root [`compose.yaml`](../../compose.yaml) starts PostgreSQL only. The
repository currently has no service Dockerfiles or full multi-service Compose
startup definition. Therefore this map proves the code/config dependency wiring,
but not a clean containerized end-to-end boot of every service. Likewise, no
approved Sprint 1 business endpoint exists for Trading-to-Portfolio or
Portfolio-to-Market-Data calls; implementing those calls belongs to PLAT-009
(Sprint 2) and must consume this authentication contract when approved.
