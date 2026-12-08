# Stockastic parallel sprint execution plan

Version: 3\.1<br>Updated: 2026\-09\-21<br>Sprint length: 3 weeks<br>Team: 8 developers<br>Planning baseline: active Miro ERD, `PROJECT\-REQUIREMENTS\.md`, `epics\.md`, `low\-level\-architecture\.png`, and Revised JIRA Backlog v3

## Outcome and revised strategy

Identity, Market Data, Trading, and Portfolio start together and continue as parallel vertical lanes\. Sprint 0 is a real delivery\-foundation sprint: the team creates the Git repository and collaboration controls, initializes Spec Kit, ratifies the project constitution, and produces service\-specific specification packages before feature implementation begins\.

Each service pair also produces the simplest usable frontend needed to demonstrate its own API and database operations\. These service demo UIs are temporary development and acceptance harnesses, not additional production applications\. They must use Gateway routes and approved contracts and must never access a database directly\.

After all four service demos are available, Akshay, Aparna, and Pallav take over the main React frontend\. They consolidate the demonstrations into one application, normalize routing and Redux boundaries, establish a consistent design system, improve accessibility and responsive behavior, and replace service\-specific UX inconsistencies\. Service pairs continue to own their APIs and assist with defects or contract corrections\.

The approved Market Data flow uses finalized five-minute candles in PostgreSQL and a
rebuildable Redis active-display candle for selected-stock live updates. It also
defines separate browser display subscriptions and Trading execution subscriptions
over one shared provider WebSocket connection. The plan therefore covers bounded
provider scheduling, finalized-candle persistence, Redis cache/coordination recovery,
indicator/ranking rebuilds, Gateway-only display delivery, and authenticated
low-latency execution-price delivery that continues without browser viewers.

The implementation order for Market Data integration is: contract decisions, schema
and package foundation, provider adapter, shared provider subscriptions, authenticated
Trading execution stream, Redis snapshot recovery, finalized-candle outbox, indicators
and rankings, then tests. Database foundation creation and dedicated feature-package
implementation remain future implementation work.

