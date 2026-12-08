# Feature Specification: Active Stock Discovery

**Feature Branch**: `004-md-us-002-stock-discovery`

**Created**: 2026-09-23

**Status**: Draft

**Input**: User description: "Define MD-US-002 — Search, filter, sort, and paginate active stocks."

## Clarifications

### Session 2026-09-23

- Q: Should MD-US-002 require an authenticated investor session or remain a public Market Data read? → A: Public read through the Gateway; authentication is not required.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Find active stocks (Priority: P1)

As an investor, I want to search the supported active stock catalogue by symbol or name so that I can quickly find relevant stocks before a future stock-detail experience is available.

**Why this priority**: Searching is the primary discovery task and provides value even when no filters or sorting are used.

**Independent Test**: With a catalogue containing active and inactive records, enter a symbol or name fragment with varied casing and surrounding whitespace, then verify that only matching active supported stocks and their discovery fields are shown.

**Acceptance Scenarios**:

1. **Given** the catalogue contains active and inactive supported stocks, **When** the investor opens the discovery screen without a status override, **Then** only active supported stocks are displayed.
2. **Given** an active stock matches a symbol or name fragment, **When** the investor submits that fragment with surrounding whitespace or different casing, **Then** the matching stock is displayed using the approved safe normalization rules.
3. **Given** no active stock matches the search value, **When** the search completes, **Then** the screen shows an accessible empty-result state and does not present the result as a system failure.

---

### User Story 2 - Narrow and order results (Priority: P1)

As an investor, I want to filter and sort the active catalogue using approved discovery options so that I can scan a relevant, predictable list.

**Why this priority**: Filters and sorting reduce scanning effort and are core parts of the approved stock-discovery capability.

**Independent Test**: Apply each approved exchange, market, and sector filter individually and in combination, then apply each approved sort field and direction; verify the result set and stable ordering.

**Acceptance Scenarios**:

1. **Given** active stocks exist across approved exchanges, markets, or sectors, **When** the investor applies an approved filter, **Then** every displayed result matches that filter and remains active.
2. **Given** multiple results share the same primary sort value, **When** the investor requests the same sort repeatedly or moves between pages, **Then** results use the stable stock identifier as a tie-breaker and remain in a consistent order.
3. **Given** an unsupported filter value, sort field, or sort direction is submitted, **When** the request is validated, **Then** it is rejected with a safe, actionable validation state and no unapproved query is applied.
4. **Given** a filter or sort changes, **When** new results are requested, **Then** the displayed page and pagination metadata correspond to the current search, filter, and sort state.

---

### User Story 3 - Move through bounded result pages (Priority: P1)

As an investor, I want to paginate the active stock results so that I can browse a large catalogue without loading an unbounded list.

**Why this priority**: Pagination keeps discovery usable at catalogue scale and is an explicit contract requirement.

**Independent Test**: Request the first, middle, last, and out-of-range pages using valid and invalid page sizes, then verify bounded results, metadata, and validation behavior.

**Acceptance Scenarios**:

1. **Given** valid 1-based page and page-size values, **When** the investor changes page, **Then** only the requested bounded page is displayed with correct total counts, total pages, and previous/next indicators.
2. **Given** the requested page is beyond the available result set, **When** the request completes, **Then** the response remains a valid successful empty page with truthful pagination metadata.
3. **Given** page or page-size values are zero, negative, malformed, or above the approved configured maximum, **When** the request is validated, **Then** it is rejected with a safe field-level validation state.

---

### User Story 4 - Understand request state and recover safely (Priority: P2)

As an investor, I want clear loading, success, empty, denied, validation, unavailable, and failure states so that I understand whether results are still being retrieved and what I can do next.

**Why this priority**: Clear state communication is necessary for an accessible and trustworthy market-data experience.

**Independent Test**: Exercise loading, successful results, empty results, validation failure, unauthorized/forbidden access, unavailable dependency, and unexpected failure fixtures; verify distinct accessible messages and safe recovery actions.

**Acceptance Scenarios**:

