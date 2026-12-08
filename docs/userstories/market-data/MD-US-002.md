# MD-US-002 - Search, filter, sort, and paginate active stocks

## Story Metadata

- **Epic / capability:** Market Data stock discovery
- **Sprint / status:** Sprint 2 / To Do
- **Priority / estimate:** Low / 3 points
- **Owner(s):** Aparna, Nandini
- **Owning service:** Market Data
- **Repository:** `stockastic`
- **Backlog source:** `docs/planning/backlog.md` — MD-US-002
- **Traceability:** PRD 6.3–6.4, 11.3, 12, 17.4–17.6
- **Dependencies:** MD-US-001; PLAT-006
- **Last reviewed:** 2026-09-23

## User Story

As an authenticated investor,
I want to search, filter, sort, and paginate the supported active stock catalogue,
so that I can quickly find relevant stocks before a future stock-detail experience is implemented.

## Scope

Repository: `stockastic`

Module: Market Data service and the existing React frontend

Frontend: Add the stock-discovery search experience. The frontend displays matching stock results, supports approved filters, sorting, pagination, loading, empty, validation, and recoverable-error states, and uses the approved Stockastic assets, logos, fonts, colors, and design tokens already present in the repository. This story ends after displaying search results.

Backend: Implement the public Market Data stock-search behavior behind the canonical Gateway route. The backend reads the Market Data-owned stock master created by MD-US-001, applies active-status filtering, approved filters, safe search normalization, allow-listed sorting, deterministic tie-breaking, and bounded 1-based pagination.

Database: Use the existing Market Data-owned PostgreSQL stock-master schema from MD-US-001. Add a new migration only if query performance requires a new approved index and the plan proves that the existing indexes are insufficient. Do not modify an applied migration.

External Services: API Gateway for browser traffic. No provider call, Redis dependency, internal service call, event, or WebSocket is required for this story.

## Functional Flow

1. The investor opens the stock-discovery screen.
2. The frontend displays the initial active-stock page using the canonical Market Data search route.
3. The investor enters a search value such as `rel`.
4. The frontend trims the value, applies the approved request rules, and calls `GET /api/v1/market/stocks` through the Gateway.
5. The Market Data service searches approved stock-master fields, including symbol and name, using safe normalization.
6. The service applies the default active-stock predicate and any approved exchange, market, or sector filters.
7. The service validates the requested sort and 1-based page/pageSize values, then applies an allow-listed deterministic sort with a stable stock identifier tie-breaker.
8. The backend returns only the requested bounded page and discovery fields required by the frontend.
9. The frontend renders matching stock rows/cards, pagination metadata, and the applicable loading, empty, or error state.
10. If no stock matches, the frontend displays a valid empty-result state; it does not treat the result as a system error.

This story does not select a stock or navigate to a stock-detail page. A later story will consume a selected stock identifier to display detailed information and charts.

## API Contract

### Endpoint

`GET /api/v1/market/stocks`

Access: Public Market Data read through the API Gateway, according to the approved Market Data contract. Browser traffic must not call the Market Data service directly.

The canonical route and query naming follow `contracts/services/market-data-service.md` and `contracts/consolidated-api-contracts-v1.md`. `/api/v1/market/stocks/search` is not introduced.

### Request

Query parameters:

| Parameter | Required | Rule |
| --- | --- | --- |
| `q` | No | Search value for approved stock discovery fields such as `symbol` and `name`; trim whitespace and apply safe case normalization. Blank values are treated as absent or rejected consistently according to the approved validation decision. |
| `exchange` | No | Allow-listed exchange filter, including catalog values such as `NSE` and `BSE`. |
| `market` | No | Allow-listed market filter, including the catalog value `INDIA`. |
| `sector` | No | Exact or approved normalized sector filter using values represented in the stock catalog, such as `Metals & Mining`. |
| `sort` | No | Allow-listed discovery sort field and direction. Arbitrary database fields are rejected. |
| `page` | No | 1-based page number. The default is defined by the approved shared pagination convention. |
| `pageSize` | No | Positive bounded page size. The maximum is defined by the approved Market Data configuration/contract and must be enforced server-side. |

The existing Market Data contract also mentions `marketCap` and `priceRange`. The approved `stock-universe-200.json` contains no market-cap or price fields, and this story does not add a quote or fundamentals read model. Those filters are therefore not implemented by MD-US-002 and must not be silently accepted as if they were applied. They require a separately approved data contract and user story.

Example:

```http
GET /api/v1/market/stocks?q=rel&market=INDIA&sort=name&page=1&pageSize=20
X-Correlation-Id: corr-md-us-002-001
```

