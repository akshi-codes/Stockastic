# Shared UX State Contract

## Required outcomes

Every applicable screen and request documents the following outcomes:

| Outcome | Requirement quality rule |
|---|---|
| Loading | Identify the affected region without presenting pending values as current. |
| Success | Present returned data, freshness/timestamp where relevant, and a next action. |
| Empty | Explain that no records were returned and provide an appropriate next action; do not present an error treatment. |
| Validation | Associate specific field guidance, support focus to the first invalid field, and prevent invalid mutation submission. |
| Denied | Explain permission/KYC restriction without exposing protected data and provide the permitted next step. |
| Unavailable | Label temporary service/provider or stale-data limitation, preserve safe known content where applicable, and offer retry. |
| Failure | Provide a safe human-readable message, recovery/support path, and redacted diagnostics. |

## Data meaning rules

Zero, unavailable, delayed, stale, and not-yet-loaded values must remain visually and
textually distinguishable for market, wallet, holdings, and performance data. Charts,
tables, and live-price channels must provide equivalent text meaning when visual data is
missing or unavailable.

## Mutation safety

Financial, destructive, or irreversible actions require review/confirmation, identify
the material effect, prevent duplicate submission while pending, and surface the
authoritative service result. Session recovery must not silently repeat a non-idempotent
mutation.

## Accessibility and responsive contract

Core flows require keyboard operation, logical focus, visible non-color focus, semantic
structure, accessible names, associated errors/instructions, WCAG 2.1 AA contrast,
meaningful async status communication, zoom/reflow support, reduced-motion respect, and
text alternatives for charts/live data. Layouts must remain usable at 320 CSS pixels and
200% zoom without normal-region horizontal scrolling.
