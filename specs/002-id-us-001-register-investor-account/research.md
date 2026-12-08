# Research: ID-US-001 Registration Frontend

## Decision: Preserve the Gateway adapter

**Decision**: Keep `identityApi` as the sole registration transport and retain its approved `/api/v1/identity/auth/*` paths.

**Rationale**: Frontend guidance requires browser traffic to use the API Gateway. The backend contract has already been delivered, so a client-side rewrite or direct Identity host would create contract drift.

## Decision: Local checks are limited to presence and consent

**Decision**: Block only missing required values and missing required consent locally; send format, password-policy, uniqueness, and policy-validity decisions to Identity.

**Rationale**: This provides immediate correction without duplicating the service’s authoritative business rules.

## Decision: Consent payload is derived, never inferred

**Decision**: Add a consent record only when its matching checkbox is accepted and use the current version returned by registration policy.

**Rationale**: Prevents an unchecked consent from being submitted and avoids hard-coded policy versions.

## Decision: Reuse shared primitives

**Decision**: Use existing Button, Input, Label, Checkbox, AsyncState, and FormError components.

**Rationale**: They preserve established Stockastic styling and accessibility behavior without introducing a feature-local design system.

## Decision: Keep recovery status-first

**Decision**: For uncertain outcomes, retain the existing status lookup before re-enabling normal submission.

**Rationale**: It avoids presenting a blind retry after a request may already have created an account.
