# Trading Service

## Scaffold status

This is a Spring Boot 4.x / Java 21 scaffold for `trading-service`, assigned port
`8083` and owned PostgreSQL schema `trading`.

Responsibilities placeholder: receive orders, validate funds/holdings, check order
details, route orders to a broker/exchange, track status, handle confirmations,
update portfolio/positions, manage cancellation/failure, retain trade history, and
send trade updates. No production trading behavior is implemented here.

## Market Data execution contract

Trading registers and removes authenticated execution subscriptions with Market Data
for stocks that have active stop-loss or auto-sell rules. These subscriptions belong
to Trading's monitoring lifecycle, continue when no browser viewer exists, and do not
depend on browser display WebSockets. Market Data uses its shared provider WebSocket
connection and delivers normalized low-latency
`market-data.realtime-price.updated` updates. The browser-only
`market-data.price.updated` event is not an execution input.

Trading owns stop-loss/auto-sell evaluation, order creation through the standard sell
path, and duplicate-trigger prevention. On registration or recovery it uses the Redis
latest normalized quote snapshot/provider snapshot for initial synchronization. Redis
is rebuildable cache/coordination storage and is neither durable event delivery nor the
sole live stream. Trading handles stale feeds, disconnects, price gaps, slippage,
out-of-order data, and idempotent/concurrent retries according to its fail-safe rule
policy. Trading connects to Market Data through one authenticated, long-lived internal
WebSocket per service instance and controls execution subscriptions with
subscribe/unsubscribe messages.

The Market Data five-minute outbox is a separate finalized-candle path. Provider REST
completed candles are persisted to PostgreSQL before `MARKET_5M_CANDLE_CLOSED` is
written to the Market Data transactional outbox; that event is not sufficient for
tick-level stop-loss or auto-sell execution.

## Run without PostgreSQL

From this directory:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

Windows:

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
```

The local profile excludes datasource, Hibernate, and Flyway auto-configuration.
It also disables Eureka registration/discovery, JWT validation, and generated local
security users so startup does not require
secrets or another service. Keep direct service access local-only; the frontend
must communicate with the Gateway on port `8080`, never directly with this service.
Readiness is available at `GET http://localhost:8083/actuator/health/readiness` and
the scaffold endpoint at `GET http://localhost:8083/internal/v1/trading/health`.

## TR-US-001 order preview eligibility

Authenticated investors use the Gateway-only `POST /api/v1/trading/orders/preview`
route. Trading derives the user from the verified security context, checks Identity
first, then checks the canonical Market Data `stockId`. Account or stock business
rejections are safe non-retryable responses; timeout, unavailable, malformed,
stale, contradictory, or otherwise untrustworthy dependency results return
retryable `503 ELIGIBILITY_DEPENDENCY_UNAVAILABLE`. No preview request creates an
order, reservation, Portfolio call, outbox event, or durable eligibility cache.

For local development, set `ELIGIBILITY_MOCK_MODE=true` (the local profile already
uses this mode) or provide the configured Identity and Market Data base URLs and
internal service-token mechanism. Endpoint URLs, timeouts, and the maximum one
read retry are configuration values; credentials and tokens must remain in the
runtime secret mechanism. Contract-faithful fixtures live under
`src/test/resources/tr-us-001/` and are test-only; no migration or production seed
data is needed.

## PLAT-007 service security boundary

Trading independently validates bearer JWTs when `JWT_ENABLED=true`. The decoder
validates the configured issuer (when present), JWK signature, audience, expiration,
and not-before claims. Invalid, missing, expired, malformed, or forged tokens are
returned as safe `401` responses using the Trading error envelope.

The Gateway proof is independently validated for every `/api/**` request when
`GATEWAY_ONLY_ENABLED=true`; it is defense in depth and is not the internal service identity.
Non-public `/internal/v1/**` requests require a short-lived signed JWT in
`X-Internal-Service-Token`. Trading validates the signature, issuer, audience, expiry,
service token type, and caller allowlist before establishing `SERVICE_IDENTITY` and
`SERVICE_CALLER_*`. Client-supplied identity headers are not trusted.

The current scaffold order endpoint requires an investor/user authority
(`ROLE_USER`, `ROLE_INVESTOR`, `SCOPE_USER`, or `SCOPE_INVESTOR`); an admin claim
alone cannot perform investor actions. Resource ownership checks will be added with
the approved persisted order/read/update endpoints because the current scaffold
does not yet expose a resource identifier or persist orders. Health and documentation
endpoints remain public as documented above.

## PostgreSQL database profile

This service owns the `trading` schema and must not access another service's schema.
Start the shared PostgreSQL container from the repository root:

```powershell
docker compose up -d --wait postgres
```

