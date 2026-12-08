# Research: MD-US-002 — Active Stock Discovery

## Decision: Use the canonical public stock-list capability

**Decision**: Extend `GET /api/v1/market/stocks` through the API Gateway. Do not introduce `/api/v1/market/stocks/search`.

**Rationale**: The approved Market Data and consolidated API contracts identify the existing route as the v1 stock search/filter operation. The frontend capability registry already maps `market.stocks` to that Gateway path and marks it public.

**Alternatives considered**: A dedicated search route was rejected because it would diverge from the approved contract and create a second public capability.

## Decision: Public Gateway read with service-side boundary enforcement

**Decision**: The capability is publicly readable through the Gateway without an authenticated investor session. Gateway policy, CORS, rate limiting, and service security remain authoritative.

**Rationale**: This matches the approved Market Data v1 contract and existing security configuration, which permits GET requests under `/api/v1/market/**`.

**Alternatives considered**: Requiring an investor JWT was rejected because it conflicts with the approved public-read classification.

## Decision: Query the existing stock master only

**Decision**: Read `market_data.stock_master` through the existing repository and service layers. Do not call a provider, Redis, another internal service, event, or WebSocket.

**Rationale**: MD-US-002 needs durable stock identity/catalogue fields already created by MD-US-001. The story explicitly excludes provider and Redis work, and PostgreSQL is the durable Market Data source of truth.

**Alternatives considered**: Provider-backed or cache-first search was rejected because it adds dependencies and could bypass owned stock-master state.

## Decision: Normalize search and use controlled ordering

**Decision**: Trim the optional search value, treat blank input as absent, apply safe case normalization, and match approved symbol/name fields. Translate only approved sort values to controlled order and always append stable stock-ID ordering.

**Rationale**: This provides repeatable pages, avoids query injection, and keeps business validation out of controllers and repositories.

**Alternatives considered**: Raw client sort expressions and unbounded in-memory filtering were rejected for safety and scalability.

## Decision: Reject unsupported quote/fundamentals filters

**Decision**: Support only approved exchange, market, and sector filters. Reject `marketCap`, `priceRange`, or other unsupported filters instead of silently ignoring them.

**Rationale**: The approved stock universe and stock master have no market-cap or price read model. Silent acceptance would mislead users.

**Alternatives considered**: Ignoring unsupported values was rejected because visible request state would differ from applied behavior.

## Decision: Keep exact page limits contract/configuration-owned

**Decision**: Use the shared approved default page size, maximum page size, sort allow-list, and final response property names as inputs. Do not create a separate MD-US-002 numeric default or maximum.

**Rationale**: The user story assigns these values to the shared pagination/configuration decision. Central ownership prevents divergence between services and frontend controls.

**Alternatives considered**: Hard-coding a local maximum or framework default was rejected because it would invent an unapproved contract value.

## Decision: Migration is evidence-gated

**Decision**: Inspect current stock-master constraints and representative query plans first. Add a new Market Data migration only if the existing schema cannot support active filtering, approved filters, controlled ordering, and bounded paging efficiently.

**Rationale**: MD-US-001 owns the table and the story expects no migration. This follows backend guidance against speculative indexes and never modifies an applied migration.

**Alternatives considered**: Adding broad indexes in advance was rejected because necessity must be demonstrated.

## Decision: Reuse existing frontend boundaries and state primitives

**Decision**: Extend `features/market`, the existing public discovery route, `marketApi`, `market.stocks`, `gatewayRequest`, `AsyncState`, `DataTable`, pagination primitives, and design tokens/assets. Keep request state local.

**Rationale**: Frontend guidance requires Gateway-only access, local one-screen state, shared components, and the existing Stockastic design system. Existing discovery code is fixture-oriented and must be narrowed to approved fields.

**Alternatives considered**: A second API client, global result cache, direct service URL, or new visual system was rejected by the frontend contract and story.

## Evidence sources

- `docs/userstories/market-data/MD-US-002.md`
- `contracts/services/market-data-service.md`
- `contracts/services/frontend.md`
- `contracts/services/api-gateway.md`
- `contracts/consolidated-api-contracts-v1.md`
- `docs/backend/backend-guidance.md`
- `docs/frontend/frontend-guidance.md`
- `docs/frontend/design/DESIGN.md`
- `docs/frontend/design/EXPERIENCE.md`
- `services/market-data-service/src/main/resources/db/migration/V3__create_market_stock.sql`
