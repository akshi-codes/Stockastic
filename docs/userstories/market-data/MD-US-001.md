# MD-US-001 - Seed and reconcile the provider-backed stock master

## User Story

As a Market Data service owner,
I want the platform to seed and reconcile the provider-backed stock master,
so that public market reads have one canonical instrument source without introducing admin commands prematurely.

## Scope

Repository: `stockastic`
Module: Market Data Service
Frontend: No frontend implementation. Public market-read consumers continue to use the Gateway contracts after the stock master is available.
Backend: Provider adapter/catalog import, normalization, deterministic upsert and reconciliation behavior in `services/market-data-service`.
Database: Market Data-owned PostgreSQL schema `market_data`, including the durable `stock_master` table and the existing Market Data audit history.
External Source: One approved JSON stock catalog is the initial seed source for this story. A licensed/configured market-data provider may be used separately for quotes and other market data.

## Functional Flow

1. The Market Data Service loads the approved JSON stock catalog as the initial stock universe.
2. The importer validates and normalizes the required stock-master fields: symbol, name, exchange, market, sector, currency, provider ID and active status.
3. The service deterministically upserts normalized records into the Market-owned `market_data.stock_master` source of truth. Repeated imports do not create duplicates.
4. Provider omissions do not silently delete referenced stocks. Any deactivation or deletion behavior must follow an explicitly approved stock-master contract; this story does not introduce admin commands.
5. The service records import time, source and row-level failures in safe structured operational evidence and emits the approved Market Data audit event for the import operation without persisting raw provider payloads or secrets.

## API Contract

### Endpoint

No public HTTP endpoint is introduced by this story. Stock-master ingestion is a Market Data provider-adapter/import-job boundary. Browser traffic remains Gateway-only under `/api/v1`.

The existing public read contracts that depend on the stock master remain:

- `GET /api/v1/market/indices`
- `GET /api/v1/market/overview`
- `GET /api/v1/market/stocks`
- `GET /api/v1/market/stocks/{symbol}`
- `GET /api/v1/market/quotes/{symbol}`
- `GET /api/v1/market/history/{symbol}`
- `GET /api/v1/market/indicators/{symbol}`
- `GET /api/v1/market/top-gainers`
- `GET /api/v1/market/top-losers`

### Request

Not applicable. The canonical provider-input schema and import trigger are to be defined by `MD-SPEC-001` and the approved provider decision; this story does not invent a new public import payload.

### Success Response

Not applicable as an HTTP response. A successful import means that normalized records are durably upserted into `market_data.stock_master`, repeated imports remain duplicate-free, and the import run is observable with its source and completion outcome.

### Error Response