The required database-profile variables are `SPRING_PROFILES_ACTIVE=database`,
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `OWNED_SCHEMA=trading`, and
`FLYWAY_ENABLED=true`. Startup fails before serving traffic when the database
profile is active and any of those values are missing or Flyway is disabled. The
host JDBC URL is `jdbc:postgresql://localhost:5432/stockastic`; the future
Compose-network URL is `jdbc:postgresql://postgres:5432/stockastic`. Use only
local uncommitted values for database passwords.

Run with the database profile after exporting those variables:

```powershell
.\mvnw.cmd spring-boot:run
```

Flyway migrations are read from `classpath:db/migration`, create the owned schema,
and store history in `trading.flyway_schema_history`. Check the history with:

```powershell
docker compose exec postgres psql -U admin -d stockastic -c "SELECT installed_rank, version, description, success FROM trading.flyway_schema_history ORDER BY installed_rank;"
```

Hibernate DDL generation is disabled (`spring.jpa.hibernate.ddl-auto=none`), so
schema changes must use versioned Flyway migrations. The `local` profile remains
available and excludes datasource, Hibernate, and Flyway auto-configuration.

### PLAT-005 database contract

The trading service has one immutable owner schema: `trading`. `OWNED_SCHEMA` is
validated at startup and must remain `trading`; it cannot be used to point this
service at `identity`, `market_data`, `portfolio`, or
`notification_delivery`. JPA's default schema, Flyway's configured schemas, and
the explicit schema on trading entities all use this same value.

Migration files are forward-only and use the following convention:

- `V<integer>__<snake_case_description>.sql`, with one ordered, deployable change
  per version;
- DDL is limited to the `trading` schema and must not add cross-schema foreign
  keys, writes, or direct table dependencies;
- schema and column names use lowercase `snake_case`; timestamps use
  `timestamptz`; monetary values use explicit `numeric` precision and scale; and
  status values are constrained by the owning migration;
- `clean` is disabled, migrations are validated before startup, and out-of-order
  migrations are rejected.

Rollback is performed by deploying the previous compatible artifact and applying
an approved forward migration or restore procedure. Applied migrations and
`trading.flyway_schema_history` are never edited or deleted in place. The
service-local checks validate migration naming/content and entity schema
qualification; the PostgreSQL integration check validates clean creation and
the recorded migration history when `-Dpostgres.integration-tests=true` is used.

## Configuration

The service uses validated `@ConfigurationProperties` for `stockastic.service`,
`stockastic.security`, `stockastic.cors`, and `stockastic.cache`. Values are
injected through environment variables and must not be hard-coded in source,
examples, logs, build artifacts, container images, or client bundles.

