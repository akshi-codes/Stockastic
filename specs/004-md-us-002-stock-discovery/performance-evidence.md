# MD-US-002 Performance Evidence

## Status

BLOCKED — SC-001 cannot be accepted from this workspace run because the approved API Gateway, Market Data service, and PostgreSQL catalogue were not running. No synthetic direct-service benchmark was substituted because SC-001 explicitly requires the Gateway path.

## Required workload

Run against the Gateway with at least 1,000 requests distributed across initial, symbol/name search, exchange/market/sector filter, ascending/descending sort, first/middle/last page, empty result, and validation scenarios. Record environment, request mix, sample count, and p95 latency. SC-001 passes only when at least 95% of valid requests complete within 1 second with bounded or empty results.

## Workspace observations

- Gateway listener: unavailable during verification.
- Market Data listener: unavailable during verification.
- PostgreSQL listener: unavailable during verification.
- Result: no valid Gateway workload sample and no p95 value recorded.
