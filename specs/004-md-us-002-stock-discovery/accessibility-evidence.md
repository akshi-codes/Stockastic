# MD-US-002 Accessibility Evidence

## Status

PASS for repository-level accessibility and responsive contract checks; browser-level manual 320 CSS pixel and 200% zoom review remains an environment-dependent follow-up.

## Automated evidence

Command:

```powershell
cd frontend
npm.cmd test -- tests/accessibility/marketDiscovery.a11y.test.js tests/accessibility/marketDiscoveryResponsive.test.jsx tests/unit/features/market/discoveryApi.test.js tests/unit/features/market/discoveryState.test.js tests/responsive/coreFlows.responsive.test.js
```

Result: 5 test files passed, 7 tests passed.

The checks cover semantic form/table/pagination structure, labels and error association, status/alert announcements, visible focus token usage, responsive reflow classes, mobile token coverage, and approved Gateway query serialization.

Additional verification: `npm.cmd run lint` passed and `npm.cmd run build` passed.
