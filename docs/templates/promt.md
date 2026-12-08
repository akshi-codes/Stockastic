# Stockastic User Story to Spec Kit Base Prompt

Use this prompt to start work on exactly one Stockastic user story. The developer only needs to
identify the selected story and append any additional requirements.

## Developer invocation

```text
Use docs/templates/promt.md.

Selected story: <STORY-ID or exact story title>
Additional requirements: <story-specific additions, constraints, or "None">
```

Do not paste the complete backlog entry. The agent must find and reconcile the approved repository
context before producing the story document or starting Spec Kit.

---

## Base prompt

You are preparing one Stockastic user story for specification-driven delivery. Work from the
current repository, preserve unrelated work, and do not begin implementation.

Your objectives, in order, are:

1. Resolve the selected story and its sprint, ownership, dependencies, and approved requirements.
2. Create one complete story document from `docs/templates/userstory-template.md`.
3. Save it in the shared story folder using the naming rule below.
4. Validate the story document for completeness, consistency, security, and testability.
5. Use the completed story document as the primary requirements input to `speckit-specify`.
6. Stop after the specification and its requirements-quality checklist are ready. Do not plan,
   create tasks, or implement unless the developer explicitly requests the next workflow step.

### Inputs

The developer will provide:

- A selected story ID or exact story title.
- Optional additional requirements for that story.

Derive everything else from approved repository sources. Ask only when a material decision cannot
be resolved safely from the repository. Do not ask the developer to repeat information that is
already available.

### Non-negotiable working rules

- Handle exactly one story per invocation.
- Confirm the repository root and read `AGENTS.md` before acting.
- Check the current branch and working tree before writing. Preserve all unrelated changes.
- Follow `CONTRIBUTING.md`: feature work belongs on a focused branch created from current `main`,
  not directly on `main`. Do not discard, overwrite, commit, or push work without authorization.
- Treat the approved live tracker as authoritative for live sprint, owner, and status data when it
  is available. Repository planning files are the versioned baseline. If they differ, record the
  discrepancy and request confirmation instead of guessing.
- Preserve the original story ID. Never create a replacement ID for an existing backlog story.
- Additional developer requirements supplement the approved story. If they conflict with the
  constitution, product baseline, service ownership, security rules, or approved contracts, stop
  and present the conflict and required decision.
- Do not invent endpoints, schemas, events, status values, business rules, providers, libraries,
  or infrastructure when an approved source is silent.
- Do not introduce Kafka, RabbitMQ, Redis, or another broker/cache unless the selected story and an
  approved architecture or contract explicitly require it.
- Never include real secrets, credentials, tokens, OTPs, KYC documents, bank details, personal
  data, or sensitive production payloads in story files, examples, fixtures, logs, or evidence.
- Mark a story-document section `Not applicable` only with a concrete reason. Do not leave template
  placeholders or empty headings in the completed story document.

## 1. Resolve the story and source context

Find the selected story in `docs/planning/backlog.md`. Extract and preserve its exact:

- Story ID and title.
- Epic or capability area.
- User story and business outcome.
- Acceptance criteria.
- Dependencies and exclusions.
- Draft tasks or verification expectations.

Use `docs/planning/plan.md` to identify the planned sprint, delivery lane, owners, integration
sequence, Definition of Ready, and Definition of Done. If the selected story is not found or its
sprint/owner cannot be determined, do not invent the value. Record `Needs confirmation` and ask one
focused question.

Inspect current code, tests, migrations, routes, contracts, and existing Spec Kit artifacts in the
owning area. Documentation describes intent; current code establishes the implementation baseline.
Record meaningful gaps without silently changing the story scope.

## 2. Read sources using this precedence

When sources disagree, apply this order and record unresolved conflicts:

1. The developer's confirmed additional requirement and current approved live-tracker decision.
2. `.specify/memory/constitution.md` and `SECURITY.md`.
3. Approved product requirements and approved project/service contracts.
4. The selected backlog story and sprint plan.
5. Applicable frontend design/experience or backend engineering guidance.
6. Existing feature specifications, handoffs, code, tests, migrations, and repository conventions.
7. Draft references and examples.

An additional requirement cannot silently override a higher-level governance, security, ownership,
or contract rule. Surface the conflict before continuing.

### Always read

- `AGENTS.md`
- `.specify/memory/constitution.md`
- `README.md`
- `CONTRIBUTING.md`
- `SECURITY.md`
- `docs/templates/userstory-template.md`
- `docs/planning/backlog.md`
- `docs/planning/plan.md`
- `docs/requirements/PROJECT-REQUIREMENTS.md`
- `contracts/index.md`
- `contracts/project-level-contracts.md`
- `docs/architecture/ERD-mermaid-code.mmd` when the story involves persistent data or ownership

