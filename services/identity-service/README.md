# Identity Service

## REST contract conventions

The identity service is the PLAT-006 representative implementation for the shared REST
contract. Public DTOs are explicit records under `dto/request` and `dto/response`; JPA
entities never cross the controller boundary. Request DTOs reject unknown fields so
server-owned fields cannot be supplied by clients.

Validation and malformed-request failures use the stable envelope:

```json
{
  "code": "VALIDATION_ERROR",
  "message": "One or more fields are invalid.",
  "timestamp": "2026-01-01T00:00:00Z",
  "path": "/api/v1/identity/scaffold",
  "correlationId": "client-or-generated-id",
  "fieldErrors": [{"field": "displayName", "code": "INVALID", "message": "displayName is required"}],
  "retryable": false
}
```

Every response receives an `X-Correlation-Id` header. A safe caller-provided value is
propagated; missing, oversized, or unsafe values are replaced with a generated UUID.
The same value is placed in the error envelope and MDC for structured logging.

Status: registration slice implemented. `V3__create_identity_registration.sql` adds Identity-owned
account, credential, and registration-consent tables; login/session flows remain outside this story.
The persistence-backed registration controller is active in the `database` profile; the `local`
profile remains a no-PostgreSQL scaffold and is covered by standalone contract tests.

## Service placeholders

- Service name: `identity-service` (`SERVICE_NAME`)
- Display name: `Identity Service` (`SERVICE_DISPLAY_NAME`)
- Responsibility: user identity, registration, authentication, browser session management, access
  and refresh credential lifecycle, logout, password management, email and mobile verification,
  roles and permissions, account security, and authentication audit events
- Assigned port: `8081` (`SERVICE_PORT`)
- Intended owned PostgreSQL schema: `identity` (`OWNED_SCHEMA`)
- Public browser traffic: API Gateway only on `http://localhost:8080`; the frontend must not call
  this service directly

## Run without PostgreSQL

Java 21 is required. From this directory:

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
.\mvnw.cmd spring-boot:run
```

The local profile excludes `DataSourceAutoConfiguration`, `HibernateJpaAutoConfiguration`, and
`FlywayAutoConfiguration`. Verify readiness at
`http://localhost:8081/actuator/health/readiness`.

## Run with PostgreSQL

Start the shared PostgreSQL container from the repository root:

```powershell
Copy-Item .env.example .env
# Replace POSTGRES_PASSWORD in .env with a local-only password.
docker compose up -d postgres
docker compose ps postgres
```

Then configure the Identity service from this directory. The service owns only the `identity`
schema, and Flyway stores `flyway_schema_history` in that schema:

```powershell
$env:SPRING_PROFILES_ACTIVE = "database"
$env:DB_URL = "jdbc:postgresql://localhost:5432/stockastic"
$env:DB_USERNAME = "admin"
$env:DB_PASSWORD = "<same local password used by PostgreSQL>"
$env:OWNED_SCHEMA = "identity"
$env:FLYWAY_ENABLED = "true"
.\mvnw.cmd spring-boot:run
```

If host port `5432` is already occupied, set `POSTGRES_PORT` when starting Compose and use the
same alternate port in `DB_URL`.

When the service is later added to the shared Compose network, use
`jdbc:postgresql://postgres:5432/stockastic`. Hibernate DDL is explicitly `none`; Flyway is the
only schema-evolution mechanism. The Identity service must never read or write another service's
schema, and cross-schema foreign keys are prohibited.

## Migration conventions

The Identity service owns only the `identity` PostgreSQL schema. `OWNED_SCHEMA` is externally
configurable for deployment wiring but is validated at startup and must remain `identity`; changing
it to another service schema fails validation. The database profile configures both Hibernate and
Flyway to use that owner schema, and Flyway creates `identity.flyway_schema_history` there.

Migrations follow these rules:

