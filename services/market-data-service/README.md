# Market Data Service

This is a scaffold only. It is not production market-data functionality.

## Placeholders

- Service name: `market-data-service`
- Display name: `Market Data Service`
- Responsibilities: Stock master, prices, price history, technical indicators, rankings, external market-data provider integration, stock-image metadata, native price WebSocket support, and market-price outbox processing
- Assigned port: `8082`
- Owned schema: `market_data`
- Eureka service ID: `market-data-service`; registry URL defaults to `http://localhost:8761/eureka/`
- Frontend boundary: the frontend communicates only with the API Gateway on `http://localhost:8080`; it must not call this service directly. In shared-Wi-Fi mode, replace `localhost` with the control-plane machine's LAN IP.

## Approved Market Data flow

PostgreSQL owns the durable `market_data` source of truth: the canonical stock master,
finalized five-minute candles, indicator state, market outbox records, and audit history.
The scheduled provider REST flow processes every active stock and persists finalized
five-minute candles. The provider WebSocket is a shared connection with separate
browser display and Trading execution subscriber counts. Browser subscriptions are
created only for visible stocks and supply `market-data.price.updated` UI updates;
Trading independently registers execution subscriptions for active stop-loss or
auto-sell rules and receives authenticated normalized
`market-data.realtime-price.updated` updates even when no browser is viewing the stock.
Neither live path writes every tick to PostgreSQL.

The five-minute flow is independent of the live streams: Provider REST fetches a
completed candle, Market Data persists the finalized candle in PostgreSQL, and only
then writes `MARKET_5M_CANDLE_CLOSED` to `MARKET_PRICE_OUTBOX`. This outbox is not a
tick-level stop-loss or auto-sell delivery mechanism.

Redis is rebuildable cache/coordination storage for:

- latest quotes;
- active selected-stock display candles;
- normalized history responses;
- top-gainer and top-loser rankings;
- scheduler-produced market overview results; and
- bounded request deduplication/rate-limit/provider-recovery coordination where appropriate.

Redis entries require TTL/freshness semantics. Cache loss must recover from PostgreSQL,
the provider, or scheduled processing and must not cause an unbounded provider burst.
These are approved architecture responsibilities, not implemented scaffold behavior;
the current local Caffeine configuration remains unchanged.

Redis also provides the latest normalized quote snapshot used for Trading initial
synchronization and recovery. It is rebuildable cache/coordination storage, not the
sole live-delivery channel and not durable event delivery. History entries use the
logical key `history:{stock_id}:{range}:{interval}`; other approved responsibilities
include active display candles, rankings, market overview, and bounded coordination.

The public read boundary remains under `/api/v1/market/**`. The future stock-master
command boundary is reserved as `/api/v1/admin/market/stocks/**`, owned by Market Data,
authorized through the Identity administrator role, and audited in the Market Data
schema. Stock-master admin endpoints are deferred and are not implemented by this
scaffold or this documentation update.

## Chart range contract

The frontend-facing range values and provider mappings are fixed:

| UI range | Provider range / interval |
| --- | --- |
| `1D` | `1d / 5m` |
| `5D` | `5d / 5m` |
| `1M` | `1mo / 1d` |
| `1Y` | `1y / 1d` |
| `5Y` | `5y / 1wk` |

Line and candlestick views use the same normalized OHLC response; chart type is
presentation-only.

## WebSocket implementation decision

The Market Data Service will use Spring MVC with native WebSocket support. This is the
approved choice for the current scaffold and keeps the existing blocking JPA/persistence
model consistent. The public contract remains a Gateway-only browser display stream,
while the authenticated Trading execution stream is separate. The internal
service-to-service transport technology remains open, but it must be authenticated and
must not be exposed as a browser endpoint.

Because MVC uses bounded servlet/executor resources for connection and message handling,
the implementation must define connection limits, bounded executors, shared provider
subscriptions, stale-feed detection, reconnect/backoff behavior, and safe handling of
blocking provider/database work.

## Run without PostgreSQL

Java 21 and the included Maven Wrapper are required. From this directory:

```powershell
$env:SPRING_PROFILES_ACTIVE="local"
.\mvnw.cmd spring-boot:run
```

