# Market Stock Discovery Contract v1

**Feature**: MD-US-002<br>
**Owner**: Market Data Service<br>
**Browser boundary**: API Gateway only<br>
**Access**: Public read through the approved Gateway policy

## Route

```http
GET /api/v1/market/stocks
```

`/api/v1/market/stocks/search` is not introduced. The existing stock identity route remains separate and is outside this feature.

## Query parameters

| Name | Required | Behavior |
|---|---:|---|
| `q` | No | Trimmed, safely case-normalized match against approved symbol/name fields; blank is absent |
| `exchange` | No | Approved exchange filter |
| `market` | No | Approved market filter |
| `sector` | No | Approved sector filter |
| `sort` | No | Approved field and direction only |
| `page` | No | 1-based page; default from shared pagination contract |
| `pageSize` | No | Positive bounded size; maximum from shared Market Data configuration/contract |

`marketCap`, `priceRange`, status override, arbitrary fields, and arbitrary sort expressions are unsupported. Unsupported query names/values produce a validation error rather than being silently ignored.

## Processing order

1. Apply the default active-supported predicate.
2. Trim and normalize `q`; match approved symbol/name fields.
3. Apply approved exchange, market, and sector filters.
4. Validate page and page size against shared defaults and limits.
5. Translate approved sort to controlled ordering and append stable stock ID.
6. Return only the requested bounded page and metadata.

## Success response

The response uses the approved common pagination envelope and final v1 property names. The logical shape is:

```json
{
  "items": [
    {
      "stockId": "4f9e2c3d-6b62-4cb5-9d4b-7d2d0e8a3d11",
      "symbol": "RELIANCE",
      "name": "Reliance Industries Ltd.",
      "exchange": "NSE",
      "market": "INDIA",
      "sector": "Oil & Gas",
      "currency": "INR",
      "instrumentType": "EQUITY",
      "status": "ACTIVE"
    }
  ],
  "page": {
    "number": 1,
    "pageSize": 20,
    "totalItems": 1,
    "totalPages": 1,
    "hasNext": false,
    "hasPrevious": false
  }
}
```

The numeric example is illustrative; implementation must use the approved shared default and maximum rather than a local hard-coded contract.

## Empty response

No match and valid out-of-range pages return `200` with `items: []` and truthful page metadata. Empty is not a dependency failure.

## Error behavior

Errors use the repository safe envelope with timestamp, HTTP status, stable code, safe message, field errors where applicable, correlation ID, retryability, and details. No stack trace, SQL, provider payload, secret, or internal class name is returned.

| Status | Meaning | Retryable |
|---:|---|:---:|
| 400 | Invalid page/pageSize, unsupported filter/sort, malformed search, unsupported query | No |
| 401 | Only if an approved Gateway policy changes the public-read classification | No |
| 403 | Gateway/service access policy denies the request | No |
| 429 | Approved Gateway/service rate limit | According to retry guidance |
| 500 | Safe unexpected failure | Safe retry only according to client policy |
| 503 | Market Data persistence/dependency unavailable | Yes where safe |

## Correlation and compatibility

The Gateway/client preserves or creates a correlation ID. Market Data preserves it in error responses and safe diagnostics. Browser requests use the Gateway path; direct service URLs and database access are forbidden. Query values are bounded and validated and never concatenated into raw query expressions.

This is a v1 extension of the existing `market.stocks` capability. Existing identifier lookup and unrelated Market Data routes remain compatible. Changes to route, query names, response envelope, discovery fields, or error codes require an approved versioned contract update.