1. **Given** a result request is in progress, **When** the screen is waiting for the response, **Then** it exposes an accessible loading state without implying that data is empty.
2. **Given** access is denied or a dependency is unavailable, **When** the request fails, **Then** the screen shows a distinct safe message and an appropriate recovery action without exposing internal details.
3. **Given** the request succeeds, **When** results are rendered, **Then** the result structure, controls, labels, focus behavior, and status meanings remain usable by keyboard and assistive technology at supported responsive sizes.

### Edge Cases

- A blank or whitespace-only search value is treated consistently as absent and returns the active catalogue subject to the other approved controls.
- Search input containing unsupported or malformed values is bounded and rejected safely; it must not expose query syntax, database details, or internal errors.
- A valid filter combination can produce zero results; this is an empty state, not an unavailable or failure state.
- A page becomes empty after a filter, sort, or search change; the screen reflects the new result metadata rather than retaining stale rows.
- A page-size request exceeds the approved configured maximum; the request is rejected rather than silently expanded.
- Ties in the selected sort field must not cause a stock to move unpredictably between pages.
- The catalogue contains only supported discovery fields; quote, price, market-cap, freshness, and chart values are unavailable here and must not be fabricated.
- Gateway or Market Data unavailability must provide a recoverable state and must not trigger direct service access or an unbounded retry loop.
- The result layout remains usable at 320 CSS pixels and 200% zoom; dense content may reflow or use controlled, accessible scrolling.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The system MUST provide the approved stock-discovery capability through the canonical Market Data stock-list route exposed by the Gateway; it MUST NOT introduce a separate search route for this feature.
- **FR-002**: The system MUST return only supported stocks whose status is active by default, with no client-controlled status override in this feature.
- **FR-003**: The system MUST search approved stock-master discovery fields including symbol and name, after trimming whitespace and applying safe case normalization.
- **FR-004**: The system MUST support only the approved exchange, market, and sector filters, and MUST reject unsupported values with a safe validation error.
- **FR-005**: The system MUST support only the approved sort fields and directions, reject unsupported values, and MUST never interpret an arbitrary client value as a data-source sort expression.
- **FR-006**: The system MUST apply a stable stock identifier tie-breaker after the requested primary sort so that equal primary values have deterministic ordering across repeated requests and pages.
- **FR-007**: The system MUST use 1-based page numbering and a positive bounded page size, applying the approved default and configured maximum; invalid or excessive values MUST be rejected.
- **FR-008**: The system MUST return only the requested bounded page and accurate pagination metadata including page number, page size, total items, total pages, and previous/next availability.
- **FR-009**: The system MUST return the approved discovery fields needed by the screen: stock identifier, symbol, name, exchange, market, sector, currency, instrument type, and status. It MUST NOT fabricate unavailable quote, price, market-cap, freshness, or chart fields.
- **FR-010**: The system MUST represent no-match and valid out-of-range-page results as successful empty pages with truthful metadata, not as system errors.
- **FR-011**: The frontend MUST provide search input, approved filter and sort controls, result presentation, and pagination controls whose state is local to the discovery screen unless an existing approved cross-route contract requires otherwise.
- **FR-012**: The frontend MUST use the existing Gateway access boundary and shared client/error conventions; it MUST NOT call the Market Data service directly, access a database, create a fallback service URL, or persist search drafts, result data, or request metadata in global storage.
- **FR-013**: The frontend MUST provide distinct accessible loading, success, empty, validation, denied, unavailable, and failure states, with safe recovery actions for recoverable failures.
- **FR-014**: The screen MUST support keyboard operation, visible focus, associated and announced validation errors, semantic result structure, non-color status cues, responsive reflow or controlled scrolling, and the approved Stockastic design tokens, assets, fonts, and microcopy conventions.
- **FR-015**: The service MUST validate and normalize all request values server-side, preserve or generate a correlation identifier, use the approved safe error envelope, and omit stack traces, SQL details, provider payloads, secrets, and internal class names from responses and diagnostics.
- **FR-016**: Market Data MUST remain the sole owner of stock-master reads for this capability, and the feature MUST not write another service's data, invoke a provider, require Redis, invoke another internal service, emit an event, or use a WebSocket.
- **FR-017**: The feature MUST remain display-only: it MUST NOT select a stock, navigate to a stock-detail page, call quote/history/indicator capabilities, render charts or graphs, or implement watchlist, order, alert, Trading, Portfolio, notification, or Market AI behavior.
- **FR-018**: The stock-discovery read MUST be publicly accessible through the approved Gateway policy without requiring an authenticated investor session; the underlying service boundary MUST still enforce its approved access policy.

