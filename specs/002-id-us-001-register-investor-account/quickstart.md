# Quickstart: Verify ID-US-001 Registration Frontend

From `C:\Stockastic\frontend`:

```powershell
npm.cmd test -- --run tests/integration/identityRegistration.test.js tests/integration/identityRegistrationRecovery.test.js tests/accessibility/identityRegistration.a11y.test.js tests/responsive/identityRegistration.responsive.test.js
npm.cmd run lint
npm.cmd run build
```

For an interactive check, start the frontend with `npm.cmd run dev` and open `/identity/register`. The screen must use the Gateway; a fully interactive registration check additionally requires the existing Gateway, Identity database profile, and policy endpoint to be available. Do not point the browser directly at an Identity service host to bypass an unavailable platform dependency.
