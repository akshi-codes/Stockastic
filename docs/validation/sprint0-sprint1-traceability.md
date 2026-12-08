# Sprint 0 and Sprint 1 traceability

## Source and scope

The single source of truth is [`docs/planning/backlog.md`](../planning/backlog.md).
It marks `PLAT-000` as Sprint 0 / Done; `PLAT-002` and `PLAT-010` as Sprint 1 /
Done; and the other Sprint 1 tickets through `PLAT-011` as To Do. `PLAT-009`
appears under Sprint 2 and is deliberately not implemented here. This report
records repository evidence and does not change the backlog status.

The internal-authentication implementation is restricted to
`service-registry`, `api-gateway`, `identity-service`, `market-data-service`,
`trading-service`, and `portfolio-service`. Notification and Market AI are
excluded at the user's direction.

## Ticket traceability

| Ticket | Backlog status | Services / components | API, data, or messaging evidence | Test / document evidence | Repository validation |
|---|---|---|---|---|---|
| `PLAT-000` | Sprint 0 / Done | Platform, all service boundaries | Approved architecture, ERD, ownership and release decisions | `docs/architecture/*.mmd`, `docs/planning/backlog.md`, `contracts/index.md` | PASS for the recorded Sprint 0 baseline; this change preserves the ownership and exclusion decisions |
| `PLAT-001` | Sprint 1 / To Do | React plus eight planned Spring deployables; six active services are in this implementation scope | Unique service names/ports and health configuration exist; full clean eight-app runtime is not reverified here | Service READMEs and active service tests | PARTIAL: scaffolds/configuration exist, but the backlog ticket remains unaccepted and full runtime proof is absent |
| `PLAT-002` | Sprint 1 / Done | Service Registry and Eureka clients | Eureka server on `:8761`; stable `lb://` service IDs and registration settings | `docs/planning/PLAT-002-phase-2-registration.md`, `scripts/verify-eureka-registration.ps1` | PASS for the recorded Done implementation; runtime script was not rerun as part of the auth change |
| `PLAT-003` | Sprint 1 / To Do | Gateway and routed active services | `GatewayRoutes`, CORS, rate-limit, JWT, correlation and WebSocket route configuration | Gateway tests and frontend gateway contract tests | PARTIAL: edge configuration exists, but full downstream/container and WebSocket acceptance is not proven |
| `PLAT-004` | Sprint 1 / To Do | All active services | `.env.example`, profile-specific YAML, validated database/JWT/provider/security properties | Per-service configuration validation tests | PARTIAL: security variables are now standardized and secrets are externalized, but full deployment/secret-provider validation is absent |
| `PLAT-005` | Sprint 1 / To Do | Identity, Market Data, Trading, Portfolio; Notification excluded | V1/V2/V3 service-local Flyway migrations and owned schemas; no cross-schema business writes | Migration/audit tests exist, database integration checks are skipped without PostgreSQL | PARTIAL: active schemas and migrations exist, but clean/upgrade/rollback execution and separate runtime credentials are not proven |
| `PLAT-006` | Sprint 1 / To Do | Gateway, all active REST services, frontend | Versioned `/api/v1` paths, validation/error writers, `X-Correlation-Id`, explicit DTOs | Service unit tests and frontend contract/integration tests | PARTIAL: conventions are present, but complete representative contract/OpenAPI compatibility coverage is not established |
| `PLAT-007` | Sprint 1 / To Do | Gateway, Identity, Market Data, Trading, Portfolio | User JWT at edge/service boundaries; `POST /internal/v1/identity/token`; `X-Internal-Service-Token`; JWK validation and caller allowlists | Gateway spoof-header test; identity token/security tests; receiver filter tests | PARTIAL: signed internal-auth foundation is implemented and independently enforced, but no full real-service end-to-end flow or revocation store exists |
| `PLAT-008` | Sprint 1 / To Do | React client and Gateway API client | React Router, Redux Toolkit, redux-persist allowlist, Axios client/interceptors, protected routes | Frontend unit/integration/contract/accessibility tests | PARTIAL: shell and tests exist; full authenticated live API workflow is not proven |
| `PLAT-010` | Sprint 1 / Done | All active services and Registry | Actuator health/readiness/metrics, structured logging, correlation and redaction defaults | `docs/planning/PLAT-010-observability-health.md`, `scripts/verify-observability-conventions.ps1` | PASS for the recorded Done implementation; this change retains the conventions |
| `PLAT-011` | Sprint 1 / To Do | Identity, Market Data, Trading, Portfolio domain services | Service-local append-only `audit_log` migrations/entities using audit-event-v1 | Audit unit tests and local migration tests; DB-backed tests are skipped without PostgreSQL | PARTIAL: envelope, redaction, migrations and local services exist, but full transactional/retention/export acceptance is not proven |