Readiness is available at `http://localhost:8082/internal/health/readiness` and Actuator health at `http://localhost:8082/actuator/health/readiness`.

The `local` profile excludes DataSource, Hibernate JPA, and Flyway auto-configuration. No database, schema, or table is created.

## Shared-Wi-Fi setup

This service can run on a service-owner laptop while Eureka and the API Gateway run on the
control-plane laptop. Replace the placeholders below with the current Wi-Fi addresses;
do not use the Ethernet, WSL, VPN, or loopback address.

Assumptions:

```text
CONTROL_PLANE_IP=<laptop-running-eureka-and-gateway>
MARKET_DATA_HOST_IP=<service-owner-laptop-ip>
```

Keep `services/market-data-service/.env.example` unchanged. Create the ignored
`services/market-data-service/.env` locally and set the following shared-runtime values:

```text
SERVICE_NAME=market-data-service
SERVICE_PORT=8082
SPRING_PROFILES_ACTIVE=local
DISCOVERY_ENABLED=true
EUREKA_ENABLED=true
EUREKA_REGISTER_WITH_EUREKA=true
EUREKA_FETCH_REGISTRY=true
EUREKA_SERVER_URL=http://<CONTROL_PLANE_IP>:8761/eureka/
EUREKA_INSTANCE_ID=market-data-service:8082
EUREKA_INSTANCE_HOSTNAME=<MARKET_DATA_HOST_IP>
EUREKA_PREFER_IP_ADDRESS=false
JWT_ENABLED=true
JWT_ISSUER_URI=http://<CONTROL_PLANE_IP>:8080
JWT_JWK_SET_URI=http://<CONTROL_PLANE_IP>:8080/.well-known/jwks.json
JWT_AUDIENCE=stockastic
GATEWAY_BASE_URL=http://<CONTROL_PLANE_IP>:8080
CORS_ALLOWED_ORIGINS=http://<CONTROL_PLANE_IP>:8080
```

The `local` profile is sufficient for the Wi-Fi, Eureka, JWT, and Gateway-routing
test. A business request may return a persistence-not-configured response because no
database is enabled. For a database-backed Market Data test, keep PostgreSQL on
the service-owner laptop and additionally use:

```text
SPRING_PROFILES_ACTIVE=database
DB_URL=jdbc:postgresql://127.0.0.1:55432/stockastic
DB_USERNAME=admin
DB_PASSWORD=<local-only-password>
OWNED_SCHEMA=market_data
FLYWAY_ENABLED=true
```

Do not point Market Data at the control-plane laptop's PostgreSQL port. PostgreSQL
remains local to the service owner; only Eureka and Gateway are shared over Wi-Fi.

### Manual verification from the service-owner laptop

Run these commands in PowerShell; they do not change execution policy or bypass
security controls:

```powershell
Test-NetConnection <CONTROL_PLANE_IP> -Port 8761
Test-NetConnection <CONTROL_PLANE_IP> -Port 8080

curl.exe --noproxy "*" -H "Accept: application/json" `
  http://<CONTROL_PLANE_IP>:8761/eureka/apps/MARKET-DATA-SERVICE

curl.exe --noproxy "*" `
  http://<CONTROL_PLANE_IP>:8080/actuator/health

curl.exe --noproxy "*" `
  http://<CONTROL_PLANE_IP>:8080/.well-known/jwks.json
```

Expected results are successful TCP connections, Eureka status `UP`, and HTTP `200`
from Gateway health and JWKS. The control-plane operator should also confirm that
the Eureka entry advertises `<MARKET_DATA_HOST_IP>:8082`, not `localhost` or a VPN
address.

To verify the protected Market Data route, obtain a development token through the
Gateway login endpoint and send it as `Authorization: Bearer <token>`. A request
without a token must return `401`; a request with a valid token must not return `401`.
The current scaffold may return `404`, `501`, or `503` after authentication depending
on whether the database profile is enabled; those are application-layer results, not
Wi-Fi or JWT failures.

Firewall guidance:

- The control-plane laptop allows inbound TCP `8761` and `8080` from the team Wi-Fi
  subnet only.
- The service-owner laptop allows inbound TCP `8082` from the control-plane/Gateway IP only.
- Do not expose PostgreSQL (`55432` or `5432`) to the Wi-Fi.
- Do not use a broad inbound rule for all service ports.

## PostgreSQL database profile

The service owns the `market_data` schema. Start the shared PostgreSQL container from the repository root:

```powershell
docker compose up -d --wait postgres
```

For host-based development, the JDBC URL is `jdbc:postgresql://localhost:5432/stockastic`. The future Compose-network URL is `jdbc:postgresql://postgres:5432/stockastic`.

