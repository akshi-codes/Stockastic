# Portfolio Service Scaffold

This is a persistence-ready scaffold, not production Portfolio behavior. It owns only the
`portfolio` PostgreSQL schema. Domain tables and business rules require an approved Portfolio
specification.

## Local startup

Java 21 and Maven are required. This service does not currently include its own Maven wrapper;
from the repository root, use an installed Maven executable:

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
mvn -f services/portfolio-service/pom.xml spring-boot:run
```

The local profile disables PostgreSQL, Hibernate JPA, and Flyway. Eureka/service discovery, JWT
validation, and gateway-only enforcement follow their environment settings, while the local
scaffold repository remains available without PostgreSQL.
When enabled, the service validates bearer tokens independently for signature, issuer (when
configured), audience, expiration, and not-before claims. Signed internal service-token
validation is separate from end-user authentication and establishes only service authorities.
Gateway proof validation is separate
from end-user authentication; a Gateway marker or admin role is never treated as a user JWT.
Readiness is available at `/health/readiness` and `/actuator/health/readiness`.

The temporary example API is under `/api/v1/portfolio/scaffold`. It is a scaffold endpoint, not
an approved Portfolio contract. Frontends must call it through the API Gateway only.

## Configuration

All runtime configuration is supplied through environment variables and bound to validated
`@ConfigurationProperties` records. A configuration validation failure stops startup before the
service can accept traffic. `.env.example` contains safe local placeholders only; it is not
loaded automatically and must never be replaced with production credentials.

| Group | Variable | Default | Required when | Purpose |
| --- | --- | --- | --- | --- |
| Profile | `SPRING_PROFILES_ACTIVE` | `local` | Always | Selects `local` or `database`. |
| Service | `SERVICE_NAME` | `portfolio-service` | Always | Application and discovery identity. |
| Service | `SERVICE_DISPLAY_NAME` | `Portfolio Service` | Always | OpenAPI/display name. |
| Service | `SERVICE_PORT` | `8084` | Always | HTTP port, 1-65535. |
| Service | `OWNED_SCHEMA` | `portfolio` | Always | PostgreSQL schema owned by this service. |
| Service | `SERVICE_RESPONSIBILITIES` | Scaffold text | Always | Service metadata. |
| Database | `DB_URL` | empty | `database` profile | PostgreSQL JDBC URL. |
| Database | `DB_USERNAME` | empty | `database` profile | PostgreSQL username. |
| Database | `DB_PASSWORD` | empty | `database` profile | PostgreSQL password; inject from a secret store. |
| Database | `FLYWAY_ENABLED` | `false` base / `true` database | `database` profile | Enables owned-schema migrations. |
| Discovery | `DISCOVERY_ENABLED` | `true` base / `false` local | When discovery is used | Enables Spring Cloud discovery. |
| Discovery | `EUREKA_ENABLED` | `true` base / `false` local | When Eureka is used | Enables Eureka registration/client behavior. |
| Discovery | `EUREKA_SERVER_URL` | `http://localhost:8761/eureka/` | When Eureka is enabled | Eureka registry URL. |
| Discovery | `EUREKA_INSTANCE_ID` | service name and port | When Eureka is used | Registered instance identity. |
| Discovery | `EUREKA_PREFER_IP_ADDRESS` | `true` | When Eureka is used | Eureka instance address preference. |
| Discovery | `EUREKA_REGISTRY_FETCH_INTERVAL_SECONDS` | `30` | When Eureka is used | Registry refresh interval. |
| Discovery | `EUREKA_INITIAL_REPLICATION_INTERVAL_SECONDS` | `10` | When Eureka is used | Initial registration replication interval. |
| Gateway | `GATEWAY_ONLY_ENFORCED` | `true` base / `false` local | When gateway boundary is required | Requires the configured Gateway proof and service marker on `/api/` requests. |
| Gateway | `GATEWAY_REQUEST_HEADER` | `X-Gateway-Request` | Always | Gateway marker header name. |
| Gateway | `GATEWAY_REQUEST_TOKEN` | empty | When Gateway-only enforcement is enabled | Shared proof injected by the Gateway; inject from a secret store. |
| Gateway | `GATEWAY_SERVICE_NAME` | `api-gateway` | When Gateway-only enforcement is enabled | Expected `X-Authenticated-Service` marker. |
| JWT | `JWT_ENABLED` | `false` | When JWT is enabled | Enables resource-server JWT authentication. |
| JWT | `JWT_ISSUER_URI` | empty | `JWT_ENABLED=true` when no JWK URI is supplied | JWT issuer used for issuer and time-claim validation. |
| JWT | `JWT_JWK_SET_URI` | empty | `JWT_ENABLED=true` when no issuer URI is supplied | JWK source used for signature validation. |
| JWT | `JWT_AUDIENCE` | empty | `JWT_ENABLED=true` | Expected token audience for the service contract. |
| Internal auth | `INTERNAL_AUTH_ENABLED` | `true` base / `false` local | When internal auth is enabled | Enables signed service JWT authentication on `/internal/v1/**`. |
| Internal auth | `INTERNAL_AUTH_HEADER` | `X-Internal-Service-Token` | When internal auth is enabled | Canonical signed-token header. |
| Internal auth | `INTERNAL_AUTH_ISSUER_URI`, `INTERNAL_AUTH_JWK_SET_URI`, `INTERNAL_AUTH_AUDIENCE` | Identity issuer/JWK, `stockastic` | When internal auth is enabled | Receiver validation configuration. |
| Internal auth | `INTERNAL_AUTH_ALLOWED_CALLERS` | `api-gateway,trading-service,identity-service` | When internal auth is enabled | Allowed caller service names. |
| CORS | `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Always | Explicit comma-separated browser origins; `*` is rejected. |
| CORS | `CORS_ALLOWED_METHODS` | `GET,POST,PUT,PATCH,DELETE,OPTIONS` | Always | Allowed HTTP methods. |
| CORS | `CORS_ALLOWED_HEADERS` | Authorization,Content-Type,X-Correlation-Id,X-Trace-Id,X-Request-Id,X-Idempotency-Key,X-Gateway-Request | Always | Allowed request headers. |
| PF-US-001 | `PF_US_001_CURRENCY` | `INR` | `database` profile | Server-owned wallet currency; only `INR` is accepted. |
| PF-US-001 | `PF_US_001_ACCOUNT_STATUS` | `ACTIVE` | `database` profile | Server-owned account status. |
| PF-US-001 | `PF_US_001_WALLET_STATUS` | `HEALTHY` | `database` profile | Server-owned wallet status. |
| PF-US-001 | `PF_US_001_ALLOWED_ROLE` | `INVESTOR` | `database` profile | Eligibility required by the Identity-triggered operation. |

Provider integrations, file storage, rate limiting, and scheduled jobs are **N/A** for this
scaffold: it has no approved provider client, file upload/storage behavior, service-owned rate
limiter, or scheduled business process. No configuration or secret is created for those areas.
Rate limiting remains an API Gateway concern; provider and file settings belong to the owning
future service contract; schedules will be added only with an approved Portfolio story.

### PF-US-001 account-wallet boundary

The approved operation is `POST /internal/v1/portfolio/account-wallet`. It is callable only by
the authenticated `identity-service` principal and requires `X-Internal-Service-Token`,
`X-Correlation-Id`, and a UUID `X-Idempotency-Key`. The request accepts only the authoritative
Identity `userId`, `role=INVESTOR`, and `accountStatus=ACTIVE`; Portfolio creates or retrieves one
Portfolio account and one `INR` wallet with zero balances. The operation is internal-only and is
not a browser or scaffold route. The exact request, response, replay, error, audit, and
reconciliation behavior is recorded in the [PF-US-001 contract profile](../../specs/002-pf-us-001-create-portfolio-account-wallet/contracts/pf-us-001-internal-boundary.md).

### Portfolio ownership scope

The checked-in Portfolio implementation is still a persistence-ready scaffold and has no wallet,
holding, ledger, reservation, or user ownership resources. PLAT-007 therefore protects the
scaffold boundary and reserves the ownership rule for the approved domain implementation: every
future resource lookup must constrain by the authenticated subject, with admin authority not
granting investor ownership. No cross-user behavior is invented in this change.

### Database profile

The shared local PostgreSQL instance is defined by the repository's `compose.yaml`. From the
repository root, copy the root `.env.example` to `.env`, set a local-only `POSTGRES_PASSWORD`, and
start PostgreSQL:

```powershell
Copy-Item .env.example .env
# Edit .env and set POSTGRES_PASSWORD to a local-only value.
docker compose up -d --wait postgres
docker compose ps postgres
$env:SPRING_PROFILES_ACTIVE = "database"
$env:DB_URL = "jdbc:postgresql://localhost:5432/stockastic"
$env:DB_USERNAME = "admin"
$env:DB_PASSWORD = "<local-only-password>"
$env:OWNED_SCHEMA = "portfolio"
$env:FLYWAY_ENABLED = "true"
mvn -f services/portfolio-service/pom.xml spring-boot:run
```

The host-launched URL above becomes `jdbc:postgresql://postgres:5432/stockastic` on the shared
Compose network. Database credentials are required and validated only for the `database` profile.
`OWNED_SCHEMA` must remain exactly `portfolio`; this service owns no other schema and must not read
from, write to, or create objects in another service's schema. Hibernate schema generation is
disabled with `ddl-auto: none`. Flyway is the only schema-evolution mechanism, reads migrations
from `src/main/resources/db/migration/` (classpath location `classpath:db/migration`), and stores
its history in `portfolio.flyway_schema_history`.