- Use immutable, versioned names such as `V1__initialize_identity_schema.sql`.
- Apply only identity-owned schema objects; never reference another service schema, use a shared
  cross-service table, or add a cross-schema foreign key.
- Keep Hibernate DDL at `none`; Flyway is the only schema-evolution mechanism.
- Add forward migrations for changes. Never edit a migration after it has been applied.
- For rollback, stop or roll back the application to a compatible version and use an approved
  compensating migration or database restore. Do not use ad-hoc destructive SQL in deployment.

The registration migration creates only Identity-owned account, credential, and consent tables.
The database-profile integration test verifies schema creation, Flyway-history placement, clean
validation, and repeat migration safety. A source-level migration test rejects references to known
non-owned schemas and destructive rollback SQL.

## PLAT-011 audit evidence

`V2__create_identity_audit_log.sql` creates the append-only `identity.audit_log` table and indexes
for correlation, entity, actor, and occurrence-time queries. It implements the shared
`audit-event-v1` envelope. The currently implemented development JWT endpoint records only
`authentication.succeeded` and `authentication.failed`, in the same authoritative database
transaction as the audit insert; an audit failure prevents a successful response from being
reported. The local profile deliberately has no database and therefore remains a non-durable
development scaffold.

Audit payload maps are allowlisted according to the shared redaction policy; passwords, tokens,
identifiers such as usernames, and request bodies are never copied into the audit table. The
correlation ID is a UUID propagated from `X-Correlation-Id`; trace and request IDs are retained as
opaque values only. Refresh, logout, password/security, account-status, role/permission, KYC, and
administrative authorization actions are not implemented by this scaffold and must add their own
same-transaction calls when their approved Identity stories introduce those workflows.

Retention duration, authorized read/export API, export authorization, and asynchronous export
mechanics are unresolved product/security decisions. No retention job, export endpoint, or purge
operation is enabled until those decisions are approved.

Verify the schema and migration history from the repository root:

```powershell
docker compose exec postgres psql -U admin -d stockastic `
  -c "SELECT table_schema, table_name FROM information_schema.tables WHERE table_schema = 'identity';"