The `database` profile requires these environment variables:

```text
DB_URL=jdbc:postgresql://localhost:5432/stockastic
DB_USERNAME=admin
DB_PASSWORD=<local-only-password>
FLYWAY_ENABLED=true
OWNED_SCHEMA=market_data
```

Run the service with the database profile after exporting the variables (or by copying the service `.env.example` values into your local environment):

```powershell
$env:SPRING_PROFILES_ACTIVE="database"
$env:DB_URL="jdbc:postgresql://localhost:5432/stockastic"
$env:DB_USERNAME="admin"
$env:DB_PASSWORD="<local-only-password>"
$env:OWNED_SCHEMA="market_data"
$env:FLYWAY_ENABLED="true"
.\mvnw.cmd spring-boot:run
```

Check Flyway history with:

```powershell
docker compose exec postgres psql -U admin -d stockastic -c "SELECT installed_rank, version, description, success FROM market_data.flyway_schema_history ORDER BY installed_rank;"
```

Hibernate DDL generation is disabled (`spring.jpa.hibernate.ddl-auto=none`); Flyway owns schema evolution under `classpath:db/migration`. This service must not access another schema.

### Service-local audit history

Migration `V2__create_market_data_audit_log.sql` creates only `market_data.audit_log`.
`AuditEventService` writes the v1 shared envelope in the same transaction as a Market
Data mutation, and `AuditRedactor` applies the shared allowlists before persistence.
The current stock command emits `stock.created`; provider availability, freshness,
import, activate/deactivate, and future admin actions have reserved action names and
are emitted by their owning workflows when those workflows are implemented. The
reserved admin route remains deferred by the approved Market Data contract.

Authorized, bounded time-range, correlation, entity, actor, and export query hooks are
service-local and role protected. Retention duration, archive medium, purge/legal-hold
rules, export format, and public audit-read endpoints remain unresolved decisions and
are intentionally not invented here. Audit rows have no application update/delete
path and the migration revokes public update/delete privileges.

### Migration and rollback procedure

Run migrations through the database profile using the service build; do not run SQL manually
against another service schema:

```powershell
$env:SPRING_PROFILES_ACTIVE="database"
$env:FLYWAY_ENABLED="true"
.\mvnw.cmd -B verify -Dpostgres.integration-tests=true
```

Flyway applies pending versioned migrations from `src/main/resources/db/migration` and records
them in `market_data.flyway_schema_history`. This foundation migration creates no business
tables. Flyway Community does not provide automatic down migrations; for a future migration,
the approved rollback is a reviewed forward migration or deployment of the previous compatible
artifact. Never edit an already-applied migration. For a local-only reset, stop PostgreSQL and
recreate the explicitly named local database/volume only after confirming that local data may be
discarded.

### Database integration tests

