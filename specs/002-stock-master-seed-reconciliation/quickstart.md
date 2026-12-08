# Quickstart: Stock-Master Seed and Reconciliation

## Prerequisites

- Java 21 and Maven wrapper available.
- PostgreSQL configured for the Market Data service and the `market_data` schema.
- Approved catalog present at `services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json`.

## Validate the source catalog

Confirm the JSON parses, contains `stocks`, and has 200 rows split evenly between NSE
and BSE. Verify provider codes use `YAHOO:NSE:*.NS` or `YAHOO:BSE:*.BO`, with BSE codes
treated as strings.

## Run feature tests

```powershell
cd services/market-data-service
$env:SPRING_PROFILES_ACTIVE="database"
$env:DB_URL="jdbc:postgresql://localhost:5432/stockastic"
$env:DB_USERNAME="admin"
$env:DB_PASSWORD="<local-only-password>"
$env:OWNED_SCHEMA="market_data"
$env:FLYWAY_ENABLED="true"
$env:STOCK_IMPORT_ENABLED="true"
.\mvnw.cmd -B "-Dpostgres.integration-tests=true" test
```

The feature tests must cover clean import, repeat import, administrator-change
preservation, omission safety, mixed-validity input, duplicate input, malformed source,
database failure, safe evidence, and unchanged sector search.

Verified on 2026-09-15 against PostgreSQL 17.11 with Flyway migrations V1 through V3:
`Tests run: 49, Failures: 0, Errors: 0, Skipped: 0`. The run included the 200-row
startup import, Yahoo NSE/BSE validation and identity resolution, repeat/preservation
and leading-zero checks, malformed/unreadable evidence, audit/redaction, migration
constraints, and sector-search regression.

## Internal import invocation

The importer is an internal/job-boundary operation, not an HTTP controller or API
Gateway route. With PostgreSQL running and the database profile configured, opt in for
one startup run:

```powershell
$env:SPRING_PROFILES_ACTIVE="database"
$env:STOCK_IMPORT_ENABLED="true"
$env:STOCK_IMPORT_SOURCE="classpath:stock-catalog/stock-universe-200.json"
.\mvnw.cmd spring-boot:run
```

The runner is disabled by default and executes once at startup. The source document is
validated before mutation; valid rows use insert-or-preserve semantics. Each row-processing
operation runs on a bounded single-worker executor and is cancelled with interruption
when `stockastic.importer.processing.row-timeout-seconds` expires. The import records a
retryable dependency failure and stops, while rows whose transactions already committed
remain committed. Java interruption is cooperative: a database driver or call that
ignores interruption cannot be forcibly terminated by the JVM, so database-side
statement timeouts/cancellation remain necessary for a hard stop. Re-running after a
partial or dependency-failed run is safe. Existing values are preserved, and source
omissions never delete, deactivate, or reactivate a stock.

## End-to-end evidence

1. Start PostgreSQL and the Market Data service with the database profile.
2. Run the internal importer using the approved source.
3. Verify Flyway applies V1, V2, and the new stock-master migration.
4. Query PostgreSQL directly for test evidence: 200 rows, 100 NSE, 100 BSE, unique
   provider codes/identities, non-null sector, stable UUIDs, and timestamps.
5. Repeat the importer and verify no row values, UUIDs, or timestamps change.
6. Modify one test row as an administrator, rerun, and verify the row is preserved with
   an `EXISTING_RECORD_PRESERVED` outcome.
7. Inspect structured logs and `market_data.audit_log` for `stock.imported`, correlation
   context, counts, retryability, and redacted safe reasons.
8. Call the existing `/api/v1/market/stocks` search contract with `sector` and verify
   matching listings remain available.

The completion log and `market_data.audit_log` event are the operational evidence for a
run. They include safe counts, outcome, correlation/run ID, catalog version/fingerprint,
reason codes, and retryability; they exclude raw rows, source payloads, secrets, tokens,
passwords, and provider responses. Remove the opt-in flag after a run with
`Remove-Item Env:STOCK_IMPORT_ENABLED`.

See [data-model.md](./data-model.md) and
[contracts/stock-master-import-contract.md](./contracts/stock-master-import-contract.md)
for the field and outcome contract.
