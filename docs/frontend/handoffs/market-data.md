# Market Data Handoff

- Owner: Market Data service team
- Journeys: market discovery and stock detail with freshness labels
- Gateway: public reads under `/api/v1/market/**`; current capabilities include `/stocks`, `/quotes`, `/history`, `/indicators`, `/overview`, `/top-gainers`, `/top-losers`, and display-only `/stream` (v1)
- Auth: public display capabilities; display streams are Gateway-only
- Chart ranges: `1D` → `1d / 5m`, `5D` → `5d / 5m`, `1M` → `1mo / 1d`, `1Y` → `1y / 1d`, `5Y` → `5y / 1wk`; the frontend uses only the five uppercase UI values
- Data boundary: PostgreSQL is the durable Market Data source of truth; Redis is rebuildable and may serve latest quotes, active display candles, history responses, rankings, market overview, and bounded request coordination
- Stream behavior: browser subscriptions are created only for visible stocks and emit `market-data.price.updated` for UI display; they never trigger orders or control Trading monitoring. Trading independently registers authenticated execution subscriptions and receives `market-data.realtime-price.updated` even when no browser viewer exists. Reconnect/fallback behavior must not trigger mutations.
- Backend flow: one shared provider WebSocket connection serves the union of display and execution symbols with separate subscriber counts; Trading uses one authenticated internal WebSocket per service instance and controls execution subscriptions with subscribe/unsubscribe messages.
- Recovery/outbox: Redis latest normalized quote snapshots support initial synchronization and recovery but are not the sole live-delivery channel or durable event source. Provider REST finalized five-minute candles are persisted to PostgreSQL before `MARKET_5M_CANDLE_CLOSED` is written to the transactional outbox; that event is not a tick-level stop-loss/auto-sell input.
- Admin reservation: future stock-master commands are owned by Market Data at `/api/v1/admin/market/stocks/**`, require administrator authorization and audit logging, and are deferred; no admin endpoint is available for this handoff
- Fixtures: deterministic stock, quote, delayed, stale, empty, and unavailable fixtures
- UX states: loading, success, empty, denied, unavailable, failure; zero/stale/delayed meanings remain distinct
- Evidence: text alternatives, responsive chart/table behavior, and Gateway contract checks
- Limitations/contact: final quote schema and freshness SLA remain service-owned

## Review details
- Prerequisites: Gateway available with deterministic market fixtures.
- Run command: `npm run dev` from `frontend/`.
- Request/response examples: See the approved Market Data Gateway contract; response schemas remain service-owned.
- Screenshots: Capture discovery, detail, empty, stale, delayed, and unavailable states.
- Automated results: Gateway-only capability and responsive contract checks.
- Accessibility evidence: chart/table text alternatives, headings, labels, and keyboard operation.
- Responsive evidence: 320 CSS pixel reflow, controlled data-widget scrolling, and 200% zoom.
- Contact: Market Data service owner / Gateway contract reviewer.
