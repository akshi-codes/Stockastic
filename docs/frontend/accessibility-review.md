# Accessibility and Responsive Review

**Scope:** Representative Identity, Market Data, Trading, and Portfolio core flows under
FE-SPEC-001. Baseline target is WCAG 2.1 AA in current major Chrome, Edge, Firefox,
and Safari versions.

## Review checklist and evidence

| Area | Acceptance check | Evidence |
|---|---|---|
| Semantics | Landmarks, heading hierarchy, accessible names, and meaningful roles | `coreFlows.a11y.test.js` and keyboard manual pass |
| Keyboard/focus | All controls keyboard reachable, visible non-color focus, logical order, no trap | Shared `FocusManager`, focus token, and manual keyboard pass |
| Forms | Labels, instructions, associated field errors, invalid state, first-error focus | `FormError`, KYC screen, accessibility test |
| Async status | Loading region identified; success/empty/error status announced without misleading values | `AsyncState`, `StateMessage`, `StatusAnnouncement` |
| Contrast/status | Shared text/status roles and focus treatment are not color-only | `tokens.css`, accessibility test, manual contrast review |
| Visual alternatives | Chart/live-price meaning available as text; data widgets retain meaningful labels | Market stock-detail text alternative and manual table/chart review |
| Reflow | 320 CSS pixels, 200% zoom, wrapping labels, reachable primary actions | Responsive test and quickstart manual scenarios |
| Motion | Reduced-motion media rule disables non-essential animation/transition | Shared token CSS and accessibility test |

## Known limitations and owners

- Automated checks are contract/static checks, not a substitute for assistive-technology
  testing with a screen reader. Frontend accessibility owner must run NVDA/VoiceOver
  acceptance before release.
- The current demo market visuals use lightweight presentation markup; final chart/table
  components must preserve the tested text alternative and controlled widget scrolling.
- Contrast must be rechecked after service-owned localized content and final visual assets
  are supplied. Product Design/Frontend owns token changes.
- Browser/device coverage and 200% zoom evidence require the deployed Gateway fixture
  environment. QA owns the cross-browser run; Frontend owns remediation.

**Review status:** Automated contract checks pass locally. Manual keyboard, screen-reader,
browser matrix, and live Gateway fixture checks remain release acceptance activities.

