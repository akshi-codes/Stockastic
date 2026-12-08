# Data Model: MD-US-004 Current Quote

## Canonical Stock Record (existing durable entity)

| Field | Source / rule |
|---|---|
| `stockId` | Existing `market_data.stock_master.stock_id`; cache-key identity. |
| `providerInstrumentCode` | Internal `YAHOO:<exchange>:<listing code>` identity; never exposed to the browser. |
| `listingCode` | Derived uppercase public route/response identity, such as `RELIANCE.NS` or `500228.BO`; maps uniquely to the internal provider code. |
| `symbol`, `name`, `currency` | Existing canonical record; public response derives identity/name/currency from this record. |
| `status`, support eligibility | Public quote eligibility requires `status = ACTIVE`, exchange `NSE` or `BSE`, and an exact public-listing/internal-provider-code mapping; otherwise `STOCK_NOT_FOUND`. |

Relationship: one canonical stock record maps to at most one current Redis cache entry and at most one active refresh flight. It is read-only for this feature.

## Normalized Quote Snapshot (transient/cache/public read model)

| Field | Validation / source |
|---|---|
| `stockId`, `symbol`, `name`, `currency` | Canonical stock record only; public `symbol` is the derived listing code, not the internal provider code. |
| `lastPrice` | Nullable positive decimal; Yahoo regular market price then latest finite chart close; two decimals using `HALF_UP`; never zero-substituted. |
| `changeAmount`, `changePercent` | Signed two-decimal values using `HALF_UP`, calculated from `lastPrice` and non-zero `previousClose`; otherwise null. |
| `open`, `high`, `low`, `previousClose`, `volume` | Nullable finite provider values; present OHLC/previous close are positive two-decimal values using `HALF_UP`; volume is a non-negative whole number; no invented number. |
| `marketStatus` | Validated normalized provider status or contract-approved unavailable representation. |
| `providerTimestampUtc` | Required for a priced snapshot as a valid UTC instant parsed from the provider epoch; provider instant only, never request/cache-write time. |
| `freshness` | `LIVE`, `DELAYED`, `STALE`, or `UNAVAILABLE`; calculated at response completion from provider age, configured policy, and outcome, never cache-write time. |

State transitions: missing cache → refresh flight → valid cached `LIVE`/`DELAYED`; valid expired entry plus failed refresh → returned `STALE`; structurally valid, identity-matched no-price result → `UNAVAILABLE` and not a priced cache entry (provider timestamp may be absent); malformed data, identity mismatch, or invalid supplied field → safe `502`; dependency/coordination failure with no usable snapshot → safe retryable `503`.

## Cache Entry (Redis, rebuildable)

Key: `quote:latest:{stock_id}`. Value is the normalized snapshot plus cache-write/expiry metadata required to classify its age. The snapshot is fresh for the default first 60 seconds but retained for the default 15-minute stale-fallback window; it is written only after complete provider validation, has no durable database equivalent, and must not contain credentials/raw payload. On read, its stock ID, public listing code, internal provider code, and currency must match the currently resolved eligible stock-master record. An entry that fails identity or current validation is a cache miss, removed best-effort, and cannot be returned as stale. `cache/` owns Redis reads/writes, serialization, keys, and TTL mechanics; the quote service owns freshness and fallback decisions.

## Provider Circuit (Redis, rebuildable)

One provider-wide circuit is shared across Market Data instances. Five transient failures open it for the configured 30-second default duration. While open, provider refreshes fail fast without a provider call. On expiry, one distributed half-open probe is permitted: a successful probe closes and resets the circuit; a failed probe reopens it for the configured duration.

## Refresh Flight and Permit Lifecycle (Redis, rebuildable)

A cancelled caller detaches without cancelling shared work for other callers. The leader verifies Redis ownership before each provider attempt; loss of ownership or Redis availability aborts work with retryable `503`, and waiters do not take over. Graceful shutdown cancels active provider work and releases owned flight and global-permit state in `finally`. After a crash or restart, their bounded Redis leases expire; stranded waiters receive retryable `503`, and a later request may create a new flight only after the lost lease expires.

## Refresh Flight and Provider Protection Policy (Redis coordination state)

The per-stock flight has owner/token, bounded lease and caller join deadline. The first caller owns the flight; all other callers join it and receive the same completed result. When the configured refresh hard timeout is reached, every waiter receives retryable `QUOTE_REFRESH_TIMEOUT` and no waiter may start another flight. Global policy state holds default two-per-second/four-concurrent permits and circuit-window state (opening after five failures for 30 seconds), all with expiry and atomic acquisition/release. Neither becomes business truth; unavailable coordination fails safely and is rebuilt operationally. `QuoteRefreshCoordinator` belongs under `service/` because it governs quote refresh work, while it delegates any Redis primitives to the cache boundary.