Any future HTTP/internal request boundary must use the repository's common safe error envelope:

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "status": 503,
  "code": "PROVIDER_UNAVAILABLE",
  "message": "The market-data provider is temporarily unavailable.",
  "fieldErrors": [],
  "correlationId": "correlation-id",
  "retryable": true,
  "details": {}
}
```

Import/job failures must preserve the same stable code, safe message, correlation and retryability concepts. Raw provider responses, API keys and other secrets must not be returned or logged.

### Error Cases

- `400 Bad Request`: A provider record or catalog row fails the approved validation/normalization rules; the invalid row is reported and is not upserted.
- `401 Unauthorized`: An internal invocation lacks valid service authentication, if an internal invocation boundary is exposed.
- `403 Forbidden`: An internal caller is not an approved service identity, if an internal invocation boundary is exposed.
- `404 Not Found`: Not applicable to the import job. Public stock-read behavior remains governed by the existing Market Data contract.
- `409 Conflict`: Not expected for a repeat import; deterministic upsert must make a repeat safe. A conflicting identity or incompatible replay must be surfaced rather than creating a duplicate.
- `503 Service Unavailable`: Provider, database or required persistence configuration is unavailable; the outcome is retryable where safe and must not trigger destructive reconciliation.

## Database Changes

- Migration: Add the versioned `market_data.stock_master` migration required by the approved Market Data schema. The current V1 migration creates only the schema, so this story must align the migration with the stock-master contract and the existing `StockMaster` entity.
- Tables: `market_data.stock_master` containing the normalized symbol, name/display name, exchange, market, sector, currency, provider ID and active-status data, plus the service-owned identifier required by the schema.
- Indexes: Add the approved uniqueness/index strategy needed for deterministic upsert, duplicate prevention and stock-read/search access. The exact identity key must come from the approved stock-master schema/provider decision.
- Seed data: Use only the approved JSON stock catalog and deterministic test fixtures. Do not add unapproved production seed records.

The approved JSON catalog is the initial source for the stock universe. PostgreSQL becomes the Market Data service's durable runtime source of truth after import. Later administrator changes must be made in PostgreSQL and must not be overwritten by re-importing the initial seed catalog. Redis is not required for this stock-master import and must not replace the `market_data` schema.

## Security

- Token or session type: No browser session for the import job. Provider credentials use externalized configuration. Any internal invocation uses the authenticated service-token boundary defined by `internal-service-auth-v1`.
- Required permissions: Provider import is restricted to the Market Data service/job context. No public import or admin command is added in this story.
- Ownership rules: Market Data is the sole owner and writer of stock-master records. Other services must consume approved contracts and must not access the Market Data database or Redis directly.

### Authentication and Authorization

- Access classification: Internal service/job; not a public user endpoint.
- Authentication behavior: Public market reads remain public only where the approved Market Data contract marks them public. Internal routes, if introduced later, must require the approved signed internal service identity; the API Gateway remains the only public HTTP/WebSocket entry point.
- Authorization behavior: Only the Market Data service/job may run this import. The future `/api/v1/admin/market/stocks/**` command surface remains reserved, administrator-authorized through Identity, audited, and deferred.
- Unauthorized behavior: Reject unauthenticated internal calls with `401` and do not execute the import.
- Forbidden behavior: Reject callers outside the approved service identity with `403` and do not execute the import.

## Acceptance Criteria

- [ ] The approved JSON stock catalog normalizes symbol, name, exchange, market, sector, currency, provider ID and active status into the Market-owned stock master.
- [ ] Repeated imports upsert deterministically without duplicates; provider omissions do not silently delete referenced stocks.
- [ ] Import time, source and row-level failures are observable, safe to diagnose, and stock data is written only to the `market_data` schema.
- [ ] Import audit evidence uses the Market Data audit contract, including actor/source, action, target or batch context, outcome, timestamp and correlation context, without raw provider payloads or secrets.

## Tests

- Unit tests: Provider-field validation and normalization; deterministic identity/upsert behavior; duplicate input handling; omission handling; invalid-row isolation; safe error classification.
- Integration tests: Versioned `market_data.stock_master` migration, constraints/indexes, repeated imports, concurrent/restarted import behavior, PostgreSQL-only ownership, and provider/database failure recovery.
- Contract tests: Approved catalog/provider adapter mapping; import summary and row-failure evidence; audit event schema/redaction; Gateway-only public read routing and existing Market Data read compatibility.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

- `MD-SPEC-001` defines the complete Market Data feature package and the provider adapter/input contract before implementation.
- The JSON stock catalog must be approved and versioned outside the application repository; the repository does not invent or silently expand the stock universe.
- Provider omissions are non-destructive by default. This story does not infer deactivate/delete semantics from an omission.
- No import cadence or public command endpoint is assumed. The existing `PRICE_REFRESH_CRON` setting is for the documented price-refresh flow and is not repurposed here.

### Dependencies

- `MD-SPEC-001`, the approved JSON stock catalog, and the approved Market Data flow.
- `PLAT-005` and `PLAT-006` from the repository backlog for the required persistence/integration and shared API/error conventions.
- Licensed provider decision and provider catalog/adapter contract.
- PostgreSQL with the `market_data` schema and Flyway enabled for database-backed execution.
- Market Data audit event and redaction contracts.

### Environment Configuration

- Variable or setting: `MARKET_DATA_STOCK_CATALOG_PATH`, plus `MARKET_DATA_PROVIDER_ENABLED`, `MARKET_DATA_PROVIDER_BASE_URL`, and `MARKET_DATA_PROVIDER_API_KEY` when a separate market-data provider is enabled.
- Required value/source: `MARKET_DATA_STOCK_CATALOG_PATH` points to the approved JSON seed catalog. Provider integration is disabled by default; when enabled, its base URL and API key come from local ignored configuration or an approved secret provider.
- Local development behavior: The `local` profile runs without PostgreSQL, Hibernate JPA and Flyway. Database-backed import verification requires the database profile, PostgreSQL and `FLYWAY_ENABLED=true`.
- Secret handling: Never commit or log `MARKET_DATA_PROVIDER_API_KEY`, raw provider payloads containing credentials, or other secrets. Structured logging must retain only safe metadata such as source, job name, attempt and batch size.

## Out of Scope

- Public or administrator stock-master create/edit/activate/deactivate/delete/import endpoints.
- The reserved `/api/v1/admin/market/stocks/**` command surface; it remains deferred.
- Stock quotes, price history, technical indicators, rankings, scanner results, WebSocket delivery and five-minute candle/outbox processing.
- Watchlists, orders, alerts, holdings, wallet records, personalized recommendations and AI-generated advice.
- Provider selection/licensing, provider-specific payload design, or an unapproved import SLA. The JSON stock catalog itself is in scope as the initial stock-universe input.

## Implementation Notes

- The service is currently a scaffold: `StockController` exposes a simple create/read path and `V1__initialize_market_data_schema.sql` creates only the schema. The JSON seed import implementation and stock-master migration must be added without treating the scaffold endpoint as the catalog contract.
- Use the existing Market Data audit action `stock.imported` and the repository audit redaction rules. Preserve correlation, request/job attempt and retry context while excluding raw provider data and secrets.
- Follow the approved ownership boundary: PostgreSQL is durable Market Data truth; public reads go through the API Gateway; cache/recovery behavior must not create an unbounded provider request burst.

## Repository References

- `docs/planning/backlog.md` — MD-US-001 and MD-SPEC-001
- `contracts/services/market-data-service.md` — approved Market Data ownership and service contract
- `contracts/consolidated-api-contracts-v1.md` — v1 public Market Data routes and common API conventions
- `contracts/services/api-gateway.md` — Gateway-only public boundary and deferred admin route
- `contracts/platform/audit-event-v1.md` and `contracts/platform/audit-redaction-policy-v1.md` — audit and redaction rules
- `services/market-data-service/README.md` — scaffold limitations and provider configuration