### Key Entities

- **Active Stock**: A supported Market Data catalogue record eligible for default discovery, represented by a stable stock identifier, symbol, name, exchange, market, sector, currency, instrument type, and active status.
- **Discovery Query**: The investor's normalized search value, approved filters, approved sort field and direction, and bounded 1-based page request.
- **Paginated Discovery Result**: The bounded ordered collection of active stock records plus truthful page number, page size, total item count, total page count, and previous/next indicators.
- **Discovery Request State**: The user-visible state of a request, including loading, success, empty, validation, denied, unavailable, and failure outcomes.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In representative catalogue tests, at least 95% of valid discovery requests return a bounded result or a clear empty result within 1 second as experienced through the approved Gateway path.
- **SC-002**: 100% of valid result pages contain no more items than the requested page size and report page metadata consistent with the filtered result set.
- **SC-003**: 100% of repeated requests with identical search, filters, sort, and pagination inputs return the same ordering for records with equal primary sort values.
- **SC-004**: In acceptance tests covering the approved search, filter, sort, and pagination combinations, at least 95% of investors can locate a known active stock without using a detail page or external search.
- **SC-005**: 100% of invalid page, page-size, filter, sort, and malformed-search cases produce an actionable safe validation outcome without exposing implementation details.
- **SC-006**: 100% of tested loading, success, empty, validation, denied, unavailable, and failure fixtures expose a distinct accessible state and, where appropriate, a recoverable next action.
- **SC-007**: 100% of scope checks confirm that this feature does not select or navigate to stocks, request quote/history/indicator data, render charts or graphs, or perform mutations.
- **SC-008**: The discovery screen remains operable by keyboard and usable at 320 CSS pixels and 200% zoom in accessibility review, with no status communicated by color alone.

## Assumptions

- MD-US-001 has established the canonical Market Data-owned stock master, normalized discovery fields, active-status behavior, and representative catalogue data.
- The initial representative catalogue contains supported equity records, including the approved NSE/BSE and INDIA values described by MD-US-002; this feature does not import or reconcile catalogue data.
- The approved Market Data read policy classifies this capability as a public read through the Gateway; authentication is not required, while access enforcement and any Gateway protections remain server-side.
- The shared contract supplies the default page size, maximum page size, complete sort allow-list, approved filter values, and final response property names. This feature does not invent values where the contract leaves them configurable or pending approval.
- Blank search values are treated as absent because no distinct blank-search behavior is required by the approved story.
- The existing Gateway, frontend design system, Stockastic assets, shared error handling, and responsive/accessibility components are available for reuse.
- No new durable data, provider integration, internal service call, event, WebSocket, or secret is required.

## Dependencies

- MD-US-001 stock-master schema, data, normalization, and active-status behavior.
- PLAT-006 shared API, error, configuration, pagination, and access-policy decisions.
- The approved Market Data service and consolidated API contracts for the canonical stock-list capability.
- Existing Gateway routing and frontend Gateway client/capability conventions.
- Existing Stockastic frontend guidance, accessibility conventions, and Stockastic design references.

## Out of Scope

- Stock selection or navigation to a stock-detail page.
- Stock identity detail, quotes, price history, indicators, chart ranges, candlesticks, sparklines, graphs, or visualizations.
- Market-cap or price-range filtering until an approved data read model and user story exist.
- Stock import, seed reconciliation, create, edit, activation/deactivation, deletion, or administration commands.
- Provider calls, Redis dependencies, internal service calls, events, WebSockets, notifications, Trading, Portfolio, watchlists, alerts, and Market AI behavior.
- Direct browser-to-service requests or direct database access.
