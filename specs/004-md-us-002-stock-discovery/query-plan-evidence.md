# MD-US-002 Query-Plan and Index Evidence

## Status

BLOCKED — PostgreSQL was not running during verification, so `EXPLAIN (ANALYZE, BUFFERS)` could not be collected against the representative catalogue. No speculative migration was added.

## Query shape reviewed

The implementation uses a bounded Spring Data JPA `PageRequest` over `market_data.stock_master`, with an active predicate, optional case-insensitive symbol/name search, exact exchange/market/sector filters, an allow-listed primary sort, and ascending `stock_id` tie-breaking.

## Static schema review

The existing migration defines the primary key on `stock_id` and the provider-code uniqueness constraint. No feature-specific migration was added because the required query-plan evidence is unavailable. Once PostgreSQL is available, capture plans for the initial catalogue, normalized symbol/name search, combined filters, each approved sort direction, and a middle/last page before deciding whether an owner-local index migration is justified.
