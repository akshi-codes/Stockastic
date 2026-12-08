# Notification Service Contract

Status: Approved  
Version: v1  
Owner: Notification Service  
Owned schema: `notification_delivery`

## Ownership

Notification owns user notification records, unread counts, delivery state, idempotent event ingestion, read/delete state, and the user notification WebSocket. It does not own the source business facts that caused notifications.

## Public REST and WebSocket Endpoints

| ID | Method | Endpoint | Access | Success |
| --- | --- | --- | --- | --- |
| NT-001 | POST | `/api/v1/notifications/ws-ticket` | Authenticated user | `201` |
| NT-002 | WebSocket | `/api/v1/notifications/ws?ticket={singleUseTicket}` | Valid single-use ticket | Stream |
| NT-003 | GET | `/api/v1/notifications` | Authenticated owner | `200` |
| NT-004 | GET | `/api/v1/notifications/unread-count` | Authenticated owner | `200` |
| NT-005 | POST | `/api/v1/notifications/{notificationId}/read` | Authenticated owner | `200` |
| NT-006 | POST | `/api/v1/notifications/read-all` | Authenticated owner | `200` |
| NT-007 | DELETE | `/api/v1/notifications/{notificationId}` | Authenticated owner | `204` |

Dependent screens must support bounded polling against their owning service until the notification stream is available.

## Internal Event Ingestion

| Producer | Event Families |
| --- | --- |
| Identity | KYC submitted/approved/rejected, account status changed |
| Trading | Order submitted/executed/rejected/cancelled, alert triggered, SIP execution recorded |
| Portfolio | Wallet funded, withdrawal requested/completed, reservation committed, settlement settled |
| Market Data | Price events only where approved for user-owned alerts or display notification scenarios |

Ingestion is idempotent by `eventId` and `schemaVersion`. Notification records must retain source service, source aggregate type, source aggregate ID, category, safe message, created timestamp, read state, and correlation ID.

## WebSocket Message Contract

```json
{
  "type": "notification.created",
  "sequence": 345,
  "notificationId": "uuid",
  "category": "ORDER",
  "message": "Your order was executed.",
  "relatedRecordType": "ORDER",
  "relatedRecordId": "orderId",
  "createdAtUtc": "2026-08-31T10:15:30Z",
  "unreadCount": 4
}
```

Notification payloads contain safe resource IDs and statuses only. They must not include KYC documents, passwords, tokens, OTP values, full PAN/Aadhaar, full bank details, secrets, or unsafe provider payloads.

## Ticket Contract

1. Tickets are created only for authenticated users.
2. Tickets are short-lived, single-use, user-bound, and not valid for REST APIs.
3. A used, expired, malformed, or cross-user ticket rejects the socket connection.

## Verification

- Event ingestion idempotency tests.
- Cross-user notification access denial tests.
- Read/delete state tests.
- WebSocket ticket single-use and expiry tests.
- Sensitive payload redaction tests.
- Polling fallback compatibility tests for dependent screens until WebSocket is live.
