# STORY-ID - Story Title

## User Story

As a [role],
I want [feature],
so that [benefit].

## Scope

Repository:
Module:
Frontend:
Backend:
Database:
External Services:

## Functional Flow

1.
2.
3.

## API Contract

### Endpoint

METHOD /api/path

### Request

```json
{}
```

### Success Response

```json
{}
```

### Error Response

```json
{
  "timestamp": "2026-01-01T00:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "The request contains invalid fields.",
  "fieldErrors": [
    {
      "field": "fieldName",
      "code": "REQUIRED",
      "message": "Field-specific validation message."
    }
  ],
  "correlationId": "correlation-id",
  "retryable": false,
  "details": {}
}
```

Error response requirements:

- `timestamp`: UTC time when the error was generated.
- `status`: HTTP status code.
- `code`: Stable, machine-readable error code.
- `message`: Safe, human-readable message with no secrets or internal details.
- `fieldErrors`: Optional field-level validation errors.
- `correlationId`: Identifier for support and diagnostics.
- `retryable`: Whether the client may safely offer a retry.
- `details`: Optional non-sensitive, contract-approved context.

### Error Cases

- `400 Bad Request`:
- `401 Unauthorized`:
- `403 Forbidden`:
- `404 Not Found`:
- `409 Conflict`:

## Database Changes

- Migration:
- Tables:
- Indexes:
- Seed data:

## Security

- Token or session type:
- Required permissions:
- Ownership rules:

### Authentication and Authorization

- Access classification: [Public / Authenticated / KYC-gated / Admin-only]
- Authentication behavior:
- Authorization behavior:
- Unauthorized behavior:
- Forbidden behavior:

## Acceptance Criteria

- [ ]
- [ ]
- [ ]

## Tests

- Unit tests:
- Integration tests:
- Contract tests:

## Assumptions, Dependencies, and Environment Configuration

### Assumptions

-

### Dependencies

-

### Environment Configuration

- Variable or setting:
- Required value/source:
- Local development behavior:
- Secret handling:

## Out of Scope

-

## Implementation Notes

-