### Catalog Data Source

The initial stock universe is:

```text
services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json
```

Each stock-master result is based on the normalized catalog fields:

- `symbol`
- `name`
- `exchange`
- `market`
- `sector`
- `currency`
- `instrumentType`
- `status`

The provider instrument code remains a Market Data identity field but is not exposed to the frontend unless an approved contract explicitly requires it.

### Success Response

The response must use the approved Market Data pagination envelope. The following illustrates the required information; final property names must remain compatible with the approved v1 contract.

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

Only active supported stocks are returned by default. Missing price, market-cap, quote, freshness, and chart fields are not fabricated for this story.

### Empty Response

No matching stock is a valid successful response:

```json
{
  "items": [],
  "page": {
    "number": 1,
    "pageSize": 20,
    "totalItems": 0,
    "totalPages": 0,
    "hasNext": false,
    "hasPrevious": false
  }
}
```

### Error Response

All errors use the repository's safe error envelope:

```json
{
  "timestamp": "2026-09-23T10:15:30Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "One or more stock-search parameters are invalid.",
  "fieldErrors": [
    {
      "field": "pageSize",
      "code": "PAGE_SIZE_EXCEEDED",
      "message": "The requested page size exceeds the allowed maximum."
    }
  ],
  "correlationId": "corr-md-us-002-001",
  "retryable": false,
  "details": {}
}
```

Error requirements:

- No stack traces, SQL details, provider payloads, secrets, or internal class names.
- Correlation IDs must be accepted or generated and returned on errors.
- Error codes, messages, query limits, supported values, route paths, and UI text must be defined in the narrowest appropriate backend/frontend constants or localization files rather than scattered as literals.

### Error Cases

- `400 Bad Request`: Invalid page/pageSize, unsupported sort field or direction, unsupported exchange/market/sector value, unsupported filter, or malformed search parameter.
- `401 Unauthorized`: Only if the approved access policy requires authentication and the request lacks valid authentication; the final access decision must follow the approved Gateway contract.
- `403 Forbidden`: The caller is authenticated but not permitted under the approved Market Data read policy.
- `429 Too Many Requests`: Gateway or service rate limit is exceeded, if the approved public-read policy applies a rate limit.
- `500 Internal Server Error`: Safe unexpected failure with no internal implementation details.
- `503 Service Unavailable`: Market Data persistence or required dependency is unavailable; the response is retryable where safe.

## Database Changes

- Migration: None expected if the MD-US-001 stock-master schema and existing indexes support the query. If a new index is necessary, create a new versioned Market Data migration and document the reason, upgrade validation, and backout approach in the plan.
- Tables: Read from the Market Data-owned stock-master table created by MD-US-001.
- Required predicate: `status = ACTIVE` and supported stock identity values.
- Query fields: normalized `symbol`, `name`, `exchange`, `market`, `sector`, and `status`.
- Indexes: Evaluate search/filter/order access for active status, exchange, market, sector, symbol, name, and the stable stock identifier. Do not add speculative indexes without query evidence.
- Seed data: Use the approved `stock-universe-200.json` as representative data. The story does not change or re-import the catalog.
- Ownership: No cross-schema reads or writes. Market Data remains the sole owner of the stock-master data.

## Frontend Experience

- Render a stock-discovery search input and approved filter/sort controls.
- Display only the discovery fields returned by the contract; do not fabricate quote, chart, market-cap, or price values.
- Provide accessible loading, success, empty, validation-error, unauthorized, unavailable, and retry states.
- Use the existing frontend route, Gateway client, capability registry, design tokens, Stockastic logos/assets, and approved fonts. Do not create a second API client or direct-service fallback.
- Keep query/filter/sort/page state local to the screen unless an existing approved frontend contract requires otherwise. Do not persist domain results, search drafts, or request metadata in Redux/local storage.
- The result row/card is display-only in this story. Do not add stock selection, detail navigation, chart loading, or graph rendering.
- Follow the repository frontend guidance for responsive behavior, keyboard access, focus behavior, non-color status cues, WCAG 2.1 AA, and safe user-facing microcopy.

## Security

- Token or session type: Public Market Data read through the Gateway, subject to the approved access policy. The frontend must not call the service directly.
- Required permissions: No admin or mutation permission. Any authentication requirement is enforced by the Gateway and backend, not only by the UI.
- Ownership rules: Market Data owns the stock-master read model. Clients cannot choose another schema, provider, or database source.
- Input safety: Normalize and validate query parameters server-side. Do not concatenate raw query parameters into SQL or expose database metadata.
- Logging: Log only safe query metadata such as correlation ID, bounded filter names, result count, and duration. Do not log unbounded user input or secrets.