| Environment variable | Property | Default | Required |
| --- | --- | --- | --- |
| `SERVICE_NAME` | `spring.application.name` | `trading-service` | No |
| `SERVICE_DISPLAY_NAME` | `stockastic.service.display-name` | `Trading Service` | No |
| `SERVICE_PORT` | `server.port`, `stockastic.service.port` | `8083` | No |
| `API_VERSION` | `stockastic.service.api-version` | `v1` | No |
| `SERVICE_RESPONSIBILITIES` | `stockastic.service.responsibilities` | Scaffold responsibility text | No |
| `OWNED_SCHEMA` | `stockastic.service.owned-schema`, Flyway/JPA schema | `trading` | Required with `database` profile |
| `DB_URL` | `spring.datasource.url` | empty | Required with `database` profile |
| `DB_USERNAME` | `spring.datasource.username` | empty | Required with `database` profile |
| `DB_PASSWORD` | `spring.datasource.password` | empty | Required with `database` profile |
| `FLYWAY_ENABLED` | `spring.flyway.enabled` | `false` | Must be `true` with `database` profile |
| `JWT_ENABLED` | `stockastic.security.jwt.enabled` | `false` | No |
| `JWT_ISSUER_URI` | `stockastic.security.jwt.issuer-uri` | empty | Required when JWT is enabled unless `JWT_JWK_SET_URI` is set |
| `JWT_JWK_SET_URI` | `stockastic.security.jwt.jwk-set-uri` | empty | Required when JWT is enabled unless `JWT_ISSUER_URI` is set |
| `JWT_AUDIENCE` | `stockastic.security.jwt.audience` | `stockastic` | Required when JWT is enabled by the deployment contract |
| `GATEWAY_ONLY_ENABLED` | `stockastic.security.gateway-only` | `true` in deployed/default profile; `false` in local | No |
| `GATEWAY_REQUEST_HEADER` | `stockastic.security.gateway.header-name` | `X-Gateway-Request` | Required and must match the Gateway convention |
| `GATEWAY_REQUEST_TOKEN` | `stockastic.security.gateway.token` | empty | Required when Gateway-only enforcement is enabled |
| `GATEWAY_SERVICE_NAME` | `stockastic.security.gateway.service-name` | `api-gateway` | Required |
| `GATEWAY_SERVICE_MARKER_HEADER` | `stockastic.security.gateway.marker-header` | `X-Authenticated-Service` | Required |
| `CORS_ALLOWED_ORIGINS` | `stockastic.cors.allowed-origins` | `http://localhost:8080` | No |
| `CORS_ALLOWED_METHODS` | `stockastic.cors.allowed-methods` | `GET,POST,PUT,PATCH,DELETE,OPTIONS` | No |
| `CORS_ALLOWED_HEADERS` | `stockastic.cors.allowed-headers` | `Authorization,Content-Type,X-Correlation-ID` | No |
| `CORS_EXPOSED_HEADERS` | `stockastic.cors.exposed-headers` | `X-Correlation-ID` | No |
| `CORS_ALLOW_CREDENTIALS` | `stockastic.cors.allow-credentials` | `true` | No |
| `CACHE_READ_MODEL_NAME` | `stockastic.cache.read-model-name` | `trading-read-model` | No |
| `CACHE_MAXIMUM_SIZE` | `stockastic.cache.maximum-size` | `1000` | No |
| `CACHE_TTL` | `stockastic.cache.ttl` | `5m` | No; must be positive |
| `CACHE_RECORD_STATS` | `stockastic.cache.record-stats` | `true` | No |
| `DISCOVERY_ENABLED` | `spring.cloud.discovery.enabled` | `true`, `false` in local profile | Required only when service discovery is used |
| `EUREKA_ENABLED` | `eureka.client.enabled` | `true`, `false` in local profile | Required only when Eureka is used |
| `EUREKA_SERVER_URL` | `eureka.client.service-url.defaultZone` | `http://localhost:8761/eureka/` | Required when Eureka is enabled |
| `EUREKA_PREFER_IP_ADDRESS` | `eureka.instance.prefer-ip-address` | `true` | No |
| `EUREKA_REGISTRY_FETCH_INTERVAL_SECONDS` | `eureka.client.registry-fetch-interval-seconds` | `30` | No |
| `EUREKA_INITIAL_REPLICATION_INTERVAL_SECONDS` | `eureka.client.initial-instance-info-replication-interval-seconds` | `10` | No |
| `EUREKA_INSTANCE_ID` | `eureka.instance.instance-id` | `${spring.application.name}:${server.port}` | No |

N/A settings for this scaffold:

- Provider credentials: no broker, exchange, market-data, or payment provider client is implemented.
- File storage: no file upload, export, or object storage path is implemented.
- Service-local rate limiting: enforced at the API Gateway, not in this service.
- Schedules: no scheduled trading or reconciliation job is implemented.

For local development, `application-local.yml` disables JWT and Gateway-only
enforcement; tests provide explicit security properties and a non-secret fixture
proof. For Gateway-routed deployments, enable `GATEWAY_ONLY_ENABLED`, provide
`GATEWAY_REQUEST_TOKEN` through the deployment secret mechanism, and keep the
token out of source, logs, and error responses. No database migration is needed
for this security boundary because the current scaffold does not persist orders.

Rollback: redeploy the previous compatible trading-service artifact with its prior
environment. If the database profile was enabled, leave the `trading` schema and
Flyway history intact; do not run `flyway clean` or delete migration history.

## Package structure

```text
src/main/java/com/stockastic/com/stockastic/marketdata/
├── controller/
├── dto/request/
├── dto/response/
├── entity/
├── exception/
├── mapper/
├── repository/
├── service/impl/
└── config/
```

The example flow is `Controller -> Service -> Repository`; controllers return DTOs,
not entities. The repository is intentionally a placeholder and no database write is
performed by the scaffold.

## Tests

```bash
./mvnw test
./mvnw verify
```

Unit-test placeholders cover the service business boundary. PostgreSQL integration
coverage runs with the shared database when `-Dpostgres.integration-tests=true` is
supplied; otherwise it is skipped so the standard test run remains PostgreSQL-independent.

```powershell
mvn.cmd '-Dpostgres.integration-tests=true' test
```

## Replacement points

To create another service from this scaffold, replace `SERVICE_NAME`,
`SERVICE_DISPLAY_NAME`, `BASE_PACKAGE`, `SERVICE_PORT`, `OWNED_SCHEMA`, and
`SERVICE_RESPONSIBILITIES` in configuration and the Maven/package declarations;
rename the bootstrap and example domain types, update the Gateway contract, and
create only approved migrations and behavior for that service.

This repository contains only a scaffold at this stage: no database, schema, table,
production secrets, cross-service database access, direct frontend access, or
unapproved domain behavior is included.