To run Flyway through the database profile, export the variables above and start the service with
`FLYWAY_ENABLED=true`. Flyway creates the `portfolio` schema when needed and applies only this
service's versioned migrations. It must be enabled only against the intended Portfolio database
connection.

## Eureka dependency

Eureka is an optional runtime dependency for service registration and discovery. The service does
not require a running registry when `DISCOVERY_ENABLED=false` and `EUREKA_ENABLED=false`.
Deployments that enable `EUREKA_ENABLED` must provide a reachable
`EUREKA_SERVER_URL`; no Portfolio business behavior depends on Eureka directly.

## Security and secret handling

Database passwords and any future internal authentication material must be injected through the
runtime environment or an approved secret manager. JWT issuer and audience values are external
configuration, and enabled JWT authentication requires both values at startup. Secrets are not
written to source, logs, build artifacts, images, client bundles, or `.env.example`.

## Tests

From the repository root, with Maven installed:

```powershell
Push-Location services/identity-service
.\mvnw.cmd -f ..\portfolio-service\pom.xml -B test
Pop-Location
```

The test suite covers valid and invalid property values, missing required database/JWT/internal
authentication values, and local-profile startup without PostgreSQL or Eureka. The optional
PostgreSQL integration test is run only when `-Dpostgres.integration-tests=true` is supplied and
the database-profile environment variables point to a running local database. Run the database
verification after starting the shared PostgreSQL container and exporting the database variables:

