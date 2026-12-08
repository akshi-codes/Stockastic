# Internal Stock-Master Import Contract

Status: Planned for feature `002-stock-master-seed-reconciliation`
Owner: Market Data Service
Visibility: Internal job/application boundary only; no Gateway route

## Input source

Default approved source:
`services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json`

The document must contain an array-valued `stocks` member. The initial source must have
exactly 200 rows: 100 NSE and 100 BSE. Future approved sources may declare another size,
but all rows still require validation.

## Normalized row shape

```json
{
  "provider": "yahoo",
  "providerInstrumentCode": "YAHOO:NSE:RELIANCE.NS",
  "symbol": "RELIANCE",
  "name": "RELIANCE INDUSTRIES LIMITED",
  "exchange": "NSE",
  "market": "INDIA",
  "sector": "Energy",
  "currency": "INR",
  "instrumentType": "EQUITY",
  "status": "ACTIVE"
}
```

Yahoo NSE codes use `.NS`; Yahoo BSE codes use `.BO`. BSE symbols and provider listing
codes are strings, preserving leading zeroes.

## Row outcomes

`INSERTED`, `UNCHANGED`, `EXISTING_RECORD_PRESERVED`, `REJECTED_VALIDATION`,
`REJECTED_DUPLICATE`, and `REJECTED_PERSISTENCE` are the minimum outcomes. A preserved
existing record is successful overall and contributes to `successfulRows`; its field
difference is represented in a preservation/conflict subcount. True identity conflicts
that prevent acceptance are rejected.

## Run evidence

The run summary and `stock.imported` audit event include source, version/fingerprint when
available, timestamps, total/success/rejected counts, outcome, correlation/run context,
actor type (`JOB` or `SYSTEM`), retryability, and safe reason summaries. Row evidence
may include row number, provider code, normalized identity, reason code, bounded message,
and retryability. Raw payloads and secrets are prohibited.

## Failure behavior

Malformed structure fails before writes. Invalid and duplicate rows do not prevent valid
rows from processing. Persistence/configuration dependency failures are safe retryable
failures; processing stops when progress cannot be guaranteed, and omission is never a
delete/deactivate instruction. Repeating the source converges without duplicate records.

