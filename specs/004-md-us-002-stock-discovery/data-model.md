# Data Model: MD-US-002 — Active Stock Discovery

## Active Stock

Represents a supported record from the Market Data-owned stock master that is eligible for default discovery.

| Field | Meaning | Rule | Public in result |
|---|---|---|---|
| `stockId` | Stable stock identity | Required and unique within Market Data | Yes |
| `symbol` | Trading symbol | Required; approved catalog value | Yes |
| `name` | Display name | Required; approved catalog value | Yes |
| `exchange` | Supported exchange | Allow-listed catalog value such as `NSE` or `BSE` | Yes |
| `market` | Market classification | Allow-listed catalog value such as `INDIA` | Yes |
| `sector` | Sector classification | Exact/approved normalized catalog value | Yes |
| `currency` | Display currency | Catalog value, such as `INR` | Yes |
| `instrumentType` | Instrument category | Supported equity value for initial catalogue | Yes |
| `status` | Lifecycle availability | Discovery predicate requires `ACTIVE` | Yes |
| `providerInstrumentCode` | Provider identity | Internal field; not a discovery response field | No |
| `createdAt`, `updatedAt` | Lifecycle timestamps | Existing stock-master fields | No |

The durable representation is the existing `market_data.stock_master` table owned by Market Data. MD-US-002 does not create or mutate stock records.

## Discovery Query

An immutable request model containing:

| Field | Meaning | Validation/normalization |
|---|---|---|
| `q` | Optional symbol/name search | Trim whitespace; blank becomes absent; safe case normalization; bounded input |
| `exchange` | Optional exchange filter | Must be an approved catalogue value |
| `market` | Optional market filter | Must be an approved catalogue value |
| `sector` | Optional sector filter | Must be an approved catalogue value/normal form |
| `sort` | Optional field and direction | Must map to the approved allow-list; no raw expression |
| `page` | 1-based page number | Positive; default from shared contract |
| `pageSize` | Requested result bound | Positive and no greater than shared configured maximum |

`marketCap`, `priceRange`, status override, provider identity, and arbitrary filter/sort fields are not part of this model.

## Paginated Discovery Result

Contains the ordered bounded collection of `Active Stock` response items and:

| Field | Rule |
|---|---|
| `number` | Requested 1-based page number |
| `pageSize` | Effective contract-approved page size |
| `totalItems` | Count after active predicate, search, and approved filters |
| `totalPages` | Derived from total items and effective page size; zero for zero results where the approved envelope requires it |
| `hasNext` | True only when a later page exists |
| `hasPrevious` | True only when an earlier page exists |

No-match and valid out-of-range pages are successful results with an empty item collection and truthful metadata.

## Discovery Request State

Screen-local presentation state:

`not-yet-loaded` → `loading` → one of `success`, `empty`, `validation`, `denied`, `unavailable`, or `failure`.

Changing `q`, an approved filter, or sort resets `page` to the first page before the next request. A page change retains current query/filter/sort values. State is not persisted in Redux or local storage.

## Relationships and invariants

- One `Active Stock` is sourced from one Market Data stock-master record.
- One `Discovery Query` produces one `Paginated Discovery Result`.
- `Discovery Request State` describes the current query/result interaction and has no durable relationship to business data.
- No cross-service foreign key or write relationship is introduced.
- Every returned item has `status=ACTIVE` and is supported by the catalogue.
- Every returned page is bounded by the effective page size.
- Identical query inputs produce identical ordering, including the stock-ID tie-breaker.
- Unsupported values never become query fields or database expressions.
- Provider code, timestamps, prices, quote data, market-cap data, and charts are never inferred or fabricated.
