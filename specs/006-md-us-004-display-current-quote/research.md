# Research: MD-US-004 Current Quote

## Decision: Make the clarified feature specification the endpoint field authority

**Rationale**: The approved service contract provides the v1 quote minimum, while the clarified MD-US-004 specification explicitly resolves the public schema for this story: use `name` in place of the legacy public `exchange` and use `lastPrice`, `changeAmount`, `high`, `low`, and `providerTimestampUtc`. This preserves one unambiguous payload and avoids frontend aliases.

**Alternatives considered**: Retaining the user-story example field names, or returning both versions. Rejected because the spec clarification is higher authority for this feature and duplicate names invite divergent UI behavior.

## Decision: Resolve the public listing code before cache/provider work

**Rationale**: The browser uses the canonical Yahoo listing code (`RELIANCE.NS` or `500228.BO`), while `StockMaster.providerInstrumentCode` remains the internal namespaced provider identity. Market Data derives the public listing code for discovery, resolves it back to the active/supported canonical record before all cache/provider work, and therefore prevents arbitrary provider/cache keys while keeping the cache key `quote:latest:{stock_id}` stable.

**Alternatives considered**: Exposing the full namespaced provider code, keying cache/provider calls directly from arbitrary client input, or querying by display symbol. Rejected because provider-routing metadata does not belong in the browser, the same readable symbol can be listed on different exchanges, and client input cannot determine a database identity without canonical resolution.

## Decision: Use Redis for both rebuildable quote cache and distributed bounded coordination

**Rationale**: Redis cache/coordination is explicitly approved for Market Data. A Redis-backed flight plus shared global permit coordinates across service instances, unlike JVM locks or Caffeine alone. On Redis loss, fail safely rather than allowing every instance to refresh.

**Alternatives considered**: In-process locks/Caffeine, database locks, or uncoordinated refresh. These either do not coordinate instances, misuse durable storage, or violate stampede protection.

## Decision: Keep growing cache storage concerns in `cache/` and quote refresh coordination in `service/`

**Rationale**: `cache/` is the dedicated boundary for Redis snapshot storage, serialization, cache keys, and TTL mechanics, which are expected to grow with later Market Data cache responsibilities. A `QuoteRefreshCoordinator` remains alongside the quote service because single-flight joins and global provider permits govern the quote refresh workflow rather than the cached value itself.

**Alternatives considered**: A separate `coordination/` package now, or placing raw Redis cache operations in `QuoteServiceImpl`. Rejected because a one-feature coordination package is premature and raw cache mechanics would blur service business decisions with Redis access.

## Decision: Extend `MarketDataProperties`; use a flat `provider/` package

**Rationale**: Existing `MarketDataProperties` is the service configuration binding point, so quote TTL/freshness/timeout/retry/permit/circuit settings belong in a narrowly named nested quote section there. One Yahoo implementation does not justify `provider/yahoo/`; `MarketQuoteProvider` and `YahooChartQuoteProvider` remain directly under `provider/` until a second provider needs vendor separation.

**Alternatives considered**: A separate `QuoteProviderProperties` class or nested vendor directory. Rejected to avoid parallel configuration ownership and premature package nesting.

## Decision: Keep the provider behind a Yahoo Chart adapter with defensive validation

**Rationale**: The story selects Yahoo Chart API and requires replaceability. The adapter can isolate URL construction, HTTP timeout, `Retry-After`, decoding, provider field constants, and malformed-response classification. The service retains business decisions—canonical identity, cache/fallback, freshness, change calculation, and error mapping.

**Alternatives considered**: Controller HTTP calls or binding raw Yahoo DTOs to public output. Rejected because it violates layered architecture and leaks provider shape into the public contract.

## Decision: Apply a shared provider policy only after same-symbol coalescing

**Rationale**: One flight represents a same-stock demand burst, so only the flight leader consumes a global rate/concurrency permit. All callers receive one shared bounded outcome. The policy has timeout, transient-only retries, capped exponential jitter, `Retry-After`, and circuit-open fail-fast behavior.

**Alternatives considered**: Per-user limits or permits before coalescing. Rejected because they do not protect a shared provider uniformly and waste capacity on duplicate work.

## Decision: Preserve stale and unavailable as successful, distinct representations

**Rationale**: A valid stale cached price is still valuable if visibly labelled `STALE` with the original provider time. A reachable valid provider response with no usable price is `UNAVAILABLE`, with null numerics. Dependency absence without usable cache is a retryable `503`; malformed provider content is `502`.

**Alternatives considered**: Returning zero, converting all degraded outcomes to 503, or treating stale as delayed. Rejected by the specification and UX safety contract.

## Decision: Retain a snapshot beyond its fresh-cache period for bounded stale fallback

**Rationale**: A 60-second fresh-cache period alone cannot supply a 15-minute stale fallback. The snapshot therefore remains in Redis for up to 15 minutes while freshness is classified by provider age: LIVE through 60 seconds, DELAYED through five minutes, and STALE only from five through 15 minutes after a refresh failure.

**Alternatives considered**: Physically expiring the entry after 60 seconds, or returning stale data indefinitely. Rejected because the first makes the required fallback impossible and the second risks presenting unboundedly old market data.

## Decision: Use documented Stockastic defaults, not asserted Yahoo quotas

**Rationale**: The initial policy is 3-second provider timeout, one transient retry, two requests/second, four concurrent requests, and a five-failure/30-second circuit, with the freshness/retention thresholds above. These are deployment-configurable operational controls informed by runtime evidence; Yahoo remains an unofficial best-effort source with no claimed quota, SLA, or stable-version guarantee. Organizational permission to use its data is a release prerequisite; Market Data operations owns incidents and escalation to an approved replacement-provider decision.

**Alternatives considered**: Leaving every value undefined, or presenting defaults as Yahoo limits. Rejected because bounded acceptance evidence needs a starting policy and Yahoo does not publish a contractual quota for this use.

## Decision: Use one local detail-screen request lifecycle and no stream/polling

**Rationale**: This story supplies an initial snapshot only. A local `useEffect` keyed by route symbol supports cancellation/obsolete-result protection and manual retry without global state or automatic background traffic.

**Alternatives considered**: Redux quote cache, periodic refetch, or `createDisplayStream`. Rejected as out of scope and potentially misleading as live data.