### Authentication and Authorization

- Access classification: Public Market Data read, subject to the approved Gateway policy.
- Authentication behavior: Browser traffic enters through the API Gateway. The service must preserve the existing Gateway identity/security behavior.
- Authorization behavior: Enforce the server-side access policy even if the frontend hides or disables a control.
- Unauthorized behavior: Return the standard safe `401` response when authentication is required and absent.
- Forbidden behavior: Return the standard safe `403` response when the caller is not permitted.

## Code and Naming Standards

- Backend must strictly follow `docs/backend/backend-guidance.md` and the established `Controller -> Service -> Repository` layering.
- Frontend must strictly follow the repository frontend contract and design references under `docs/frontend/`.
- Use descriptive, domain-specific names for Java classes, methods, DTOs, repositories, React components, hooks, API adapters, and constants.
- Keep reusable backend constants in the narrowest applicable `Constants.java`; keep explicit SQL strings in `repository/SqlConstants.java` when required. Use derived repository methods where practical.
- Keep frontend route paths, API query keys, filter values, sort values, page limits, error codes, labels, and user-facing text in narrow feature constants or approved localization files.
- Every newly created Java class must include the approved author name and version in its Javadoc:

```java
/**
 * Provides the MD-US-002 stock discovery behavior.
 *
 * @author <approved-author-name>
 * @version 1.0
 */
```

The implementation must replace `<approved-author-name>` with the approved developer/team name before code is committed. No unresolved placeholder may remain in source code.

## Acceptance Criteria

- [ ] **AC-001 — Default active results:** Given the approved stock master contains active and inactive records, when the client requests the stock-search endpoint without a status override, then only active supported stocks are returned.
- [ ] **AC-002 — Search normalization:** Given the client searches with a supported symbol or name fragment containing surrounding whitespace or case differences, when the request is processed, then the service applies the approved safe normalization and returns matching records without unsafe query behavior.
- [ ] **AC-003 — Approved filters:** Given an approved exchange, market, or sector filter, when the client submits it, then only matching active supported stocks are returned. Unsupported filter values are rejected with a safe validation error.
- [ ] **AC-004 — Allow-listed sorting:** Given an approved sort field and direction, when results are returned, then the service applies the requested sort. An unknown field or direction is rejected and never becomes a raw database sort expression.
- [ ] **AC-005 — Deterministic ordering:** Given multiple records have the same primary sort value, when the same request is repeated, then the service applies the stable stock identifier tie-breaker and returns a consistent order across pages.
- [ ] **AC-006 — Bounded pagination:** Given valid 1-based page and pageSize values, when the client requests a page, then the service returns only the bounded requested page and correct pagination metadata. Invalid or excessive values are rejected.
- [ ] **AC-007 — Empty result:** Given no active stock matches the search or filters, when the request completes, then the API returns `200` with an empty valid page and the frontend shows an accessible empty state.
- [ ] **AC-008 — UI states:** Given the frontend requests stock results, when the request is loading, succeeds, returns no items, fails validation, or encounters an unavailable dependency, then the frontend shows the corresponding accessible state without exposing internal details.
- [ ] **AC-009 — Discovery fields:** Given a matching catalog record, when it is returned, then the response includes the approved discovery fields needed by the UI: stock ID, symbol, name, exchange, market, sector, currency, instrument type, and status, subject to the final contract.
- [ ] **AC-010 — Display-only scope:** Given the frontend renders search results, when a user views a result, then MD-US-002 does not select the stock, navigate to a detail page, call history/quote endpoints, or render graphs.
- [ ] **AC-011 — Ownership and safety:** Given any valid or invalid request, when it is processed, then Market Data remains the only stock-master owner, the Gateway remains the browser boundary, errors use the safe envelope, and logs contain no secrets or unsafe payloads.
- [ ] **AC-012 — Code quality:** Given new backend/frontend code is added, when it is reviewed, then naming, layering, constants, Stockastic design assets, backend/frontend guidance, and required Java `@author`/`@version 1.0` documentation are satisfied.

## Tests