With local PostgreSQL running and `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `OWNED_SCHEMA`, and
`FLYWAY_ENABLED` exported as above, enable the one-shot internal seed runner and run:

```powershell
$env:STOCK_IMPORT_ENABLED="true"
.\mvnw.cmd -B "-Dpostgres.integration-tests=true" test
```

The integration tests verify creation of `market_data`, Flyway history placement and schema
restriction, disabled Hibernate schema generation, the complete stock-master import and its
PostgreSQL-backed reconciliation scenarios. Verified on 2026-09-15 with PostgreSQL 17.11:
`Tests run: 49, Failures: 0, Errors: 0, Skipped: 0`. Set `STOCK_IMPORT_ENABLED=true` for
this feature run, then remove the seed opt-in and password from the shell after testing with
`Remove-Item Env:STOCK_IMPORT_ENABLED, Env:DB_PASSWORD`.

## Configuration contract

Configuration is read from environment variables and bound into validated `stockastic.*`
configuration properties. Defaults are intentionally local/non-production. Copy `.env.example`
into your shell environment; do not commit a populated `.env` file.

### Stock-master import setup contract

The stock-master seed is an internal application/job-boundary operation owned by Market Data.
It has no public HTTP route and must not be exposed through the API Gateway. The approved
initial source is the classpath resource
`stock-catalog/stock-universe-200.json`; it contains 200 listings split evenly between NSE
and BSE. BSE symbols and provider listing codes are handled as strings so leading zeroes
are preserved.

The importer assumes the `database` profile is active with PostgreSQL available, the
`market_data` schema owned by this service, and Flyway enabled. It validates the complete
source before mutation, processes only source rows, and uses insert-or-preserve semantics.
Repeated runs are therefore expected to converge without overwriting, deleting,
deactivating, or reactivating records. Local profile runs intentionally disable persistence
and are suitable for parser/configuration checks only.

The future internal trigger must be explicitly configured and use a non-secret source
identifier/path plus a correlation or run identifier. Credentials, provider responses,
raw catalog rows, and raw payloads must never be placed in logs or audit metadata. Safe run
evidence includes source, catalog version/fingerprint, counts, outcome, retryability, and
bounded reason codes. The implementation remains application/job-boundary only; no import
or administrator endpoint is part of this setup.

| Variable | Default | Required |
| --- | --- | --- |
| `SERVICE_NAME`, `SERVICE_DISPLAY_NAME`, `SERVICE_PORT`, `SERVICE_RESPONSIBILITIES` | market-data-service, Market Data Service, 8082, Stock master and market data | No |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `OWNED_SCHEMA`, `FLYWAY_ENABLED` | empty, empty, empty, market_data, true in database profile | Database profile; password is a secret |
| `MARKET_DATA_PROVIDER_ENABLED`, `MARKET_DATA_PROVIDER_BASE_URL`, `MARKET_DATA_PROVIDER_API_KEY` | false, empty, empty | Base URL and API key are required when enabled; API key is a secret |
| `JWT_ENABLED`, `JWT_ISSUER_URI`, `JWT_JWK_SET_URI`, `JWT_AUDIENCE` | true, Gateway issuer/JWKS in shared mode, stockastic | Issuer, JWK Set URI, and audience are required when JWT is enabled |
 | `INTERNAL_AUTH_ENABLED`, `INTERNAL_AUTH_HEADER`, `INTERNAL_AUTH_ISSUER_URI`, `INTERNAL_AUTH_JWK_SET_URI`, `INTERNAL_AUTH_AUDIENCE`, `INTERNAL_AUTH_ALLOWED_CALLERS` | false, X-Internal-Service-Token, Identity issuer/JWK, stockastic, api-gateway/trading-service/portfolio-service | Signed service JWT is required on `/internal/v1/**` when enabled |
| `GATEWAY_SERVICE_IDENTITY_ENABLED`, `GATEWAY_REQUEST_HEADER`, `GATEWAY_SERVICE_NAME`, `GATEWAY_REQUEST_TOKEN` | false, X-Gateway-Request, api-gateway, empty | When enabled, all `/api/**` and `/ws/**` requests require the Gateway proof; the token is a secret |
| `FILE_STORAGE_ENABLED`, `FILE_IMAGE_DIRECTORY` | false, `./var/market-data/images` | No; file upload/storage is not implemented in this scaffold |
| `CORS_ALLOWED_ORIGINS`, `GATEWAY_BASE_URL` | `http://localhost:8080` | No |
| `RATE_LIMIT_ENABLED`, `RATE_LIMIT_REQUESTS_PER_MINUTE`, `RATE_LIMIT_BURST_CAPACITY` | false, 60, 20 | No; enforcement is not implemented in this scaffold |
| `SCHEDULE_ENABLED`, `PRICE_REFRESH_CRON` | false, `0 */5 * * * *` | No; scheduled refresh is not implemented in this scaffold |
| `DISCOVERY_ENABLED`, `EUREKA_ENABLED`, `EUREKA_SERVER_URL`, `EUREKA_INSTANCE_ID` | false, false, `http://localhost:8761/eureka/`, service name and port | URL is required when discovery is enabled |
| `CORRELATION_ID_HEADER`, `STRUCTURED_LOGGING_ENABLED` | `X-Correlation-Id`, true | No |