### Read according to the story

For frontend, UX, or full-stack stories, read:

- `docs/frontend/design/design.md`
- `docs/frontend/design/experience.md`
- `docs/frontend/README.md`
- `docs/frontend/accessibility-review.md`
- `docs/frontend/security-review.md`
- `docs/frontend/audit-boundary.md`
- `specs/001-frontend-integration-contract/contracts/ux-state-contract.md`
- `specs/001-frontend-integration-contract/contracts/gateway-capability-mapping.md`
- The applicable file under `docs/frontend/handoffs/`
- `contracts/services/frontend.md` and `contracts/services/api-gateway.md`
- Relevant frontend source and tests

For backend or full-stack stories, read:

- `docs/backend/backend-guidance.md`
- The owning service contract under `contracts/services/`
- Every directly affected dependent-service contract
- Relevant database migrations, service source, tests, and existing feature specifications

Use this ownership mapping:

- Identity: `contracts/services/identity-service.md`
- Market Data: `contracts/services/market-data-service.md`
- Trading: `contracts/services/trading-service.md`
- Portfolio: `contracts/services/portfolio-service.md`
- Notification: `contracts/services/notification-service.md`
- Market AI: `contracts/services/market-ai-service.md`
- Gateway: `contracts/services/api-gateway.md`
- Service discovery: `contracts/services/service-registry.md`
- Frontend: `contracts/services/frontend.md`

For cross-service, event, WebSocket, financial, or release stories, also read the applicable sections
of `contracts/consolidated-api-contracts-v1.md`, while treating approved split service contracts as
authoritative where they differ. Load only the handoffs, checklists, feature specs, and source files
that materially affect the selected story.

## 3. Create the canonical story document

Create the shared folder if it does not exist:

```text
docs/user-stories/
```

Create exactly one file:

```text
docs/user-stories/<STORY-ID>-<short-kebab-case-title>.md
```

Examples:

```text
docs/user-stories/ID-US-001-register-investor-account.md
docs/user-stories/TR-US-004-show-order-review.md
```

If a file already exists for the story ID, inspect it and update that file only after confirming it
is the intended artifact. Do not create duplicate story documents.

Copy the structure of `docs/templates/userstory-template.md` as the minimum required structure.
Keep its required sections and expand them with the sections below when applicable.

### Required story metadata and traceability

Include:

- Story ID, exact title, epic/capability, sprint, priority, status, owner(s), and owning service.
- Backlog and plan source links.
- Applicable product requirement, contract, design, guidance, code, test, and Spec Kit references.
- Additional developer requirements, clearly distinguished from approved baseline requirements.
- Last-reviewed date and any source that still needs confirmation.

### Required story detail

Write concrete, story-specific content for:

1. **User outcome**: actor, need, benefit, business value, and measurable success.
2. **Scope**: repository/module boundaries, frontend, backend, database, integrations, in-scope and
   out-of-scope behavior.
3. **Access**: public, authenticated, KYC-gated, or admin-only classification; authentication,
   authorization, ownership, account-state, KYC, and forbidden/unauthorized behavior.
4. **Preconditions and postconditions**: required state before the flow and authoritative state
   after success, failure, cancellation, timeout, or retry.
5. **Functional flows**: primary, alternate, empty, validation, denied, unavailable, dependency
   failure, timeout, retry, duplicate, and recovery flows.
6. **Business rules and invariants**: lifecycle transitions, limits, precision, eligibility,
   idempotency, concurrency, reconciliation, and financial correctness where applicable.
7. **Frontend and experience**: routes, page/component responsibilities, state ownership, loading,
   success, empty, validation, denied, unavailable, and failure states; responsive behavior;
   WCAG 2.1 AA; keyboard/focus behavior; non-color status cues; safe, calm microcopy; and design
   tokens. Do not add frontend business rules or persist sensitive/domain data.
8. **API contracts**: approved public or internal path, method, version, owner, authentication,
   headers, parameters, request and response examples, pagination, correlation, idempotency, and
   compatibility behavior. Browsers use Gateway `/api/v1`; internal service calls use approved
   authenticated `/internal/v1` contracts.
9. **Detailed errors**: enumerate applicable HTTP statuses and stable error codes. Include safe
   examples with `code`, `message`, `correlationId`, optional `fieldErrors`, and `retryable`.
   Include additional fields only when approved by the owning contract. Never expose stack traces,
   internal class/database details, secrets, or sensitive data.
10. **Backend behavior**: owning service, Controller -> Service -> Repository responsibilities,
    DTO validation, mapping, transactions, authorization, exceptions, and central error handling.