```

## Configuration

Runtime settings are externalized through environment variables; changing an environment value
does not require a source change or rebuild. `.env.example` documents safe local values and must
not be replaced with real credentials in Git. For local development, use the `local` profile.
The `database` profile requires `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` and fails startup when
any of them is missing or blank.

The supported configuration groups are:

| Group | Variables | Validation and ownership |
| --- | --- | --- |
| Service identity | `SERVICE_NAME`, `SERVICE_DISPLAY_NAME`, `SERVICE_PORT`, `OWNED_SCHEMA`, `SERVICE_RESPONSIBILITIES` | Required service metadata; the service owns only the `identity` schema. |
| Database and migrations | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `FLYWAY_ENABLED` | Required only with the `database` profile; Hibernate DDL remains disabled. |
| Service discovery | `EUREKA_ENABLED`, `DISCOVERY_ENABLED`, `EUREKA_SERVER_URL`, `EUREKA_INSTANCE_ID`, `EUREKA_PREFER_IP_ADDRESS`, interval settings | Local defaults disable discovery; deployment supplies the registry address and instance settings. |
| JWT validation | `JWT_ENABLED`, `JWT_ISSUER_URI` or `JWT_JWK_SET_URI`, `JWT_AUDIENCE` | When enabled, a key source and audience are required at startup. |
| Gateway boundary | `GATEWAY_ONLY_ENABLED`, `GATEWAY_REQUEST_HEADER`, `GATEWAY_REQUEST_TOKEN` | When enabled, the gateway token is required and is never logged. |
 | Internal authentication | `INTERNAL_AUTH_ENABLED`, `INTERNAL_AUTH_HEADER`, `INTERNAL_AUTH_ISSUER_URI`, `INTERNAL_AUTH_JWK_SET_URI`, `INTERNAL_AUTH_AUDIENCE`, `INTERNAL_AUTH_ALLOWED_CALLERS`, `INTERNAL_CLIENT_SECRET_*` | When enabled, signed service tokens and Identity client credentials are required; secrets are never logged. |
| CORS | `CORS_ALLOWED_ORIGINS`, `CORS_ALLOWED_METHODS`, `CORS_ALLOWED_HEADERS` | Explicit origins are required; wildcard origins are rejected because credentials are allowed. |
| Operations | `LOG_FORMAT` | Uses structured logging without secret values. |

### Boundary enforcement

When `GATEWAY_ONLY_ENABLED=true`, every `/api/v1/**` request must include the configured
gateway proof header and value. Requests that are missing or fail the constant-time comparison
receive a safe `403 FORBIDDEN` response. Public identity authentication endpoints remain
reachable through the gateway, but they are still subject to this service boundary when the
gateway-only setting is enabled.

When `JWT_ENABLED=true`, protected identity endpoints require a valid bearer token whose issuer
and audience pass the configured validators. User identity routes require a user or investor
role; administrative KYC routes require an admin or reviewer role. An admin-only token does not
implicitly receive user authority. Expired, forged, or otherwise invalid tokens receive a safe
`401 UNAUTHORIZED` response, while insufficient roles receive `403 FORBIDDEN`.

When `INTERNAL_AUTH_ENABLED=true`, `POST /internal/v1/identity/token` accepts HTTP Basic
credentials for a configured service client and returns a short-lived signed service JWT.
Application services send that JWT in `X-Internal-Service-Token`. Each receiver independently
validates the signature, issuer, audience, expiry, `token_type=service`, service name, and its
caller allowlist before establishing `SERVICE_IDENTITY` and `SERVICE_CALLER_*` authorities.
Service authentication is separate from end-user authentication and cannot impersonate a user.
Invalid, expired, unknown, or unauthorized service tokens do not establish service identity.
Secret values are never logged or returned in responses.

Registration settings include `BCRYPT_STRENGTH`, `CONSENT_TERMS_VERSION`, and
`CONSENT_PRIVACY_VERSION`. The public rate limit is owned by the Gateway; the local Gateway
profile enables its documented default of 120 requests per 60 seconds.

## Package structure

```text
com.stockastic.identity/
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

The example `identity/scaffold` slice remains as a compatibility placeholder. The registration
vertical slice adds explicit request/response DTOs, Identity-owned persistence, transactional
service behavior, adaptive password hashing, consent-policy validation, safe conflict errors, and
Gateway-routed frontend states.

## Tests and build

```powershell
.\mvnw.cmd test
.\mvnw.cmd verify
```

JaCoCo reports are generated under `target/site/jacoco`. The PostgreSQL integration-test
coverage is enabled with `-Dpostgres.integration-tests=true` while the shared database is running:

```powershell
$env:DB_URL = "jdbc:postgresql://localhost:5432/stockastic"
$env:DB_USERNAME = "admin"
$env:DB_PASSWORD = "<same local password used by PostgreSQL>"
$env:OWNED_SCHEMA = "identity"
$env:FLYWAY_ENABLED = "true"
.\mvnw.cmd -Dpostgres.integration-tests=true test
```

The integration test verifies the database profile, Flyway version, owned schema, schema-history
table, disabled Hibernate schema generation, migration validation, and repeat migration safety.
The regular test suite still uses the `local` profile and starts without PostgreSQL. The
PostgreSQL-backed test remains opt-in because it requires an externally managed database.

## Replacement points

To create another service from this scaffold, replace `SERVICE_NAME`,
`SERVICE_DISPLAY_NAME`, `SERVICE_PORT`, `OWNED_SCHEMA`, and `SERVICE_RESPONSIBILITIES`; update
the Java base package and bootstrap class; rename the service-specific DTO/entity/repository/
service/controller classes; update OpenAPI metadata and the service contract; and add only
approved migrations and domain behavior for the new owner.
