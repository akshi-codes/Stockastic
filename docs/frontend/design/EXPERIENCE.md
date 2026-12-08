---
name: Stockastic
status: draft
created: 2026-08-31
updated: 2026-08-31
---

# Stockastic - Experience Spine

`DESIGN.md` is the visual identity reference. This document owns information
architecture, behavior, states, interactions, accessibility, and journeys. The
technical enforcement points remain the shared UX state contract and frontend
governance documentation.

## Foundation

Stockastic is a single-surface responsive web app for investors and
administrators. The frontend uses React, Vite, Tailwind CSS, Redux Toolkit,
Axios, Radix UI Dialog primitives, Lucide React, and Recharts and/or Chart.js.

Visual behavior references the tokens in `DESIGN.md`. Exact prototype coverage
remains subject to confirmation from the available design exports or walkthrough.

## Information architecture

The product includes public landing, registration and login, account status,
profile and KYC, investor dashboard, wallet, market discovery, stock detail,
watchlists and alerts, order review, orders and trades, portfolio, reports, AI
market assistant, notifications, and admin surfaces for dashboard, users, KYC
queue, and stock master.

Investor and admin workspaces are separated. Administrators do not automatically
receive investor surfaces. Modal stacks are one level deep; high-impact decisions
use focused review panels or dialogs.

## Voice and tone

Microcopy is calm, accountable, and specific. Avoid hype, urgency, gamification,
and investment-advice phrasing. Examples:

- “Your order is pending. Funds are reserved until it executes, expires, or is cancelled.”
- “Quotes may be stale. Last update: 18:42:09 UTC.”
- “This assistant cannot place trades or provide guaranteed advice.”
- “Try again. We will not submit a duplicate transfer.”

## Behavioral patterns

- Protected routes redirect unauthenticated visitors to login and route blocked,
  pending, rejected, or deleted users to account status without sensitive detail.
- KYC forms validate inline, announce errors, and show permitted file type and
  size before upload.
- Market search preserves query state when returning from stock detail.
- Stock charts update range controls and textual summaries together.
- Order entry always requires a review step before a buy or sell mutation.
- Order review shows side, symbol, quantity, type, limit price when relevant,
  estimate, fees, locked-funds impact, warnings, and retry safety.
- Wallet movement and high-impact admin actions require explicit confirmation.
- WebSocket updates do not directly mutate durable financial state; confirmed
  REST responses own authoritative changes.

## Required states

Applicable screens and requests must distinguish loading, success, empty,
validation, denied, unavailable, and failure. Zero, unavailable, delayed, stale,
and not-yet-loaded financial values must remain visually and textually distinct.

Live market surfaces expose freshness or connection status. Pending orders show
reserved funds or locked quantity. Duplicate retries explain that the earlier
request was found and never imply a second execution. Failure states provide a
safe recovery path and redacted diagnostics.

## Accessibility and responsive behavior

Target WCAG 2.1 AA. Every interactive element has an accessible name, role, and
state. Dialog focus is trapped and returned to its invoking control. Errors are
associated with fields and announced. Color is never the only carrier of market,
order, KYC, risk, or alert meaning.

Charts provide nearby textual summaries for OHLC, volume, indicators, and
timestamps. Tables preserve header associations and keyboard access to row
actions. Toasts use polite live regions unless they block the current action.

Desktop supports persistent navigation, multi-panel dashboards, dense tables, and
chart-plus-summary layouts. Tablet layouts stack panels by priority while keeping
controls visible. Mobile supports status, alerts, portfolio, wallet glance, and
simple safeguarded order review; dense tables become stacked or horizontally
scrollable with sticky labels.

Layouts must remain usable at 320 CSS pixels and 200% zoom. Reduced Motion
disables non-essential animation.

## Guardrails

Strong Buy Today and the AI assistant remain informational and non-personalized.
The assistant is read-only and cannot place trades or provide guaranteed advice.
Do not use confetti, streaks, flashing prompts, fear-of-missing-out copy, or
urgency animations. Fees, reserved funds, locked balances, stale data, and
rejection reasons must not be hidden.

## Key journeys

### Controlled first investment

An investor reviews wallet balance, compares market data, inspects a stock with
freshness and textual chart context, adds a watchlist and alert, and later starts
a small limit order. The review surface shows quantity, limit price, estimate,
fees, warnings, and reserved-funds impact before confirmation. Execution then
updates holdings, average cost, available balance, P&L, and the transaction record.

If the quote stream disconnects during review, the order remains intact, the quote
is marked stale, and refresh is required before final confirmation when freshness
is insufficient.

### Admin KYC review

An administrator filters the KYC queue, inspects the user and document context,
and approves or rejects the submission. Rejection requires a reason. The outcome,
actor, and decision context are visible for audit without exposing sensitive
documents beyond the review surface. Failed saves and retries must not permit
duplicate conflicting decisions.

## Open decisions

Prototype screen coverage, binding versus illustrative layouts, dark mode, chart
library split, settlement timeline detail, notification grouping, admin metric
priority, and the extent of mobile order placement remain open design decisions.
