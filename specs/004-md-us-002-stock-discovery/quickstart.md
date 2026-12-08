# Quickstart: MD-US-002 — Active Stock Discovery

This guide validates the approved behavior without prescribing implementation details. It assumes the repository's existing local PostgreSQL/Gateway/Market Data profiles and frontend dependencies are available.

## Prerequisites

- MD-US-001 stock-master schema and representative catalogue are available.
- PostgreSQL and the existing local service configuration are running.
- API Gateway and Market Data service are running with the approved v1 route.
- Frontend dependencies are installed in `frontend/`.

## Backend verification

From the repository root:

```powershell
cd services/market-data-service
./mvnw test
```

For database-backed tests, use the repository-supported PostgreSQL profile and existing integration-test property. Do not modify applied migrations.

Verify through the Gateway, not by calling the service directly:

```http
GET /api/v1/market/stocks
GET /api/v1/market/stocks?q=rel&market=INDIA&page=1&pageSize=20
GET /api/v1/market/stocks?exchange=NSE&sector=Oil%20%26%20Gas&sort=name&page=1&pageSize=20
```

Expected outcomes:

1. Results contain active supported stocks only.
2. Search is whitespace/case tolerant for approved symbol/name fields.
3. Approved filters narrow the active result set.
4. Unsupported filters and invalid page/sort values return safe validation errors.
5. Results are bounded and page metadata is truthful.
6. Repeating the same request preserves ordering for equal primary sort values.
7. No-match and valid out-of-range requests return a successful empty page.

## Frontend verification

From `frontend/`:

```powershell
npm run lint
npm test
npm run build
```

Open the existing public market discovery route and verify:

- Initial loading and successful active-stock states.
- Search by symbol/name with whitespace and case differences.
- Exchange, market, and sector filters.
- Approved sort directions and deterministic page transitions.
- Empty, validation, denied, unavailable, and recoverable failure states.
- Keyboard labels/focus, semantic result structure, non-color status cues, 320-CSS-pixel reflow, and 200% zoom.
- No price, quote, market-cap, chart, graph, selection, or detail-navigation UI.

## Contract evidence

Use [market-stock-discovery-v1.md](contracts/market-stock-discovery-v1.md) for request/response assertions and [data-model.md](data-model.md) for invariants. Record Gateway-only routing, safe error/correlation behavior, active-only results, bounded paging, and unsupported-filter rejection in the test evidence.
