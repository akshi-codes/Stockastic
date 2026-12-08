# Implementation Plan: Market Data Stock-Master Seed and Reconciliation

**Branch**: `002-stock-master-seed-reconciliation` | **Date**: 2026-09-11 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-stock-master-seed-reconciliation/spec.md`

## Summary

Align the Market Data stock-master entity and schema with the approved `MARKET_STOCK`
contract, then add an internal/job-boundary JSON importer for the approved 200-listing
catalog. The current catalog supports Yahoo only: Yahoo NSE provider codes use `.NS`
and Yahoo BSE provider codes use `.BO`; these are provider-specific rules, unsupported
providers are rejected safely, and provider switching is out of scope. The importer
validates the whole document before mutation, validates rows independently, resolves
records by `(provider, exchange, symbol)`, inserts only missing identities, preserves
existing PostgreSQL values, and emits safe summary plus audit evidence. No public import
or administrator endpoint is introduced.

## Technical Context

**Language/Version**: Java 21 LTS

**Primary Dependencies**: Spring Boot 4.0, Spring Data JPA, Jackson, Flyway, PostgreSQL,
Bean Validation, existing Market Data audit services, JUnit/Spring Boot test support

**Storage**: PostgreSQL `market_data` schema; Flyway-managed migrations. The catalog is
an input source only; Redis and the source file are not authoritative stock-master stores.

**Testing**: Maven tests; unit tests for parsing, normalization, identity, and outcomes;
repository/integration tests against PostgreSQL; audit/redaction tests; contract tests
for unchanged public stock search and sector filtering.

**Target Platform**: Market Data Spring service running in supported local, test, and
deployment profiles with PostgreSQL available for persistence verification.

**Project Type**: Java Spring backend service with a job/internal application boundary.

**Performance Goals**: Approved 200-row import completes within 30 seconds, excluding
startup and source transfer; row processing remains bounded and observable.

**Constraints**: Gateway-only public boundary; no public import API; no edits to applied
migrations; no overwrite, delete, deactivate, or reactivation from seed import; safe
logs and audit metadata only; Java 21 across build and runtime; current catalog supports
Yahoo only, with `.NS` for Yahoo/NSE and `.BO` for Yahoo/BSE, while unsupported providers
are rejected safely and provider switching remains out of scope.

**Scale/Scope**: One approved 200-row initial catalog and future additive catalogs;
one Market Data stock-master table, importer orchestration, row outcome summary, and
feature-scoped tests. Quote/history/WebSocket and unrelated service contracts are out
of scope.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- [x] Specification, clarification, plan, and downstream task traceability use the same feature directory.
- [x] Market Data owns the schema, migration, entity, repository, importer, and audit evidence; no cross-service schema writes are planned.
- [x] No public endpoint is added. Existing public reads remain Gateway-routed and unchanged.
- [x] Idempotency and restart safety are handled by canonical identity lookup, insert-or-preserve semantics, stable UUIDs, unique database constraints, and row-isolated retry-safe processing.
- [x] Audit, correlation, redaction, dependency-failure, and safe operational evidence are included in the design.
- [x] Backend implementation and build target Java 21 LTS.

No constitution violations identified; the gate passes before and after design.

## Project Structure

### Documentation (this feature)

```text
specs/002-stock-master-seed-reconciliation/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
└── contracts/
    └── stock-master-import-contract.md
```

### Source Code (repository root)

```text
services/market-data-service/
├── src/main/java/com/stockastic/marketdata/
│   ├── entity/StockMaster.java
│   ├── repository/StockRepository.java
│   ├── importer/
│   ├── importer/model/
│   ├── importer/validation/
│   └── audit/
├── src/main/resources/
│   ├── db/migration/V3__create_market_stock.sql
│   └── stock-catalog/stock-universe-200.json
└── src/test/java/com/stockastic/marketdata/
    ├── importer/
    ├── repository/
    └── integration/
```

**Structure Decision**: Extend the existing Market Data service boundary. Keep parsing,
normalization, validation, and reconciliation in a feature-local importer package;
reuse the existing repository and audit abstractions; keep the public controller and
read DTOs unchanged. Use a new V3 migration for the complete stock-master table.

## Complexity Tracking

No violations or exceptional complexity require justification.