## Acceptance-criterion review

| Ticket | Criterion 1 | Criterion 2 | Criterion 3 | Main gap preventing a clean acceptance |
|---|---|---|---|---|
| `PLAT-000` | PASS — approved ERD/architecture evidence | PASS — ownership/exclusion decisions recorded | PASS — backlog and decisions are traceable | None identified in the recorded Sprint 0 baseline |
| `PLAT-001` | PARTIAL — scaffolds are present, full eight-app boot not proven | PARTIAL — service config/health exists, runtime isolation not fully exercised | PASS — no shared domain repository module found in active scope | No full clean runtime/containers acceptance |
| `PLAT-002` | PASS — stable Eureka IDs/configuration present | PASS — health and retry/readiness conventions documented | PARTIAL — registration script exists but was not rerun in this change | Runtime registry proof not repeated here |
| `PLAT-003` | PARTIAL — routes exist, internal service-token endpoint is not public Gateway route | PASS — CORS/rate/JWT/correlation configuration and tests exist | PARTIAL — downstream failure/WebSocket end-to-end proof is absent | No full routed runtime test |
| `PLAT-004` | PARTIAL — most settings are environment-backed and validated | PASS — no real secrets/private keys committed | PASS — local/test defaults are documented | No full deployment secret-provider validation |
| `PLAT-005` | PARTIAL — four active owner schemas have migrations; notification is excluded | PARTIAL — conventions/migrations exist but rollback/upgrade not run | BLOCKED — requires live PostgreSQL clean/upgrade checks | Database runtime unavailable/not executed |
| `PLAT-006` | PARTIAL — conventions are present but not all service contracts are automated | PARTIAL — representative responses/tests exist | PARTIAL — compatibility suite is not complete across every service | Cross-service contract coverage is incomplete |
| `PLAT-007` | PASS — Gateway user JWT and independent receiver auth are wired | PASS — service identity is separate from user roles and static Gateway proof | PARTIAL — unit security evidence exists; live end-to-end/revocation coverage is absent | No full real dependency flow; stateless JWT revocation is not implemented |
| `PLAT-008` | PASS — route/state shell and persistence allowlist exist | PARTIAL — Axios/session behavior is tested but not live against Gateway | PASS — protected/direct-route states are represented | No live frontend-to-service acceptance |
| `PLAT-010` | PASS — common Actuator/log/metric configuration exists | PASS — detail exposure/redaction conventions are configured | PARTIAL — operational job/feed dashboards are not demonstrated in this change | Runtime observability proof is limited |
| `PLAT-011` | PASS — local audit migrations/entities exist for active domain services | PARTIAL — redaction/local writes exist; full required-action transaction matrix is incomplete | PARTIAL — retention/export hooks exist as plans but live evidence is absent | No live database migration/transaction/export verification |

## Internal-auth implementation evidence

- Identity issues signed service JWTs in `services/identity-service/src/main/java/com/stockastic/identity/controller/JwtIssuerController.java`.
- Gateway obtains/caches/retries those tokens in `services/api-gateway/src/main/java/com/stockastic/gateway/security/InternalServiceTokenProvider.java` and forwards them in `InternalServiceTokenWebFilter.java`.
- Active receivers independently validate the token in their `InternalServiceAuthenticationFilter` classes and authorize `/internal/v1/**` with `SERVICE_IDENTITY`.
- Client-supplied `X-Internal-Service-Token`, `X-Internal-Service`, `X-Authenticated-Service`, and Gateway proof headers are stripped before Gateway adds trusted runtime headers.
- The canonical contract is [`contracts/platform/internal-service-auth-v1.md`](../../contracts/platform/internal-service-auth-v1.md).

## Regression and remaining gaps

No notification or Market AI file was modified. The current auth change compiles in
Identity, Market Data, Trading, Portfolio, and Gateway test/build paths where the
wrappers are available. Remaining validation gaps are:

1. Trading's existing `TradingSecurityIntegrationTest.investorCanReachCurrentOrderBoundary`
   fails because `AuditEventService` cannot persist without its database path; this
   is an existing business/audit scaffold failure, not an internal-auth failure.
2. Portfolio's local smoke tests now pass with a valid Spring Boot structured-log
   setting (`LOG_FORMAT=logstash`); the six PostgreSQL-backed integration tests remain
   skipped because no database fixture was available.
3. The root Compose file starts PostgreSQL only; there is no full multi-service
   container startup or live Gateway-to-downstream acceptance run.
4. PLAT-009 is Sprint 2. No Trading-to-Portfolio or Portfolio-to-Market-Data business
   clients/endpoints were invented to make the scaffold appear fully integrated.