JWT validation is active at the service boundary when shared-Wi-Fi configuration is used; the
Gateway-issued token must have the configured issuer and `stockastic` audience. Role and scope
claims are normalized using the Gateway convention (`roles`/`role` to `ROLE_*`, `scope`/`scp` to
`SCOPE_*`). The stock mutation requires administrator or reviewer authority; public market reads
remain public. When Gateway service identity enforcement is enabled, the service independently
requires the configured constant-time token proof and `X-Authenticated-Service` name on service
API/WebSocket requests. Missing or invalid proof returns the safe `401` envelope and never logs
the credential. Signed internal service JWT validation is wired to `/internal/v1/**`; the current
scaffold has no approved Market Data internal business endpoint or caller, so no domain client is
invented. Provider integration, file storage, rate-limit enforcement, schedules, and CORS
enforcement remain outside this scaffold beyond their validated configuration contract. Eureka is
optional for isolated local mode but required for the shared-Wi-Fi setup. The service has no
dependency on another business service.

To roll back configuration safely, disable the optional provider, JWT, internal auth, file,
rate-limit, schedule, and discovery flags, then redeploy the previous service image. Database
schema changes are owned by Flyway and are not rolled back by this configuration change.

Eureka registration is enabled by default. Override `EUREKA_SERVER_URL`, `EUREKA_ENABLED`,
`DISCOVERY_ENABLED`, or `EUREKA_INSTANCE_ID` through the environment; do not hard-code registry
addresses in business code.

### Internal stock-master import

The approved seed is an internal application/job-boundary operation. It has no HTTP
controller and no API Gateway route. With PostgreSQL available and the `database` profile
configured, opt in for one startup run:

```powershell
$env:SPRING_PROFILES_ACTIVE="database"
$env:STOCK_IMPORT_ENABLED="true"
$env:STOCK_IMPORT_SOURCE="classpath:stock-catalog/stock-universe-200.json"
.\mvnw.cmd spring-boot:run
```

Keep `STOCK_IMPORT_ENABLED=false` for normal service starts. The source is validated in
full before mutation; rows use insert-or-preserve semantics. Retrying a partial or
dependency-failed run is safe, while omitted source rows are never deleted, deactivated,
or reactivated. Inspect the structured completion log and `market_data.audit_log` for
safe counts, outcome, correlation ID, fingerprint, reason codes, retryability, and the
append-only `stock.imported` event. Raw rows, payloads, credentials, tokens, passwords,
and provider responses are excluded. Remove the opt-in flag after the run with
`Remove-Item Env:STOCK_IMPORT_ENABLED`.

## Package structure

```text
com.stockastic.marketdata/
|-- controller/
|-- dto/request/
|-- dto/response/
|-- entity/
|-- exception/
|-- audit/
|-- mapper/
|-- repository/
|-- service/impl/
`-- config/
```

The example stock slice enforces `Controller -> Service -> Repository`, uses constructor injection, maps entities to response DTOs, and keeps transactions in the service layer. Unit and disabled integration-test placeholders are included.

## Commands

```powershell
.\mvnw.cmd test
.\mvnw.cmd verify
```

## REST error and correlation contract

All HTTP failures use the same JSON envelope:

```json
{
  "code": "VALIDATION_ERROR",
  "message": "One or more fields are invalid.",
  "correlationId": "corr-8c9f2d",
  "fieldErrors": [{"field": "symbol", "code": "INVALID", "message": "must not be blank"}],
  "retryable": false
}
```

The service accepts `X-Correlation-Id` values containing only safe ASCII
characters (`A-Za-z0-9._:-`, up to 128 characters). Missing or unsafe values are
replaced with a UUID, echoed on the response, placed in the request context, and
added to the logging MDC. Validation, malformed input, authentication,
authorization, not-found, dependency, and unexpected failures all use this
envelope. GET market reads are public; write endpoints remain authenticated.

JaCoCo reporting is configured during `test`. Springdoc metadata is available under `/v3/api-docs` and `/swagger-ui.html`.

## Replacement points

To change `SERVICE_NAME`, update the Initializr coordinates, `spring.application.name`, README, health response, service metadata, and any Gateway/service-registry mappings. Revisit the base package and directory path if the service is renamed or split.
