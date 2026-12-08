# Contract: Frontend Session Recovery

## Authority and storage boundaries

The browser is never authoritative for authentication. On every application load, protected access is restored only after Gateway returns a successful `/me`. Access tokens exist only in JavaScript memory. Refresh credentials remain inaccessible in the protected cookie. Authentication status, user data, tokens, refresh results, and cross-tab messages must not be persisted in Redux persistence, localStorage, sessionStorage, IndexedDB, URLs, or analytics.

## Session states

| State | Meaning | Protected route behavior |
|---|---|---|
| `bootstrapping` | Authoritative session check is in progress. | Render the existing stable loading state; do not show protected content. |
| `anonymous` | No recoverable browser session was found. | Redirect to sign-in with the existing safe return destination. |
| `authenticated` | `/me` confirmed a current allowed user. | Render protected content. |
| `expired` | Refresh is terminally invalid or a refreshed read returned `401` again. | Use the existing expired-session recovery UI. |
| `revoked` | Current authenticated identity is denied or invalidated. | Use the existing revoked/denied UI; do not refresh. |
| `unavailable` | Session truth cannot be established because of technical failure. | Use the existing unavailable UI; do not claim authentication. |
| `signed-out` | User-initiated invalidation won. | Redirect to sign-in; late async success cannot restore the session. |

`authenticated` is entered only with normalized current-user data from `/me`; a refresh response alone is insufficient.

## Startup flow

1. Initialize the store to `bootstrapping`, regardless of any previous browser state. A hard reload has no access token because tokens are memory-only; the pre-existing-token path applies only when application startup/remount occurs within the same JavaScript lifetime.
2. Run one module-level bootstrap promise/generation even when React Strict Mode invokes effects more than once.
3. Call `GET /api/v1/identity/me` with the in-memory access token if available.
4. On `200`, normalize the flat current-user response and enter `authenticated`.
5. On `401`, enter the coordinated refresh flow once, then replay only this GET with a fresh Authorization header.
6. On replayed `/me` `200`, enter `authenticated`; on repeated `401`, enter `expired` and clear session state.
7. Map `/me` `403` to the established denied/revoked state and `5xx`/network/malformed data to unavailable. These statuses do not trigger refresh. A repeated `401` or terminal refresh rejection on a protected route redirects once to sign-in; a public route remains usable.

## Runtime `401` recovery and replay

| Original method | Automatic refresh | Automatic replay |
|---|---:|---:|
| `GET` | Once | Once |
| `HEAD` | Once | Once |
| `OPTIONS` | Once | Once |
| `POST` | No | No |
| `PUT` | No | No |
| `PATCH` | No | No |
| `DELETE` | No | No |

Additional rules:

- Only `401` initiates recovery. `403`, `404`, `429`, malformed responses, network failure, and `5xx` do not.
- Same-tab callers share one in-flight refresh promise.
- Mark the failed request as already replayed before dispatch. A second `401` is terminal.
- Remove any stale `Authorization` property from the copied Axios request, including common and method header bags, before replay so the interceptor attaches the current in-memory token.
- Never replay a mutation automatically. Its owning feature decides idempotency and reconciliation.
- A timed-out, disconnected, aborted, or unreadable refresh response is ambiguous: clear local state and require fresh sign-in without retrying refresh.

## Cross-tab coordination protocol

Use one same-origin Web Lock named `stockastic:session-refresh` and one Broadcast Channel named `stockastic:session`. No library or persistent lease is introduced.

1. A tab receiving an eligible `401` announces `refresh-started` and requests the lock.
2. The lock holder rechecks whether a newer successful generation was already observed. If not, it sends the sole refresh request.
3. On success, the leader stores the access token in memory and broadcasts `refresh-succeeded` with a request ID, generation, short-lived access token, and timestamp.
4. Waiting tabs accept the token only in memory, then validate `/me` before entering `authenticated` or replaying protected UI work.
5. On terminal or ambiguous failure, the leader broadcasts `refresh-failed`; all tabs clear local session state.
6. Sign-out or account invalidation broadcasts `session-invalidated`, increments the local generation, and wins over every older in-flight result.

When either required coordination API is unavailable, recovery fails closed and asks the user to sign in rather than allowing independent tabs to present the same strict single-use credential. Leader closure, sign-out, channel loss, or bounded-wait timeout has the same fail-closed result in every waiting tab; no waiter starts a replacement refresh.

## Message shape

```json
{
  "type": "refresh-succeeded",
  "requestId": "browser-generated-nonce",
  "generation": 4,
  "accessToken": "<memory-only JWT>",
  "occurredAt": 1790280000000
}
```

`accessToken` exists only for `refresh-succeeded`. Messages must never include the refresh cookie, token hash, password, user-sensitive form data, or a server refresh-session identifier. Receivers reject messages with an unsupported type, invalid shape, stale generation, or expired waiting window.

## Race and lifecycle rules

- A monotonic generation identifies the currently valid recovery lifecycle.
- Logout/invalidation increments the generation before clearing state.
- Every async completion compares its captured generation before writing the token or Redux state.
- Closing a tab releases its Web Lock automatically; channel listeners and timers are removed on teardown.
- A waiting tab has a bounded timeout. Timeout is an ambiguous failure and ends signed out.
- Route return destinations continue to pass through the existing safe-return validation.
- A safe return destination is a normalized relative application path. Reject absolute URLs, protocol-relative values, alternate origins, unsafe schemes, and invalid paths; use the default authenticated destination instead.
- If browser policy prevents the refresh cookie from being sent, the generic missing-credential `401` is terminal and the browser requires sign-in rather than classifying Identity as unavailable.

## UI and accessibility

- Keep existing route, login, registration, and authentication visuals unchanged except where existing session feedback must display the established loading, expired, revoked, denied, or unavailable state.
- Loading and recovery feedback must have stable dimensions and must not expose protected content briefly.
- Dynamic status uses the existing accessible live-region conventions; focus remains predictable and keyboard navigation is unchanged.
- No new toast is required for routine bootstrap. A terminal runtime expiry may use the existing feedback primitive if it does not replace the visible recovery action.

## Required evidence

- Reload with valid access token.
- Reload with expired access token and valid refresh cookie.
- Duplicate Strict Mode startup effects produce one logical bootstrap.
- A burst of same-tab safe reads produces one refresh and one replay per request.
- Two tabs with simultaneous `401` responses produce one refresh and both validate `/me`.
- Stale Authorization is absent from replay.
- `403`, `404`, `429`, network failure, malformed response, and `5xx` do not refresh.
- A successful `/me` hydration does not bypass current authorization on later protected requests; downstream role, account, KYC, and resource checks remain authoritative and their denials are honored without refresh.
- Mutations are never replayed.
- Logout while refresh is in flight cannot re-authenticate the browser.
- No auth status or credential appears in persisted browser storage.