```powershell
$env:SPRING_PROFILES_ACTIVE = "database"
$env:DB_URL = "jdbc:postgresql://localhost:5432/stockastic"
$env:DB_USERNAME = "admin"
$env:DB_PASSWORD = "<local-only-password>"
$env:OWNED_SCHEMA = "portfolio"
$env:FLYWAY_ENABLED = "true"
Push-Location services/identity-service
.\mvnw.cmd -f ..\portfolio-service\pom.xml -Dpostgres.integration-tests=true -B test
Pop-Location
```

The integration verification checks that Flyway runs, creates the owned `portfolio.audit_log`,
`portfolio.portfolio_account`, and `portfolio.wallet` tables plus its history table, leaves
Hibernate schema generation disabled, verifies the audit envelope and account-wallet constraints,
rejects audit updates/deletes, and introduces no cross-schema foreign keys. A clean install applies
V1, V2, and V3; an upgrade applies V3 after the existing V1/V2 history.

## PLAT-011 audit boundary

Portfolio owns `portfolio.audit_log` and the `com.stockastic.portfolio.audit` package. The
`AuditEventService` is the service write boundary and is `REQUIRED`-transactional so a future
Portfolio mutation can call it in the same transaction. Audit-write exceptions propagate; a
financial mutation must not be reported successful when its audit write is not durable. The
repository intentionally exposes no update or delete operation, the entity rejects JPA mutation
callbacks, and V2 adds a PostgreSQL append-only trigger.

The shared `audit-event-v1` envelope is used without service-specific common fields. Portfolio
actions cover wallet funding/failure, withdrawal request/cancellation/success/failure, cash and
share reservation, reservation commit/release/reconciliation, ledger and holding mutation,
settlement success/failure/reconciliation, plus local export/retention operation classifications.
Existing Portfolio code is still a scaffold, so these actions are integration points for the
approved funding, withdrawal, reservation, ledger, holding, and settlement workflows; no missing
business workflow is invented here.

`AuditRedactor` applies the shared safe-state and metadata allowlists before serialization and
omits prohibited values. `AuditCorrelationContextResolver` preserves valid correlation, trace,
and request identifiers from Gateway/internal requests and safely generates missing/invalid
values. Authorized local reads require an ADMIN or SERVICE principal, are bounded and ordered for
time/entity/correlation/actor queries, and export planning is an access-checked asynchronous hook.
Retention duration, archive medium, export format/API exposure, and legal-hold/purge policy remain
unresolved decisions; the service returns an explicit unresolved retention policy rather than
inventing one. Large export retrieval, archive/purge workers, and their retry persistence must be
implemented once those decisions and the owning business workflows are approved.

## Rollback

To roll back configuration behavior, deploy the previous service artifact and restore the prior
environment values. For an immediate local fallback, use `SPRING_PROFILES_ACTIVE=local` with
`EUREKA_ENABLED=false`, `DISCOVERY_ENABLED=false`, `JWT_ENABLED=false`, and
`GATEWAY_ONLY_ENFORCED=false`.

Database rollback follows the repository migration convention: there are no rollback scripts.
Do not manually drop `portfolio`, remove `portfolio.audit_log`, or edit
`portfolio.flyway_schema_history` in a shared database. For a migration that must be reversed,
restore an approved database backup or snapshot from before V3, or apply an owner-approved forward
corrective migration. Audit history must not be deleted to hide events.

## Package structure

```text
com.stockastic.portfolio/
├── controller/
├── dto/
│   ├── request/
│   └── response/
├── entity/
├── exception/
├── mapper/
├── repository/
├── service/
│   └── impl/
└── config/
```

The example follows `Controller -> Service -> Repository`; controllers return DTOs, not entities,
and transactions are declared only on the service implementation.
