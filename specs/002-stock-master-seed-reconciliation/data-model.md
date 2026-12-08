# Data Model: Market Data Stock-Master Seed and Reconciliation

## Durable entity: `market_data.stock_master`

| Field | Type/constraint | Meaning |
|---|---|---|
| `stock_id` | UUID, primary key, non-null | Stable service-owned identifier |
| `provider_instrument_code` | bounded string, non-null, unique | Canonical provider namespace/exchange/listing code |
| `symbol` | bounded string, non-null | Exchange listing symbol; BSE numeric values remain strings |
| `name` | bounded string, non-null | Display/business name; replaces scaffold `displayName` |
| `exchange` | approved enum/string, non-null | `NSE` or `BSE` for initial catalog |
| `market` | approved enum/string, non-null | `INDIA` for initial catalog |
| `sector` | bounded string, non-null | Searchable classification |
| `currency` | approved enum/string, non-null | `INR` for initial catalog |
| `instrument_type` | approved enum/string, non-null | `EQUITY` for initial catalog |
| `status` | approved enum/string, non-null | `ACTIVE` initially; import never reactivates |
| `created_at` | timestamptz, non-null | Creation timestamp, immutable on re-import |
| `updated_at` | timestamptz, non-null | Last authorized record update; unchanged by no-op/preserve |

Required database constraints include non-null checks, unique
`provider_instrument_code`, and a unique composite identity over provider namespace,
exchange, and symbol. Because the ERD does not have a separate provider column, the
provider namespace is retained in `provider_instrument_code`; the importer still
normalizes and validates `provider` before persistence.

## Logical entity: catalog row

One source-positioned candidate with the ten catalog fields from FR-003. It receives
normalization, validation, and one deterministic row outcome. Raw input is not retained
in logs, audit metadata, or durable application data.

## Logical entity: import run

An in-memory run context containing source identifier, catalog version/fingerprint,
correlation/run ID, start/completion timestamps, total/success/rejected counts,
inserted/unchanged/preserved/conflict subcounts, outcome, retryability, and safe reason
summary. The run is represented operationally and through the existing append-only audit
record; no new durable business table is required by this feature.

## Identity and transitions

1. Normalize provider, code, symbol, and classification fields.
2. Reject invalid rows before repository mutation.
3. Reject later duplicate input identities in file order.
4. Insert a missing valid identity with a new UUID.
5. Mark an identical existing identity unchanged/no-op.
6. Preserve a differing existing identity as `existing-record-preserved`; do not update.
7. Never transition an existing row due to source omission or seed status.

