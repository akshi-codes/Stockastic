# Frontend Evidence Matrix

This matrix is the release evidence index for FE-SPEC-001. Automated artifacts are
run from `frontend/` with `npm test`, `npm run lint`, and `npm run build`; manual and
handoff artifacts are repeatable using the [quickstart](../../specs/001-frontend-integration-contract/quickstart.md).

## Functional requirements

| Requirement | Evidence type | Artifact / acceptance signal |
|---|---|---|
| FR-001 | Handoff | Four domain notes in `handoffs/` and the acceptance matrix |
| FR-002 | Handoff | Required owner, journeys, fixtures, Gateway, UX, evidence, limitations, and contact fields in each handoff |
| FR-003 | Contract / integration | `gatewayCapabilityMapping.test.js`, `safetyEvidence.test.js`, and Gateway-only adapter source checks |
| FR-004 | Contract | `capabilityRegistry.js` and `versionCompatibility.test.js` verify owner, route, path, version, window, replacement, and error metadata |
| FR-005 | Contract | `gatewayCapabilityMapping.test.js` verifies all four `/api/v1/{domain}` groups and baseline capabilities |
| FR-006 | Integration | `routeRegistry.js` and `routeAndSession.test.js` verify owner, visibility, authorization, and fallback outcomes |
| FR-007 | Integration / manual | Canonical route registry, alias metadata, and deep-link scenarios in quickstart |
| FR-008 | Unit | `stateBoundaries.test.js` verifies the Redux persistence allowlist and in-memory domain boundary |
| FR-009 | Unit / manual | Feature screen-local drafts, tabs, dialogs, and request state; review in the accessibility/responsive pass |
| FR-010 | Integration | `safetyEvidence.test.js`, `redaction.js`, cookie-session Gateway client, and no-sensitive-persistence assertions |
| FR-011 | Integration | `routeAndSession.test.js` and `SessionBootstrap.jsx` session lifecycle evidence |
| FR-012 | Integration | `routeAndSession.test.js` safe return destination, sign-out clearing, and protected-route evidence |
| FR-013 | Integration | `mutationSafety.test.js` pending guard and no-automatic-replay lifecycle assertions |
| FR-014 | Integration | `domainUxStates.test.js` plus shared `AsyncState`/`StateMessage` seven-outcome primitives |
| FR-015 | Unit / manual | Domain state models, freshness/value meaning helpers, and timezone-labeled market rendering |
| FR-016 | Accessibility / responsive | Shared token CSS/theme and `coreFlows.a11y.test.js` / `coreFlows.responsive.test.js` |
| FR-017 | Responsive | `coreFlows.responsive.test.js` and the 320px/200% zoom manual scenarios in quickstart |
| FR-018 | Accessibility | `coreFlows.a11y.test.js` covers semantics, focus, errors, status, contrast, reduced motion, zoom, and text alternatives |
| FR-019 | Integration | `mutationSafety.test.js` and Trading order review/confirmation/authoritative-result UI |
| FR-020 | Contract / integration / manual | This matrix, all automated suites, handoff evidence, and quickstart validation sequence |
| FR-021 | Handoff | `handoffAcceptance.test.js` rejects missing required handoff fields and records limitations |

## Success criteria

| Success criterion | Evidence type | Artifact / acceptance signal |
|---|---|---|
| SC-001 | Handoff | Four accepted handoff notes and `handoffAcceptance.test.js` |
| SC-002 | Contract / integration | Gateway path contract and `safetyEvidence.test.js` direct-service scan |
| SC-003 | Integration | Route registry ownership and `routeAndSession.test.js` direct-navigation scenarios |
| SC-004 | Integration | `domainUxStates.test.js` and shared seven-state rendering primitives |
| SC-005 | Accessibility | `coreFlows.a11y.test.js` semantic/focus/form-error checks plus keyboard manual pass |
| SC-006 | Responsive | `coreFlows.responsive.test.js` plus 320px and 200% zoom manual evidence |
| SC-007 | Integration / safety | Session privacy tests, redaction checks, and rejected-refresh scenarios |
| SC-008 | Handoff / contract | Route registry, capability registry, acceptance matrix, and this matrix |
| SC-009 | Automated / manual | Clean-environment quickstart, test/lint/build commands, and documented limitations |

Known limitations and owner follow-ups are recorded in the domain handoffs and the
frontend review records; this matrix does not replace service-owned contract approval.

## Phase 7 validation run

**Run date:** 2026-08-25  
**Environment:** frontend/, Node/npm dependencies installed, no deployed Gateway fixture.

| Quickstart portion | Result | Evidence / limitation |
|---|---|---|
| Automated unit, integration, contract, accessibility, and responsive checks | PASS — 11 test files, 30 tests | npm test |
| Static quality checks | PASS | npm run lint |
| Production packaging | PASS | npm run build |
| Route/session, privacy, and Gateway-only fixture execution | PARTIAL | Contract/integration suites pass; live Gateway and browser fixture acceptance was not available in this repository-only run |
| Cookie attributes, cross-tab browser invalidation, keyboard/screen-reader, 320px, and 200% zoom manual evidence | PENDING RELEASE GATE | Requires deployed Gateway fixtures and supported browsers; owners and limitations are recorded in security-review.md and accessibility-review.md |
| Service-owned audit and authoritative outcome evidence | PENDING SERVICE HANDOFF | Identity/Gateway Security, Trading, and Portfolio owners must attach service evidence per audit-boundary.md |

The automated PASS results do not waive the Gateway, browser, or service-owner release
gates. The remaining limitations have named owners and follow-up decisions in the
linked review records.

## PF-US-001 conditional wallet evidence

The Portfolio wallet view remains gated until Portfolio publishes the approved versioned
read response schema, authorization behavior, empty semantics, availability/freshness
semantics, and safe error mapping. No evidence may invent Portfolio response fields.

| PF-US-001 requirement | Evidence | Acceptance signal |
|---|---|---|
| Gateway-only wallet access | `frontend/tests/contract/gatewayCapabilityMapping.test.js`, `frontend/tests/contract/portfolioWalletGate.test.js`, `frontend/tests/integration/safetyEvidence.test.js` | Only the mapped `/api/v1/portfolio/wallet` capability is eligible after approval; internal account-wallet access is absent. |
| Schema gate and owner authority | `frontend/src/features/portfolio/api.js`, `frontend/src/features/portfolio/state.js`, `frontend/src/features/portfolio/screens/WalletScreen.jsx` | No wallet request or field-level rendering occurs while the Portfolio schema gate is closed. |
| Required wallet meanings | `frontend/tests/integration/domainUxStates.test.js` and shared feedback primitives | Loading, success, empty, validation, denied, unavailable, failure, zero, delayed, stale, and not-yet-loaded meanings remain distinct. |
| Privacy and mutation safety | `frontend/tests/unit/stateBoundaries.test.js`, `frontend/tests/integration/mutationSafety.test.js` | Wallet data is ephemeral; no browser creation, repair, mutation, or unsafe replay is present. |
| Accessibility and responsive behavior | `frontend/tests/accessibility/coreFlows.a11y.test.js`, `frontend/tests/responsive/coreFlows.responsive.test.js` | Semantic status, focus, announcements, non-color cues, reduced motion, 320 CSS pixel, and 200% zoom requirements are covered. |
