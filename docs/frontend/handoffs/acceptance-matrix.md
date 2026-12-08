# Handoff Acceptance Matrix

| Domain | Owner/contact | Journeys | Gateway mapping/version | Auth | Fixtures/accounts | UX states | Evidence/limitations |
|---|---|---|---|---|---|---|---|
| Identity | Identity service owner | Sign-in, profile, KYC | `/api/v1/identity/*` / v1 | Public, authenticated, KYC, admin | anonymous/user/KYC/admin | All seven | Session, validation, privacy; schemas service-owned |
| Market Data | Market Data service owner | Discovery, detail, watchlist/alerts | `/api/v1/market/*` / v1 | Public display | current/empty/stale/delayed/unavailable | Loading, success, empty, denied, unavailable, failure | Freshness, text alternatives, responsive; SLA service-owned |
| Trading | Trading service owner | Activity, order review/submit | `/api/v1/trading/*` / v1 | Authenticated | valid/duplicate/pending/denied/failure | All seven plus mutation states | No replay, authoritative result, redaction; rules service-owned |
| Portfolio | Portfolio service owner | Summary, holdings, wallet, ledger | `/api/v1/portfolio/*` / v1 | Authenticated | zero/populated/stale/delayed/unavailable | All seven with distinct data meanings | Privacy, accessible tables, responsive; schemas service-owned |

A handoff is rejected when its run path, approved mapping, fixture/account, state coverage, evidence, or limitations are missing.