- Unit tests: Search normalization; active-status default; filter allow-list; sort allow-list; direction validation; page/pageSize validation; stable tie-breaking; empty-page behavior; response mapping; frontend query-state and state-rendering behavior.
- Repository tests: Active-only queries; approved filters; deterministic ordering; page boundaries; maximum page size; no unbounded result retrieval; index/query behavior where applicable.
- Backend contract tests: Canonical `GET /api/v1/market/stocks` path; 1-based pagination; request parameter names; response envelope; discovery fields; safe error envelope; correlation ID behavior.
- Frontend contract tests: Gateway client request mapping; query parameter serialization; response mapping; loading/empty/error states; no direct service calls; no unsupported fields displayed.
- Integration tests: Gateway-to-Market-Data route; seeded `stock-universe-200.json` records; active/inactive fixtures; search/filter/sort/page combinations; database unavailable behavior.
- Security tests: Invalid query rejection; unsupported sort injection attempts; authorization behavior; safe logs and responses; no database or provider details exposed.
- Accessibility tests: Keyboard operation; focus behavior; labels; semantic result structure; responsive layout; non-color error/empty indicators; WCAG 2.1 AA checks applicable to the screen.
- Regression tests: Existing Market Data routes and MD-US-001 stock-master behavior remain compatible.

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

- MD-US-001 has established the canonical Market Data stock master and normalized catalog fields.
- The approved catalog is the representative source for the initial 200 records: 100 NSE and 100 BSE listings, with `market=INDIA`, `currency=INR`, `instrumentType=EQUITY`, and `status=ACTIVE` for the approved initial rows.
- Public Market Data search remains a read-only operation and does not require an idempotency key.
- The frontend displays only fields available from the stock-master contract. Price, quote, market-cap, and chart values are unavailable in this story.
- The final page-size maximum and complete sort allow-list must be taken from the approved PLAT-006/shared API decision; they must not be invented in code.
- The approved author/team name must be supplied before implementing new Java classes.

### Dependencies

- MD-US-001 stock-master schema, data, normalization, and active-status behavior.
- PLAT-006 shared API/error/configuration contract.
- API Gateway route and public Market Data access policy.
- `services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json`.
- `contracts/services/market-data-service.md`.
- `contracts/consolidated-api-contracts-v1.md`.
- Existing frontend Gateway client, capability registry, design system, Stockastic assets, fonts, and UX state conventions.

### Environment Configuration

- Variable or setting: Existing Gateway, Market Data, database, and frontend configuration only.
- Required value/source: Use approved externalized configuration for service URLs, Gateway behavior, database access, and any page-size limit.
- Local development behavior: Frontend uses the existing Gateway client and local service configuration. Database-backed verification uses the supported PostgreSQL profile and seeded stock master.
- Secret handling: No secrets are added to this feature. Never commit or log tokens, credentials, provider payloads, or database details.

## Out of Scope

- Selecting a stock or navigating to a stock-detail page.
- Stock detail, quote, price history, indicators, chart ranges, candlesticks, sparklines, or graph rendering.
- Market-cap and price-range filtering until an approved quote/fundamentals read model exists.
- Stock import, seed reconciliation, create, edit, activate, deactivate, delete, or admin stock-management commands.
- `/api/v1/admin/market/stocks/**` administration routes.
- Provider WebSockets, browser price WebSockets, notifications, Trading, Portfolio, watchlists, alerts, and Market AI.
- Direct frontend-to-service calls or direct access to the Market Data database.

## Implementation Notes

- Use the canonical route `/api/v1/market/stocks`; do not add `/api/v1/market/stocks/search`.
- Keep the controller thin and implement business rules in the Market Data service layer. Repositories remain persistence-focused.
- Use DTOs rather than exposing JPA entities. Use a bounded pageable/projection strategy and avoid unbounded collections.
- Treat the stock catalog as the source of representative test data, not as a new runtime import operation for this story.
- Record any unresolved PLAT-006 decision about the exact response envelope, sort allow-list, page-size maximum, or access classification in the specification before implementation.
- The future stock-detail story may reuse the `stockId` and `symbol` returned here, but MD-US-002 must not implement that interaction.

## Repository References

- `docs/planning/backlog.md` — MD-US-002
- `docs/templates/userstory-template.md`
- `docs/templates/promt.md`
- `.specify/memory/constitution.md`
- `docs/backend/backend-guidance.md`
- `docs/frontend/README.md`
- `docs/frontend/design/DESIGN.md`
- `docs/frontend/design/EXPERIENCE.md`
- `docs/requirements/PROJECT-REQUIREMENTS.md`
- `contracts/services/market-data-service.md`
- `contracts/services/api-gateway.md`
- `contracts/services/frontend.md`
- `contracts/consolidated-api-contracts-v1.md`
- `services/market-data-service/src/main/resources/stock-catalog/stock-universe-200.json`
- `docs/userstories/market-data/MD-US-001.md`
