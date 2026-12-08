# Frontend Deployable Contract

Status: Approved  
Version: v1  
Owner: Frontend / Cross-app UX

## Ownership

The frontend owns browser routing, presentation state, forms, client-side validation hints, loading/empty/error/success states, accessibility behavior, responsive behavior, chart presentation, polling/WebSocket subscription management, and client-side report composition.

The frontend does not own durable business state, authorization decisions, financial calculations, KYC decisions, order execution, wallet mutation, holdings mutation, or notification source facts.

## API Consumption Contract

1. Browser REST traffic uses API Gateway `/api/v1` only.
2. Browser code never calls `/internal/v1` routes.
3. Durable mutations are confirmed by owning-service REST responses before updating durable UI state.
4. WebSocket payloads may update displayed quotes and notifications only; they must not trigger orders, wallet mutations, KYC decisions, alert execution, auto-sell execution, or SIP execution.
5. The frontend treats server errors through the common error envelope and displays safe actionable messages.
6. The frontend sends `Idempotency-Key` UUIDs for every documented idempotent command and does not reuse a key for a different payload.
7. The frontend does not store passwords, access tokens, refresh tokens, OTP values, full KYC document data, full PAN/Aadhaar, or full bank account numbers in persistent browser state.

## State Contract

| State Area | Allowed Client Cache | Server Source of Truth |
| --- | --- | --- |
| Auth/session | Current user display context, route state, refresh outcome | Identity |
| Market | Fetched stocks, filters, chart range, visible subscription set | Market Data |
| Trading | Form drafts, order preview result, list filters | Trading |
| Portfolio | Fetched wallet/holdings/report inputs, view preferences | Portfolio |
| Notifications | Unread count, list filters, last received socket sequence | Notification |
| Market AI | Conversation UI state and returned references | Market AI plus source services |

## Required UI States

Every feature route must define loading, empty, success, partial/unavailable where applicable, validation failure, authorization failure, dependency failure, and retry/reconnect states.

## Accessibility and Brand Contract

1. Core flows target WCAG 2.1 AA.
2. Inputs have accessible names, announced errors, keyboard support, and focus management.
3. Charts provide text alternatives or tabular summaries for critical values.
4. UI implementation follows Stockastic Brand Assets, `BRAND_COLOURS.md`, and the configured sans-serif font stack.
5. Protected content remains inaccessible by direct URL when unauthenticated or unauthorized.

## WebSocket Client Contract

| Channel | Required Client Behavior |
| --- | --- |
| Market price stream | Use one multiplexed connection for distinct visible stock IDs where applicable; avoid duplicate subscriptions; release unused subscriptions; show connected/reconnecting/disconnected/stale states; fall back to polling/refresh. |
| Notification stream | Request short-lived single-use ticket through REST; connect only with ticket; show live unread-count/list updates; fall back to bounded polling. |

## Verification

- Protected route tests for unauthenticated and unauthorized users.
- API client tests for `Idempotency-Key`, correlation handling where exposed, and common error envelope display.
- WebSocket subscription lifecycle and fallback tests.
- Accessibility checks for core forms, tables, navigation, modals, and charts.
- Responsive smoke checks for current Chrome, Edge, Firefox, Safari-class desktop/mobile viewports.