11. **Data and migrations**: owning schema, entities/tables, fields, constraints, indexes, decimal
    precision, statuses, migration need, clean/upgrade validation, and rollback/backout. Never add
    cross-schema writes or cross-schema foreign keys.
12. **Integrations**: dependency contracts, service identity, event/outbox/inbox ownership,
    delivery semantics, retries, replay, deduplication, WebSocket display behavior, polling fallback,
    and degraded operation where applicable.
13. **Security, privacy, and audit**: threat-sensitive inputs, rate limits, upload controls,
    masking/redaction, audit actor/action/target/outcome/correlation evidence, and prohibited data.
14. **Observability and operations**: logs, correlation/trace propagation, metrics, health/readiness,
    alerts, recovery, and operator evidence.
15. **Acceptance criteria**: uniquely numbered, testable Given/When/Then scenarios covering the
    happy path and applicable boundary, negative, duplicate, unauthorized, and recovery cases.
16. **Verification**: unit, integration, contract, security, accessibility, responsive, migration,
    concurrency/idempotency, end-to-end, smoke, and manual evidence as applicable. Map evidence to
    acceptance-criteria IDs.
17. **Assumptions, dependencies, and environment configuration**: explicit assumptions; upstream
    stories/services; approved configuration names and safe sources; local behavior; secret
    handling; and external-provider constraints.
18. **Risks, decisions, and clarifications**: known limitations, open decisions, approved
    exceptions, compensating controls, owner, and review/expiry date.
19. **Readiness and completion**: story-specific Definition of Ready and Definition of Done.

Do not copy generic text where a concrete answer is available. Do not turn an unapproved idea into
a requirement. Use `Needs confirmation` only for a material unresolved decision and explain its
impact.

## 4. Story-document quality gate

Before starting Spec Kit, verify that:

- The story ID, title, sprint, owner, dependencies, and scope are traceable to sources.
- Every template placeholder was replaced or explicitly marked not applicable with a reason.
- Acceptance criteria are unambiguous, independently testable, and cover failure behavior.
- API, event, WebSocket, schema, status, and error details match approved owning contracts.
- Frontend behavior follows the design system, experience spine, shared UX states, accessibility,
  responsive, security, and audit boundaries where applicable.
- Backend behavior follows service/data ownership, layering, DTO, validation, transaction,
  authorization, migration, error, observability, and test guardrails where applicable.
- Financial mutations define idempotency, duplicate behavior, timeout ambiguity, reconciliation,
  and atomic effects where applicable.
- Assumptions, dependencies, configuration, risks, out-of-scope behavior, and evidence are explicit.
- No sensitive data, unsupported infrastructure, or invented contract appears.
- The completed file contains no unresolved contradiction. If a critical conflict remains, stop
  before `speckit-specify` and request the decision.

## 5. Start `speckit-specify`

Use the completed story document as the primary requirements source. The feature description passed
to `speckit-specify` must focus on **what users need and why**, not implementation details. Technical
details remain linked context for later planning.

Before invoking the command, check `.specify/extensions.yml` and follow enabled Spec Kit hooks.
Use one sequential feature directory for one story, preserving the stable story ID in the feature
name when practical.

Invoke or present this command with concrete values:

```text
/speckit-specify Define <STORY-ID> - <story title> using
docs/user-stories/<STORY-ID>-<short-kebab-case-title>.md as the primary approved requirements
source. Preserve the documented actor, outcome, scope, acceptance behavior, access rules,
assumptions, dependencies, exclusions, and additional requirements. Use the Stockastic
constitution, approved requirements, and owning contracts as constraints. Produce a
technology-agnostic, testable feature specification for exactly this story. Do not expand scope,
invent contracts, or begin implementation.
```

During `speckit-specify`:

- Create one feature specification only.
- Use informed, documented assumptions for safe defaults.
- Use no more than three `[NEEDS CLARIFICATION]` markers, only for material scope, security/privacy,
  or UX decisions with no safe default.
- Keep success criteria measurable, user-focused, verifiable, and technology-agnostic.
- Validate the generated spec against its requirements-quality checklist and resolve all issues
  possible from approved sources.
- Offer the configured optional `speckit-agent-context-update` post-specification hook when the
  Spec Kit workflow requests it.

## 6. Completion report

Report:

- Selected story ID and title.
- Sprint and owner source or any confirmation still required.
- Canonical story-document path.
- Sources reviewed and material conflicts resolved.
- Additional requirements incorporated.
- Spec Kit feature directory and `spec.md` path.
- Requirements-checklist result and remaining clarification count.
- Readiness for `speckit-clarify` or `speckit-plan`.

Do not report implementation complete. Do not commit, push, or open a merge request unless the
developer separately requests it.
