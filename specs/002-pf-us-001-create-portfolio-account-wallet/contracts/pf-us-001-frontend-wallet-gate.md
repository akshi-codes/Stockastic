# PF-US-001 Frontend Wallet Gate

**Status**: Conditional; not enabled until Portfolio approval

## Approved boundary

- Canonical frontend route: `/portfolio/wallet`.
- Mapped Gateway capability: `GET /api/v1/portfolio/wallet`.
- Authentication: authenticated investor access governed by the approved Gateway and
  Portfolio authorization contracts.
- Browser boundary: API Gateway only. The browser never calls
  `/internal/v1/portfolio/account-wallet`, a Portfolio service URL, or a database.

## Ownership

Portfolio owns the versioned wallet response schema and all account/wallet identifiers,
currency, balances, statuses, timestamps, duplicate/retrieved results, availability and
freshness meanings, and safe errors. Gateway routes the approved response and does not
define or reshape Portfolio business fields. The frontend presents the approved result
and owns only ephemeral presentation state.

## Enablement gate

The route remains gated until Portfolio publishes an approved versioned response schema,
authorization behavior, empty-result semantics, availability/freshness semantics, and
safe error mapping. This document intentionally does not invent response fields,
freshness calculations, or mutation behavior.

## UX and safety obligations after enablement

The wallet view must distinguish loading, success, empty, validation, denied, unavailable,
failure, zero, delayed, stale, and not-yet-loaded outcomes using text and non-color cues.
It must use approved design tokens and Stockastic brand rules, semantic structure, keyboard
operation, visible focus, announced errors/status, reduced-motion behavior, 320 CSS pixel
support, and 200% zoom support.

Wallet data, balances, identifiers, request metadata, credentials, and tokens remain
ephemeral and are not stored in Redux or browser storage. PF-US-001 includes no browser
account/wallet creation, repair, or mutation. Any future mutation requires a separate
approved Gateway contract, duplicate-submission prevention, authoritative owner result,
correlation-linked safe errors, and no automatic replay of an unsafe request.
