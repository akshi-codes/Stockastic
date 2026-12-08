# Contract Alignment: ID-US-001 Registration Frontend

This feature consumes, and does not modify, the delivered public Gateway contract.

| Purpose | Method and approved Gateway path | Frontend responsibility |
| --- | --- | --- |
| Create registration | `POST /api/v1/identity/auth/register` | Submit the transient draft and accepted policy-versioned consents once |
| Load required consent versions | `GET /api/v1/identity/auth/registration-policy` | Disable submit while policy is unavailable and show a recoverable state |
| Resolve uncertain result | `GET /api/v1/identity/auth/registration-status` | Check the authoritative outcome before offering a retry |

The client uses the shared Gateway request helper. It does not call an Identity service host directly, add an endpoint, alter route ownership, or persist any response data.

### Outcome handling

| Service outcome | Screen behavior |
| --- | --- |
| Success | Render safe confirmation and next step |
| Field validation or duplicate | Show safe form and field guidance |
| Rate limited | Show the returned retry guidance |
| Unavailable | Show recoverable unavailable state |
| Uncertain | Request registration status before retry |
