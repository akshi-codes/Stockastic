# Frontend Data Model: ID-US-001

## Registration draft

| Field | Lifetime | Handling |
| --- | --- | --- |
| `email`, `mobile`, `fullName` | Component memory until navigation or refresh | Sent only on explicit submit |
| `password` | Component memory until navigation or refresh | Sent only on explicit submit; never rendered after submit or persisted |
| `termsAccepted`, `privacyAccepted` | Component memory until navigation or refresh | Controls whether a consent record is included |

## Registration policy

The service provides required document versions. The screen holds the current policy in memory and disables submission until both versions are available.

## Registration outcome

The screen tracks `loading`, `success`, `validation`, `rateLimited`, `unavailable`, and `uncertain`. A receipt is safe display data only; it must not contain credentials, tokens, or private account details.

## Boundaries

The frontend creates no durable business entity. Identity owns investor accounts, credentials, consent records, lifecycle status, and KYC state.
