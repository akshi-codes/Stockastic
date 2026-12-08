---
name: Stockastic
description: Stockastic-branded responsive web trading and investing simulation interface for investors and administrators.
status: draft
created: 2026-08-31
updated: 2026-08-31
---

# Stockastic Design System

The original BMAD source references are retained in the design handoff. This file
is the repository copy used by the frontend team. Implemented CSS tokens live in
`frontend/src/design/tokens.css` and JavaScript mappings live in
`frontend/src/design/theme.js`.

The canonical brand palette reference, including print values and usage
restrictions, is [`BRAND_COLOURS.md`](./BRAND_COLOURS.md). The implementation
files below expose the same digital HEX palette through CSS variables and
JavaScript semantic mappings; they must not introduce different brand values.

## Token foundation

```yaml
colors:
  brand-red-orange: '#FF5640'
  brand-solid-blue: '#192B37'
  brand-white: '#FFFFFF'
  solid-blue-90: '#30404B'
  solid-blue-80: '#47555F'
  solid-blue-70: '#5E6A73'
  solid-blue-60: '#758087'
  solid-blue-50: '#8C959B'
  solid-blue-40: '#A3AAAF'
  solid-blue-30: '#BABFC3'
  solid-blue-20: '#D1D5D7'
  solid-blue-10: '#E8EAEB'
  surface-base: '#FFFFFF'
  surface-subtle: '#F6F8F9'
  surface-inverse: '#192B37'
  text-primary: '#192B37'
  text-secondary: '#47555F'
  text-muted: '#758087'
  border-subtle: '#D1D5D7'
  focus-ring: '#FF5640'
  positive: '#2D9C5B'
  warning: '#EB9410'
  negative: '#D4403B'
  positive-dark: '#3DD17B'
  warning-dark: '#F99C11'
  negative-dark: '#E84641'
  data-blue: '#5899C4'
  data-orange: '#FF5641'
  data-yellow: '#CF820E'
  data-green: '#30A661'
  data-violet: '#8684BF'
  data-grass-green: '#7B9922'
  data-avocado: '#998F63'
  data-jeans: '#7C94A6'
  data-teal: '#3E9C8F'
  illustration-dark-grey: '#3D4952'
  illustration-medium-blue: '#417191'
  illustration-bright-grey: '#8AA5B8'
  illustration-bright-blue: '#68B5E8'
```

Typography uses a clean system sans-serif stack. Display,
headline, title, body, label, caption, and numeric roles are defined in the
implemented token file.

## Brand and style

Stockastic is an brand-themed trading simulation tool: precise, data-rich, and
calm under financial pressure. The interface should feel like a serious work
surface rather than a promotional finance app. Screens prioritize scan speed,
clear hierarchy, and accountable actions.

Use Solid Blue for navigation, core text, inverse surfaces, and primary actions.
Use white for dense tables, forms, order review, and portfolio data. Use Red
Orange sparingly for focus, selected highlights, and brand emphasis; it is not a
market-loss or sell-state color.

Positive, warning, and negative colors must be paired with text or icons. Data
colors are reserved for charts and comparative visualizations. Financial values
should use the numeric typography role and remain aligned for scanning.

Data colors may be used only for charts, graphs, and other data visualizations.
Illustration colors may be used only inside approved illustrations. Do not use
either palette as general UI or status colors.

## Layout and components

Use the 4px spacing scale and product gutters defined in `tokens.css`. Desktop
layouts may be dense, but each surface needs a stable scanning spine: navigation,
page header, primary content, and a contextual task surface when needed.

Use controlled corners and restrained elevation. Cards and chart panels use
subtle borders and tonal contrast; modal dialogs may use a shadow for blocking
review steps. Avoid decorative stacked cards and speculative, casino-like visual
cues.

Core component roles include primary and accent buttons, data tables, chart
panels, status badges, order review panels, and notification rows. Order review
must make fees, locked funds, warnings, and the authoritative result visible.

## Do and don't

| Do | Don't |
|---|---|
| Use Solid Blue, white, and Solid Blue shades as the dominant system | Build a neon or casino-like trading terminal |
| Use Red Orange sparingly for brand emphasis and focus | Use Red Orange as a market-loss or sell-state color |
| Pair status colors with text or icon meaning | Encode price movement or risk by color alone |
| Keep financial numbers aligned and scannable | Mix typography and spacing in comparable values |
| Make order, wallet, KYC, and admin decisions accountable | Hide fees, locked funds, rejection reasons, or stale data |
