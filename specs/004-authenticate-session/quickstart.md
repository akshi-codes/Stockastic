# Quickstart: Authenticate and Create Session

## Purpose

Use this guide after implementation to validate the ID-US-002 login flow through the same Gateway path used by the browser. It is not an implementation guide and does not replace automated tests.

## Prerequisites

- Java 21 and Maven wrapper/runtime available for the Spring services.
- Node.js dependencies installed for `frontend`.
- A database-backed Identity environment containing at least one active registered account with a known password.
- Gateway configured to route Identity requests and to apply its existing browser CORS policy.
- Authentication signing material and cookie settings supplied through the approved environment configuration; no secret values are committed.

## Focused validation commands

Run the relevant test suites from each component directory:

```powershell
Set-Location C:\Stockastic\services\identity-service
mvn.cmd -o -Djacoco.skip=true test
```

```powershell
Set-Location C:\Stockastic\services\api-gateway
mvn.cmd -o -Djacoco.skip=true test
```

```powershell
Set-Location C:\Stockastic\frontend
npm.cmd run lint
npm.cmd test
npm.cmd run build
```

If the frontend test runner fails to start because of a Windows process-permission error, record the environment failure separately and retain the lint/build evidence; do not misreport it as an application-test pass.

## Browser checks

1. Open `/sign-in` directly and confirm the form exposes identifier and password fields, registration navigation, and no user session by default.
2. Sign in with a valid active account. Confirm the browser receives the protected cookie, the app holds only safe in-memory session state, and the user reaches the allowed requested destination or role default.
3. Navigate from registration to sign-in and confirm the registration success path lands on the same sign-in experience.
4. Try an unknown identifier and a wrong password. Confirm both produce the same generic authentication outcome.
5. Send five unsuccessful attempts for the same normalized identifier and trusted client source within 15 minutes. Confirm the sixth applicable request is temporarily throttled for 15 minutes without affecting another independent client source.
6. Establish two successful sessions for the same account. Revoke or expire one through the supported session lifecycle, then confirm the other remains usable.
7. Inspect browser storage and network data. Confirm no password, refresh token, or raw refresh cookie value is persisted or displayed by application code.
8. Check keyboard-only use, visible focus, associated labels and error text, screen-reader announcements for failure, and narrow/mobile layouts.

## Evidence to retain

| Requirement area | Suggested evidence |
|---|---|
| Login request and response | Focused Identity API/controller/service tests plus browser network capture with secrets redacted. |
| Gateway trust boundary and route | Gateway contract tests showing browser marker stripping and trusted forwarding. |
| Credential throttle | Identity tests for normalization, source isolation, window expiry, and generic failures. |
| Session cookie and parallel sessions | Integration tests plus browser cookie-attribute inspection. |
| Sign-in user experience | Frontend component/flow tests and responsive/accessibility manual checks. |
| Non-regression | Identity, Gateway, frontend lint, test, and build results. |
