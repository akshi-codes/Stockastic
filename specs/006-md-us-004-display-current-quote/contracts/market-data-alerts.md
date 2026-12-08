# Market Data Alert Contract

## Purpose and ownership

This contract defines the bounded metrics and required production alert conditions for MD-US-004. The Market Data service emits the metrics and owns their names, fixed-label vocabulary, and retention expectation. Production alert-rule wiring, notification routing, dashboards, and deployment-specific evaluator syntax are owned by the deployment platform.

Alert owner: **Market Data Operations**.

Metrics and alerts MUST NOT use stock symbol, stock ID, public listing code, correlation ID, internal provider code, provider payload, URL, or exception text as a metric or alert label.

## Required metrics

The implementation MUST emit the following metric names. Labels are restricted to the listed fixed-enum values.

| Metric | Type | Required fixed labels | Purpose |
|---|---|---|---|
| `stockastic_market_quote_provider_requests_total` | counter | `outcome`, `reason`, `attempt` | Counts bounded provider attempts. |
| `stockastic_market_quote_provider_latency_seconds` | timer/histogram | `outcome` | Measures provider-call latency. |
| `stockastic_market_quote_refresh_total` | counter | `outcome`, `reason`, `freshness` | Counts shared refresh outcomes. |
| `stockastic_market_quote_cache_operations_total` | counter | `outcome`, `freshness` | Counts cache hit, miss, stale, invalid, and failure outcomes. |
| `stockastic_market_quote_retry_total` | counter | `reason`, `attempt` | Counts transient retry decisions. |
| `stockastic_market_quote_circuit_state` | gauge | `state` | Reports `closed`, `open`, or `half_open`. |
| `stockastic_market_quote_redis_coordination_failures_total` | counter | `reason` | Counts Redis flight, permit, and ownership failures. |
| `stockastic_market_quote_unavailable_total` | counter | `reason`, `freshness` | Counts unavailable and safe-degraded outcomes. |

Allowed label values are finite application enums. The implementation MUST document any added enum value and MUST NOT create a label from request or provider data. Metrics are retained for 30 days.

## Required alert rules

The deployment alert evaluator MUST implement these logical conditions. The exact syntax is deployment-specific.

| Alert name | Condition | Severity | Recovery |
|---|---|---|---|
| `MarketDataProviderFailureRateHigh` | Provider failures divided by all provider attempts is greater than 20% continuously for 5 minutes, using `stockastic_market_quote_provider_requests_total` and excluding non-failure outcomes. | Warning | Recover when the ratio is at or below 20% continuously for 5 minutes. |
| `MarketDataCircuitOpenTooLong` | `stockastic_market_quote_circuit_state{state="open"}` remains active for more than 1 minute. | Critical | Recover when the shared circuit returns to `closed` or an approved half-open probe completes successfully. |
| `MarketDataRedisCoordinationFailures` | `stockastic_market_quote_redis_coordination_failures_total` has a non-zero failure rate continuously for 5 minutes. | Critical | Recover when the coordination-failure rate is zero continuously for 5 minutes and Redis ownership/permit operations succeed. |

Alert evaluation MUST preserve the fixed-label restriction above. Alert annotations may contain aggregate service, environment, and metric information, but must not include symbol, stock ID, correlation ID, provider payload, credentials, or raw exception details.

## Verification evidence

MD-US-004 verification MUST prove that each alert maps to an emitted metric, that metric retention is configured for 30 days, and that no high-cardinality or sensitive label is emitted. Alert notification delivery itself is outside this story and remains deployment-owned.