Detailed work is tracked in the Miro table [Revised JIRA Backlog — v3](https://miro.com/app/board/uXjVH0pvbWE=/?moveToWidget=3458764681359658844)\. Every row contains a `Done` checkbox cell\. Change `☐` to `☑` only when the Definition of Done is satisfied\.

## Version 3 changes

*[Table](https://miro.com/app/board/uXjVH0pvbWE=/?moveToWidget=3458764681360515514&cot=14)*

| Change | Planning response |
| --- | --- |
| Approved Market Data flow separates finalized candles from active display state | MD\-US\-016 now covers Redis active-display candle state; MD\-US\-017 covers finalized five-minute candle persistence and recovery |
| Updated Market Data flow separates browser display from Trading execution monitoring | MD\-US\-018/019 cover shared provider subscriptions and authenticated execution delivery; TR\-US\-023/024 cover Trading registration, evaluation, and idempotency |
| Repository does not yet exist | Added PLAT\-014 to create Git, remote collaboration rules, protection, ownership, templates, ignore rules, and secure bootstrap |
| Spec\-driven development is required | Added SPEC\-US\-001 plus Identity, Market, Trading, Portfolio, and Frontend specification stories |
| Every developer must demonstrate their service | Added ID\-DEMO\-001, MD\-DEMO\-001, TR\-DEMO\-001, and PF\-DEMO\-001 |
| Main frontend team takes over after demonstrations | Added FE\-US\-000 as the consolidation and normalization gate |
| Dependencies must be explicit | Preserved and extended the Dependencies cell on every affected row |
| Work needs a completion control | Added an unchecked Done cell to all backlog rows |
| Pallav was assigned to Portfolio\-only UI stories | Portfolio\-only ownership is returned to Chaitanya and Aishwarya; Pallav joins only shared frontend or genuine Trading/Portfolio integration work |

## Resource ownership matrix

*[Table](https://miro.com/app/board/uXjVH0pvbWE=/?moveToWidget=3458764681360515515&cot=14)*

| Lane | Developers | Backend and database ownership | Basic service demo UI split | Main frontend responsibility |
| --- | --- | --- | --- | --- |
| Identity \+ Eureka | Akshay, Naveen | Identity schema, authentication, refresh sessions, profile, KYC, admin users, Eureka and Gateway/security support | Akshay: authentication/profile; Naveen: KYC/admin | Akshay later leads authentication shell, protected routes and design integration |
| Market Data | Aparna, Nandini | Stock master, quotes, history, indicators, provider ingestion, finalized five-minute candles, Redis cache/coordination, WebSocket and price outbox | Aparna: discovery/current quote; Nandini: candle/history/freshness | Aparna later leads market discovery, charts and live\-data UX |
| Trading | Harsha, Pallav | Orders, fills, market rules, watchlists, alerts, auto\-sell, SIP, price inbox and notification outbox | Harsha: order entry/review; Pallav: lifecycle/execution results | Pallav later leads integrated order and automation UX |
| Portfolio | Chaitanya, Aishwarya | Wallet, banks, OTP, reservations, holdings, ledger, P&amp;L and settlement | Chaitanya: wallet/reservations; Aishwarya: holdings/ledger | Handoff to main frontend team after PF\-DEMO\-001; service pair remains API owner |
| Main frontend | Akshay, Aparna, Pallav | No business\-schema ownership | Reviews demo handoff contract in Sprint 0 | From Sprint 6: single React UI, Redux normalization, design system, accessibility, responsiveness and end\-to\-end UX |

Frontend work is not extra capacity\. Akshay, Aparna, and Pallav retain their service responsibilities\. Before Sprint 6, each person may own at most one backend story and one bounded demo/handoff task\. From Sprint 6 onward, the three main frontend owners reserve at least forty percent of their sprint capacity for FE\-US\-000 and subsequent shared frontend stories\. Cross\-service contract defects take priority over starting new feature work\.

## Sprint 0 — Git, Spec Kit, and implementation readiness

Goal: every developer can clone one governed repository, locate the authoritative specifications, understand ownership boundaries, and begin a Ready Sprint 1 story\.

### Git repository and collaboration setup — PLAT\-000 and PLAT\-014

1. Create the Git repository and connect the approved remote\.
2. Protect `main`; require merge requests, successful CI, resolved comments, and owner review\.
3. Define feature\-branch naming such as `feature/&lt;jira\-id&gt;\-&lt;slug&gt;`, bug\-fix naming, and commit conventions\.
4. Add `CODEOWNERS` for platform, Identity, Market Data, Trading, Portfolio, shared frontend, specifications, database migrations, and infrastructure\.
5. Add `\.gitignore`, `\.env\.example`, secret\-handling guidance, editor settings, line\-ending rules, license, README, contribution guide, merge\-request template, and issue/story templates\.
6. Define the monorepo layout for the React client, Gateway, Eureka, six service applications, infrastructure, specifications, contracts, and documentation\.
7. Add a pull\-request checklist requiring Jira ID, linked feature specification, tests, migration impact, API/event compatibility, audit impact, screenshots for UI changes, and rollback notes\.
8. Verify a clean clone and bootstrap on a second developer machine\.

### Spec Kit initialization — SPEC\-US\-001

Initialize the current project for the chosen coding\-agent integration and keep generated shared assets under source control\. The required flow is:

1. Initialize Spec Kit in the repository\.
2. Create and ratify `\.specify/memory/constitution\.md`\.
3. Record non\-negotiable principles: service\-owned schemas, no cross\-schema writes, Gateway\-only public access, boundary authentication, uniform audit logs, idempotent financial operations, versioned contracts, secure secret handling, accessibility, testing and traceability\.
4. Use the ordered workflow for each significant feature: constitution → specify → clarify → plan → checklist → tasks → analyze → implement → converge\.
5. Treat `analyze` as a read\-only consistency gate across the specification, plan, and tasks before implementation\.
6. Commit specification artifacts before or with implementation; never let the code become the only source of a behavior decision\.

The expected feature folder is `specs/&lt;sequence&gt;\-&lt;jira\-id&gt;\-&lt;feature&gt;/` and contains, as applicable:

- `spec\.md` — user outcomes, functional requirements, acceptance scenarios and exclusions;
- `checklists/requirements\.md` — specification\-quality checks;
- `research\.md` — resolved unknowns and selected alternatives;
- `plan\.md` — architecture, stack, boundaries and constitution gates;
- `data\-model\.md` — affected entities, invariants, ownership and migration approach;
- `contracts/` — OpenAPI, event schemas, fixtures and compatibility examples;
- `quickstart\.md` — local demonstration and verification steps;
- `tasks\.md` — dependency\-ordered, independently checkable implementation tasks\.

### Service specification packages

- ID\-SPEC\-001 — Akshay and Naveen\.
- MD\-SPEC\-001 — Aparna and Nandini; includes `MARKET\_LIVE\_DAILY\_CANDLE`, rollover and recovery\.
- TR\-SPEC\-001 — Harsha and Pallav; includes order, inbox, automation and outbox contracts\.
- PF\-SPEC\-001 — Chaitanya and Aishwarya; includes wallet, reservations, holdings, ledger and settlement\.
- FE\-SPEC\-001 — Akshay, Aparna and Pallav; defines demo handoff, Gateway API mapping, Redux ownership, UX states, tokens and accessibility\.

Sprint 0 exit: repository controls are active; the clean\-clone check passes; the constitution contains no unresolved placeholders; each service specification identifies its schema, contracts, dependencies, UI demonstration and test evidence; and Sprint 1 stories pass the Definition of Ready\.

## Architecture foundation

*[Table](https://miro.com/app/board/uXjVH0pvbWE=/?moveToWidget=3458764681360515516&cot=14)*

| Capability | Stories | Sprint | Owners | Dependency |
| --- | --- | --- | --- | --- |
| Repository and governance | PLAT\-000, PLAT\-014 | 0 | Akshay, Naveen; all validate | Approved active ERD and requirements |
| Spec Kit and feature packages | SPEC\-US\-001, ID\-SPEC\-001, MD\-SPEC\-001, TR\-SPEC\-001, PF\-SPEC\-001, FE\-SPEC\-001 | 0 | All service pairs; frontend trio | PLAT\-014 |
| Application scaffold | PLAT\-001 | 1 | All pairs, coordinated by Akshay/Naveen | Sprint 0 gates |
| Eureka and discovery | PLAT\-002 | 1 | Akshay, Naveen | PLAT\-001 |
| API Gateway | PLAT\-003 | 1 | Akshay, Naveen | PLAT\-001, PLAT\-002 |
| Central configuration and secrets | PLAT\-004 | 1 | Akshay, Naveen; each pair contributes | PLAT\-001 |
| PostgreSQL owner schemas and migrations | PLAT\-005 | 1 | Each service pair | PLAT\-001, PLAT\-004 |
| REST, errors and correlation | PLAT\-006 | 1 | One lead from each pair | PLAT\-001, PLAT\-003 |
| Authentication and authorization | PLAT\-007 | 1 | Akshay, Naveen | PLAT\-003, PLAT\-006 |
| React shell and Redux | PLAT\-008 | 1 | Akshay, Aparna, Pallav | FE\-SPEC\-001, Gateway contracts |
| Logging, metrics and health | PLAT\-010 | 1 | Akshay, Naveen; each pair implements | Eureka and common contracts |
| Uniform service\-local audit log | PLAT\-011 | 1 | All backend owners | Owner schemas and audit contract |
| Inter\-service REST and outbox/inbox | PLAT\-009 | 2 | All service pairs | Discovery, auth and contract fixtures |
| Docker Compose | PLAT\-012 | 2 | Naveen, Chaitanya; all service pairs | Scaffold, config and databases |
| CI/CD gates | PLAT\-013 | 2 | Akshay, Aparna; all contribute | Git controls and Compose |

Notification and Market AI remain future\-cycle implementations\. Their scaffolds and contracts may exist, but no current service may create substitute tables in another schema\. Market AI remains read\-only\.

## Parallel sprint execution

### Sprint 1 — Runnable skeleton and four\-service start

- Platform: PLAT\-001 through PLAT\-008, PLAT\-010 and PLAT\-011\.
- Identity: ID\-US\-001 using ID\-SPEC\-001\.
- Market Data: MD\-US\-001 using MD\-SPEC\-001\.
- Portfolio: PF\-US\-001 using PF\-SPEC\-001\.
- Trading: TR\-US\-001 using TR\-SPEC\-001 and approved mocks\.
- Frontend: shared routing/Redux/API shell only; service pairs begin thin demonstration screens\.
- Exit: all applications build; services register; owner schemas migrate; public routes use Gateway; health, errors, correlation and audit shape are observable\.

### Sprint 2 — Secure sessions, discovery and reservation contracts

- Platform: PLAT\-009, PLAT\-012 and PLAT\-013\.
- Identity: ID\-US\-002 and ID\-US\-003\.
- Market Data: MD\-US\-002, MD\-US\-004 and MD\-US\-017\.
- Portfolio: PF\-US\-002 and PF\-US\-003\.
- Trading: TR\-US\-002 and TR\-US\-003\.
- Frontend: login/refresh, market list/current quote, order draft and wallet/reservation states\.
- Integration: access refresh is attempted once; Trading–Portfolio reserve/release contracts pass without cross\-schema access; Compose and CI reproduce the build\.

### Sprint 3 — Account basics, research, wallet ledger and durable order acceptance

- Identity: ID\-US\-004, ID\-US\-005 and ID\-US\-008\.
- Market Data: MD\-US\-003, MD\-US\-005 and MD\-US\-006\.
- Portfolio: PF\-US\-011 and PF\-US\-012\.
- Trading: TR\-US\-004, TR\-US\-005 and TR\-US\-008\.
- Frontend: service\-owned profile, stock detail/history, wallet ledger and order review slices\.
- Exit: duplicate submit produces one order; unavailable data is not shown as zero; ledger and security changes are audited\.

### Sprint 4 — KYC, indicators, bank/OTP, reservations and first demo

- Identity: ID\-US\-010, ID\-US\-011 and ID\-US\-013\.
- Market Data: MD\-US\-007, MD\-US\-008 and MD\-US\-014\.
- Portfolio: PF\-US\-013 and PF\-US\-014\.
- Trading: TR\-US\-006 and TR\-US\-007\.
- Demo: ID\-DEMO\-001 completed by Akshay and Naveen\.
- Integration: private KYC file access, masked bank data, OTP secrecy, reservation failure and rollback are demonstrated\.
- Exit: Identity demonstration is handoff\-ready and KYC/balance/share locks enforce their invariants\.

### Sprint 5 — Live display state, service demonstrations and execution policies

- Identity: ID\-US\-006, ID\-US\-007 and ID\-US\-014\.
- Market Data: MD\-US\-009, MD\-US\-010, MD\-US\-011, MD\-US\-016, MD\-US\-018 and MD\-US\-019\.
- Portfolio: PF\-US\-004, PF\-US\-005 and PF\-US\-010\.
- Trading: TR\-US\-009, TR\-US\-010, TR\-US\-023 and TR\-US\-024\.
- Demos: MD\-DEMO\-001, TR\-DEMO\-001 and PF\-DEMO\-001\.
- Market Data: selected-stock ticks update Redis latest-quote and active-display-candle state; shared provider symbol subscriptions maintain separate display and execution counts; the five-minute scheduler independently processes every active stock and persists finalized candles in PostgreSQL\.
- Exit: all eight developers have contributed to a basic service frontend; all four demos use Gateway contracts and include loading, success, empty and failure states\.

### Sprint 6 — Candle finalization, critical financial flow and main\-frontend takeover

- Identity: ID\-US\-015, ID\-US\-016 and ID\-US\-018\.
- Market Data: MD\-US\-012 and MD\-US\-013\.
- Portfolio: PF\-US\-006, PF\-US\-007 and PF\-US\-008\.
- Trading: TR\-US\-011, TR\-US\-012 and TR\-US\-015\.
- Main frontend: FE\-US\-000 begins; Akshay, Aparna and Pallav absorb the four demos into the main React application\.
- Integration: finalized five-minute candle persistence and recovery are idempotent; Redis cache loss rebuilds safely; the finalized-candle outbox is replayable and separate from the authenticated Trading execution stream; fills and portfolio effects occur once; KYC gating is authoritative\.
- Exit: one main navigation and state model replaces separate demo conventions without breaking service APIs\.

### Sprint 7 — Lifecycle, settlement, admin market operations and UI normalization

- Identity: ID\-US\-012 and ID\-US\-020\.
- Market Data: reserve the deferred admin route contract in MD\-US\-015; complete Redis/finalized-candle operational fixes without implementing admin endpoints\.
- Portfolio: PF\-US\-009 and PF\-US\-015\.
- Trading: TR\-US\-013, TR\-US\-014, TR\-US\-016 and TR\-US\-021\.
- Main frontend: normalize components, error envelopes, terminology, tokens, forms, charts and API clients\.
- Exit: cancellation releases locks; settlement is restart\-safe; producer events are versioned; demo\-only duplication is removed or archived\.

### Sprint 8 — Admin/account lifecycle, automation UI and end\-to\-end flow

- Identity: ID\-US\-009 and ID\-US\-019\.
- Trading: TR\-US\-017 and TR\-US\-018\.
- Frontend: FE\-US\-001 and FE\-US\-003\.
- System: SYS\-US\-001; Market and Portfolio participate in data and contract validation\.
- Exit: responsive/accessibility behavior is consistent and the complete onboarding\-to\-settlement journey passes through Gateway\.

### Sprint 9 — Automation, reports and concurrency proof

- Trading/Portfolio: TR\-US\-019, TR\-US\-020 and TR\-US\-022\.
- Frontend: FE\-US\-002\.
- System: SYS\-US\-002\.
- Identity/Market: compatibility, audit and regression work for the integrated release\.
- Exit: auto\-sell and SIP use the normal validated order path; reports use authorized data; retries produce one financial outcome\.

### Sprint 10 — Resilience, audit, security and live\-candle validation

- System: SYS\-US\-003, SYS\-US\-004, SYS\-US\-005 and SYS\-US\-008\.
- Market Data: validate finalized five-minute OHLCV arithmetic, provider interval mapping, Redis expiry/rebuild, restart recovery and equality with PostgreSQL history\.
- Frontend: validate reconnect/backoff, stale/degraded/polling fallback, keyboard/focus behavior and non\-color status cues\.
- All services: resolve contract, authorization, redaction, health and operability gaps\.
- Exit: audit shape conforms; outages degrade safely; no protected data appears in logs; Redis active display state and finalized history are consistent\.

### Sprint 11 — Performance, recovery and release rehearsal

- System: SYS\-US\-006 and SYS\-US\-007\.
- Validate load, latency, backup/restore, worker recovery, migration/rollback, API compatibility, containers, clean\-clone bootstrap, smoke paths and acceptance measures\.
- Exit: each release gate has evidence or an approved exception; no known reconciliation, authorization, schema\-ownership or candle\-recovery breach remains\.

## Service demo and main\-frontend handoff

Every service demo must:

1. Run locally with one documented command\.
2. Use the Gateway and the same versioned DTOs/events as the main application\.
3. Contain no direct database access and no service\-specific copy of authentication logic\.
4. Demonstrate the primary operation plus loading, empty, validation, denied and failure behavior\.
5. Provide a handoff note containing routes, API calls, Redux/local\-state decisions, sample data, screenshots, test account requirements and known limitations\.
6. Be disposable: the main frontend team may reuse, refactor or remove it after behavior is captured\.

FE\-US\-000 is Ready only after all four handoff notes and demos pass a shared review\. From that point, the service pair remains responsible for API behavior while Akshay, Aparna and Pallav own visual consistency and cross\-service interaction design\.

## Uniform audit\-log contract

Every stateful service owns an append\-only audit table in its schema: Identity, Market Data, Trading, Portfolio, and future Notification Delivery\. The format and semantics must be uniform:

- event identifier and event timestamp;
- source service and schema version;
- actor type and actor/user identifier when permitted;
- action, target entity type and target identifier;
- outcome and safe reason/error classification;
- correlation identifier and trace identifier;
- redacted metadata JSON with no refresh token, password, OTP, raw KYC value, document content or full bank details\.

Market AI has no owned write schema\. It emits the same envelope to approved structured operational logging for question, refusal, provider\-failure and policy outcomes\.

## Cross\-service dependency rules

1. Gateway is the only public API/WebSocket entry point; Eureka is discovery metadata, not business storage\.
2. Each service validates user or internal service identity at its own boundary\.
3. Services write only their owner schema\. Cross\-service IDs are logical references, never cross\-schema foreign keys\.
4. Dependencies identify a producer, consumer, versioned contract or event, authentication, failure behavior and idempotency expectation\.
5. Mocks are allowed only behind named adapters and must expire when the producer contract becomes available\.
6. Trading calls Portfolio through reserve, commit, release and reconcile contracts\.
7. Market Data delivers `market-data.realtime-price.updated` through an authenticated internal execution stream to Trading; Trading registers/removes subscriptions for active stop-loss and auto-sell rules and owns evaluation, order creation, and duplicate-trigger prevention\.
8. `market-data.price.updated` is a browser/display-only event. Browser subscriptions never control Trading monitoring, and execution subscriptions continue without browser viewers\.
9. Market Data emits `MARKET_5M_CANDLE_CLOSED` through its transactional outbox only after finalized PostgreSQL persistence; that five-minute event is not suitable for tick-level stop-loss or auto-sell execution\.
10. Finalized five-minute candles and Redis active-display state belong only to Market Data; Redis latest-price snapshots support initial synchronization and recovery but are neither durable truth nor the sole live-delivery channel\.
11. Identity, Trading and Portfolio publish notification\-ready events; future Notification owns delivery and unread state\.
12. Market AI remains read\-only and cannot place orders, move funds or alter another service\.

## Spec\-driven Definition of Ready

A Jira story is Ready only when:

- its `specs/&lt;feature&gt;/spec\.md` is approved and linked;
- clarification has resolved material ambiguity;
- `plan\.md`, `data\-model\.md`, contracts and `tasks\.md` exist where applicable;
- the Spec Kit analysis reports no unresolved critical inconsistency;
- the owning service/schema and ERD impact are named;
- dependencies have approved contract fixtures or bounded mocks;
- UI and demo states are identified;
- audit/redaction, migration, tests, observability and rollback are understood\.

## Definition of Done

A row may change from `☐` to `☑` only when:

- implementation tasks are complete and the code is merged through the protected branch;
- the committed specification, plan, contracts and tasks match the implementation;
- repeatable migrations and rollback notes exist when data changes;
- appropriate unit, integration, contract, authorization, ownership, idempotency, concurrency and UI tests pass;
- public traffic uses Gateway and no cross\-schema write exists;
- logs and audit events are correlated and contain no sensitive data;
- accessibility and UX states pass where applicable;
- the operation is demonstrated in the service demo or main frontend;
- affected consumers have accepted contract changes;
- quickstart and acceptance evidence are current\.

## Risks and mitigations

*[Table](https://miro.com/app/board/uXjVH0pvbWE=/?moveToWidget=3458764681360515517&cot=14)*

| Risk | Impact | Owner | Mitigation |
| --- | --- | --- | --- |
| Frontend owners are double\-counted | Backend or integration delays | Akshay, Aparna, Pallav | Reserve explicit frontend capacity, cap WIP and move lower\-priority service work before borrowing capacity |
| Four demos diverge | Expensive consolidation | All pairs; frontend trio | FE\-SPEC\-001 defines Gateway/API/state/handoff rules before demo work |
| Spec documents drift from code | False traceability and rework | Story owner and reviewer | Spec link in every MR; analysis gate before implementation; update artifacts in the same MR |
| Git governance is delayed | Unsafe parallel development | Akshay, Naveen | PLAT\-014 blocks application scaffolding |
| Finalized-candle timing or active-display cache rules are unclear | Incorrect OHLCV, stale display data or duplicate history | Aparna, Nandini | Record provider interval mapping, Redis TTL, timezone, market calendar, tick ordering and restart/rebuild decisions in MD\-SPEC\-001 |
| Trading/Portfolio contract drift | Lock or settlement inconsistency | Harsha, Pallav; Chaitanya, Aishwarya | Versioned fixtures, consumer contract tests, reconciliation and compatibility gates |
| Provider licensing or rate limits remain unresolved | Production ingestion blocked | Aparna, Nandini; product/architecture | Provider adapter, documented limits, licensed\-provider decision before release |
| Browser and Trading subscription lifecycles drift | Automated monitoring stops when no viewer is present or duplicate provider subscriptions increase load | Aparna, Nandini; Harsha, Pallav | Separate subscriber counts, Trading registration contract, shared provider symbol set, reconnect/resubscribe and stale-feed tests |
| Future services leak into current schemas | Ownership violation | All technical leads | Only producer contracts now; Notification and AI persistence remains future\-cycle owned |

## Release gates

- The repository can be cloned and bootstrapped from committed instructions without hidden local configuration\.
- Every implemented feature traces from Jira to Spec Kit artifacts, code, tests and acceptance evidence\.
- All four core services remain independently testable, deployable and schema\-owned\.
- Gateway, Eureka, configuration, containers, CI/CD, health, logs, metrics, errors and correlation are evidenced\.
- Main frontend behavior is normalized and service demos no longer define conflicting production UX\.
- KYC gating, ownership isolation, admin authorization, secure files, masking and audit redaction pass\.
- Browser display subscriptions cannot trigger Trading monitoring; execution subscriptions continue without viewers; finalized-candle outbox, Redis snapshot recovery, stale-feed, gap/slippage and automation-idempotency evidence is attached\.
- Orders, reservations, wallet, holdings, P&amp;L and settlement reconcile once under retry and concurrency\.
- Market data carries freshness; finalized five-minute persistence, Redis active-display state and historical cache recovery are accurate and restart\-safe\.
- Outbox/inbox processing is versioned, bounded, replayable, idempotent and observable\.
- Performance, accessibility, backup/restore, security, compatibility and project acceptance measures have evidence or approved exceptions\.
