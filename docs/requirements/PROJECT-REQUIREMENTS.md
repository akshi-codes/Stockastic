# Digital Stock Investment and Portfolio Management Platform - Requirements Document

Version: 1.3  
Status: Approved product and architecture baseline  
Last updated: 2026-09-08

---

# 1. Overview

The platform is a web-based stock brokerage and investing simulation platform. It enables registered users to complete KYC, explore domestic and international stocks, monitor live and historical market data, place buy and sell orders, manage holdings, fund a wallet, configure automation, and review portfolio performance.

The application also provides administrator workflows for user and KYC approvals, stock-master management, price operations, system-health visibility, and operational oversight. Real-time price and notification updates, reports, and an AI market assistant support informed decision-making without requiring users to leave the platform.

The target solution shall be delivered as a microservices-based platform with independently deployable domain services, a centralized API gateway, service discovery, and event-driven communication where appropriate. The requirements are organized around business capabilities so each service can evolve, scale, and be operated independently.

## 1.1 Technical scope reference

This PRD is the build-from-scratch baseline for junior developers delivering the Stockastic platform. It defines mandatory product behavior, approved service ownership, technical boundaries, and acceptance expectations.

- The solution shall be developed as a frontend application plus the microservices defined in Section 17.4; it shall not depend on a monolith route or database fallback.
- Features listed as future enhancements or explicit release exclusions shall not be implemented without architecture and product approval.
- Implementation details may evolve only when API compatibility, data ownership, security, and acceptance criteria remain satisfied.

# 2. Problem Statement

Aspiring and active investors need one place to research securities, observe market movement, make controlled investment decisions, and understand the resulting impact on cash and holdings. Fragmented tools make it difficult to connect market information with orders, wallet balances, portfolio allocation, alerts, recurring investments, and performance reports.

Administrators likewise need a controlled operational workspace for onboarding, KYC review, stock data maintenance, user status management, and platform health. The platform addresses these problems through a unified investor experience and a role-restricted administration experience.

The product shall reduce the following problems:

1. Difficulty discovering and comparing supported stocks.
2. Lack of a consistent view of live prices, historical trends, and technical indicators.
3. Unclear relationship between orders, locked funds, unsettled proceeds, holdings, and realized profit/loss.
4. Missed price events and repetitive manual monitoring.
5. Lack of a repeatable workflow for recurring stock purchases.
6. Slow or unsafe onboarding and KYC handling.
7. Limited operational visibility for administrators.

# 3. Objectives

The system shall:

- Enable secure registration, authentication, profile management, and KYC submission.
- Enable users to discover, search, filter, compare, and inspect supported securities.
- Present current and historical prices with clear timestamp, market, and freshness information.
- Enable validated market and limit buy/sell orders with transparent status transitions.
- Maintain accurate wallet, transaction, holdings, average-cost, realized-P&L, and settlement records.
- Enable watchlists, price alerts, auto-sell rules, and SIP plans.
- Deliver timely in-app and real-time notifications for relevant account and market events.
- Generate understandable portfolio, holdings, order, wallet, and transaction reports.
- Provide an advisory AI assistant that answers market-data questions using permitted application data.
- Give administrators controlled tools for KYC, users, stocks, prices, dashboards, and system health.
- Protect credentials, personal information, KYC documents, money-related records, and audit history.

# 4. Target Users and Roles

## 4.1 Investor/user

An authenticated retail investor who researches securities, maintains a portfolio, manages wallet funds, and configures monitoring or recurring-investment features.

## 4.2 Administrator

An authorized operations user who manages onboarding decisions, users, stock master data, price operations, and system-level visibility. Administrators shall not receive investor permissions merely by viewing investor data.

## 4.3 Unauthenticated visitor

A visitor who may view public marketing, legal, support, registration, login, and permitted public market-information pages, but cannot access private account or trading data.

# 5. User Inputs and Outputs

## 5.1 User inputs

| Input | Description | Validation or rule |
| --- | --- | --- |
| Registration details | Name, email, mobile, password, and required consent | Required fields, valid formats, unique account identity, password policy |
| Login details | Email and password | Credentials must be verified; blocked users must be rejected |
| Profile details | Editable personal and contact information, profile image, password | Ownership and field validation required |
| KYC details | PAN, Aadhaar or equivalent identity details, and supporting document | Required fields, supported file type/size, status and attempt rules |
| Stock search | Symbol, name, market, sector, status, sort, and page criteria | Safe normalization and bounded pagination |
| Order details | Stock, side, quantity, order type, and optional limit price | Positive quantity, valid price, market/session rules, KYC, funds/holdings |
| Wallet operation | Amount, linked bank account where relevant, and OTP | Positive amount, sufficient balance, OTP validity, ownership |
| Watchlist operation | Watchlist name and stock selection | User ownership, non-empty name, no duplicate stock in same list |
| Alert rule | Stock, direction, target price | Valid target, active rule, supported stock |
| Auto-sell rule | Holding, quantity, target price and/or stop-loss | Quantity cannot exceed eligible holding; at least one trigger required |
| SIP plan | Stock, amount/quantity, frequency, start/status settings | Supported frequency, positive amount/quantity, valid stock |
| AI question | Natural-language market or portfolio question | Must be within supported domain and include uncertainty/disclaimer handling |
| Admin changes | User status, KYC decision, stock details, stock image, active status, price operation | Admin role, validation, confirmation for destructive or high-impact changes |

## 5.2 Primary outputs

The system shall provide:

- Authenticated session state and account status.
- KYC status with review reason and next action where applicable.
- Stock lists, detail views, charts, indicators, comparisons, and market rankings.
- Order confirmation, order status/history, execution details, and failure reason.
- Wallet balances separated into available and locked funds, with a ledger.
- Holdings, allocation, average price, unrealized and realized P&L.
- Watchlist contents, triggered alerts, auto-sell outcomes, and SIP history.
- Notifications, unread counts, and read state.
- Downloadable or printable reports.
- Admin dashboards, filtered records, action results, and health status.

# 6. Functional Requirements

All requirements in this section use “shall” to indicate mandatory product behavior.

## 6.1 Registration, authentication, and account lifecycle

### Responsibilities

- The system shall allow a visitor to register a new investor account.
- The system shall validate required registration fields, password policy, email format, and uniqueness constraints.
- The system shall hash passwords before persistence and shall never return password material in API responses.
- The system shall allow users to log in and receive an authenticated session containing role information.
- The system shall use a short-lived access token and a refresh mechanism; refresh credentials shall be protected from client-side script access where supported.
- The system shall reject login and refresh attempts for blocked, deleted, or otherwise inactive users.
- The system shall allow logout to invalidate the refresh session and clear client session state.
- The system shall allow authenticated users to view and update their profile, change their password, upload or replace a profile image, and request account deletion.
- The system shall preserve or clearly communicate account status such as active, blocked, pending, rejected, or deleted.

### Success, empty, and error behavior

- Duplicate registration shall return a clear, non-sensitive validation message.
- Invalid credentials shall not reveal whether an email exists.
- Expired access sessions shall attempt refresh once and then redirect to login if refresh fails.
- Account deletion shall require re-authentication or equivalent confirmation and shall follow the approved retention policy.

## 6.2 KYC and account approval

### Responsibilities

- The system shall allow a user to submit required identity details and a supporting document.
- The system shall validate file type, size, required fields, and allowable submission attempts.
- The system shall show KYC status, submission date, review date, rejection reason, and retry eligibility.
- The system shall prevent trading actions until KYC is approved.
- The system shall allow an administrator to list pending KYC requests, inspect permitted documents, approve a request, or reject it with a reason.
- The system shall record the reviewing administrator, decision, timestamps, and audit event.
- The system shall notify the user when KYC is submitted, approved, rejected, or requires action.

### States

KYC shall support at least `NOT_SUBMITTED`, `PENDING`, `APPROVED`, and `REJECTED`. The UI shall provide distinct loading, empty, success, and failure states for each relevant operation.

## 6.3 Market and stock discovery

### Responsibilities

- The system shall display supported active stocks with symbol, name, market, latest price, change, percentage change, volume, and data timestamp where available.
- The system shall allow searching by symbol and name, filtering by supported market attributes, deterministic sorting, and bounded pagination.
- The system shall display top gainers, top losers, most traded stocks, and featured or popular stocks when data is available.
- The system shall provide domestic and international stock detail views where the instrument supports them.
- A stock detail view shall include identity information, latest quote, chart range selection, historical data, volume, and supported technical indicators such as RSI and MACD.
- Chart range selection shall use exactly `1D`, `5D`, `1M`, `1Y`, and `5Y`, mapped by the Market Data Service to provider requests `1d/5m`, `5d/5m`, `1mo/1d`, `1y/1d`, and `5y/1wk`, respectively.
- The system shall identify stale, unavailable, or delayed data rather than presenting it as current.
- The system shall allow authenticated investors to compare supported stocks using consistent fields and time ranges.

### Strong Buy Today technical scanner

- The system shall describe Strong Buy Today results as indicator-based buy candidates, not personalized investment advice, a guarantee, or an instruction to trade.
- The market-data service shall calculate RSI using a 14-period calculation and MACD using 12-period, 26-period, and 9-period signal values from a rolling window of the latest 50 eligible closing prices.
- RSI and MACD verdicts shall be combined into `STRONG BUY`, `BUY`, `NEUTRAL`, `SELL`, or `STRONG SELL` using deterministic rules.
- The Market page shall include only `STRONG BUY` and `BUY` candidates, rank `STRONG BUY` first, then rank by volume, percentage change, and symbol, and display at most five candidates.
- Opening the Market page shall read the latest stored or cached indicator snapshot; it shall not trigger a complete historical recalculation or a fundamentals import.
- The technical scanner shall not use company fundamentals, financial statements, valuation ratios, news sentiment, user risk tolerance, or portfolio suitability.

### Market-data failure behavior

If live data is unavailable, the system shall show the last known timestamp and a non-blocking availability message. If price or indicator data does not exist, the system shall show an empty or unavailable state and shall not fabricate a candidate.

Market Data may use Redis as rebuildable cache and coordination storage for latest
quotes, active display candles, history responses, top-gainer/top-loser rankings,
market-overview responses, and bounded request coordination. PostgreSQL remains the
durable source of truth for the Market Data stock master, finalized candles, derived
indicator state, outbox records, and audit records. Redis loss must be recoverable by
rebuilding from PostgreSQL, the provider, or the scheduled processing flow.

## 6.4 Real-time price and notification updates

- The system shall use native WebSocket connections for current stock-price and notification streaming contracts.
- A screen showing multiple domestic stocks shall use one multiplexed price WebSocket containing the distinct visible stock IDs instead of opening one connection per stock.
- The v1 browser price stream shall use only the multiplexed `/api/v1/market/stream` route. A stock-detail view may subscribe with one stock ID; no separate single-stock WebSocket route is included in v1.
- Browser display subscriptions shall be created when a user views a stock and shall be used only for live UI updates; they shall never trigger orders or control automated Trading monitoring.
- Trading shall create and remove separate execution subscriptions for stocks with active stop-loss or auto-sell rules. Execution subscriptions shall continue when no browser viewer is present and shall use the shared provider WebSocket symbol subscription set.
- Market Data shall deliver authenticated, normalized, low-latency execution prices to Trading through one authenticated internal WebSocket per Trading service instance, using `market-data.realtime-price.updated`. Trading controls subscriptions and owns rule evaluation and order creation.
- Portfolio shall obtain valuation prices through authenticated internal REST reads from Market Data, including valuation timestamp and freshness. Portfolio shall not read Market Data's database or Redis directly and shall not receive a tick-level stream in v1.
- The browser/display event shall be named `market-data.price.updated`; it is distinct from the Trading execution event and is not accepted as an execution input.
- Notifications shall use a separate per-user WebSocket authenticated with a short-lived, single-use ticket obtained through an authenticated REST request.
- Visible quote and chart components shall update without a full-page reload and shall expose connected, reconnecting, disconnected, and stale states where applicable.
- Clients shall reconnect with bounded backoff, avoid duplicate subscriptions, and release subscriptions when a screen no longer needs them.
- The system shall deliver in-app notification events for supported price, order, KYC, wallet, SIP, and automation events.
- The system shall degrade gracefully to refresh-based data when a real-time channel is unavailable.
- Frontend WebSockets are display channels only and shall never directly trigger an order, wallet mutation, alert execution, auto-sell, or SIP execution.
- Redis shall store the latest normalized quote snapshot for initial synchronization and recovery, but shall not be the sole live-delivery mechanism or durable event-delivery channel.
- The five-minute flow shall use Provider REST completed candles, persist finalized candles in PostgreSQL, and write `MARKET_5M_CANDLE_CLOSED` to the Market Data transactional outbox only after persistence. The five-minute outbox shall not be used for tick-level stop-loss or auto-sell execution, and every WebSocket tick shall not be written to PostgreSQL.

## 6.5 Orders and trading

### Responsibilities

- The system shall allow an approved user to create buy or sell orders for supported stocks.
- The system shall support market and limit order types where supported by the market.
- The system shall validate stock availability, quantity, limit-price requirements, account status, market session, funds, and eligible holdings before accepting an order.
- The system shall show an order-review step containing side, stock, quantity, order type, indicative price, estimated amount, fees or brokerage, and applicable warnings.
- The system shall assign a unique order identifier and persist the order before reporting acceptance.
- The system shall lock sufficient funds for pending buy orders.
- The system shall lock sufficient shares for pending sell orders.
- Market orders submitted outside market hours shall be marked pending/AMO-style and processed according to the configured session policy.
- Limit orders shall execute only when the current market price satisfies the configured limit condition.
- Executed buys shall update holdings and debit the wallet ledger.
- Executed sells shall reduce holdings, calculate realized P&L, apply configured charges, and place proceeds into the appropriate unsettled or locked balance.
- The system shall prevent duplicate execution when a retry, scheduler, or concurrent request repeats the same operation.
- The system shall allow cancellation only for eligible pending orders.
- The system shall display order status, timestamps, execution price, quantity filled, charges, rejection/cancellation reason, and settlement state.

### Order states

The system shall support, at minimum, `PENDING`, `PARTIALLY_FILLED` if partial fills are enabled, `EXECUTED`, `CANCELLED`, `REJECTED`, and `SETTLED` or an equivalent settlement indicator.

### Failure behavior

An order failure shall not partially debit wallet funds or holdings. If an operation fails after a lock, the system shall release or reconcile the lock and record an auditable failure outcome.

## 6.6 Portfolio, holdings, and performance

- The system shall display current holdings by stock, quantity, locked quantity, average purchase price, current price, market value, unrealized P&L, and percentage return where calculable.
- The system shall display realized P&L from completed sells.
- The system shall display portfolio allocation by supported dimension, including stock and market where applicable.
- The system shall reconcile holdings with executed orders and shall not include cancelled or rejected orders as positions.
- The system shall distinguish unavailable, delayed, and zero-value market data from actual zero prices.
- The system shall provide portfolio dashboard summaries, charts, and detail views.

## 6.7 Wallet, transactions, and bank accounts

- The system shall create or retrieve one wallet for each investor account.
- The system shall display `availableBalance` separately from `lockedBalance` and shall show total wallet value as the sum of both.
- The system shall allow a user to link, list, select as primary, and remove bank accounts subject to validation and ownership rules.
- The system shall mask sensitive bank-account details in user-facing views.
- The system shall require OTP or an equivalent step for configured wallet operations.
- The system shall allow adding funds and withdrawing funds according to the approved simulation or payment policy.
- The system shall validate positive amounts, sufficient withdrawable balance, linked-account eligibility, OTP validity, and duplicate request protection.
- The system shall record every wallet credit, debit, lock, unlock, settlement, success, failure, and reference identifier in an immutable or append-only ledger model where feasible.
- The system shall settle eligible sell proceeds according to the configured T+1 or 24-hour policy and shall make settlement idempotent.
- The system shall show transaction history with type, amount, status, description, reference, and timestamp.

## 6.8 Watchlists

- The system shall allow a user to create, rename, view, and delete watchlists.
- The system shall allow adding and removing supported stocks.
- The system shall prevent duplicate stock entries within the same watchlist.
- The system shall enforce ownership so one user cannot modify another user’s watchlist.
- The system shall enrich watchlist rows with latest price and change data when available.
- The system shall support pagination or bounded loading for large watchlists.

## 6.9 Price alerts

- The system shall allow a user to create an alert for a stock, target price, and direction such as above or below.
- The system shall validate target values and prevent unsupported or ambiguous rules.
- The system shall evaluate active alerts against eligible price updates.
- On trigger, the system shall create a notification, record the trigger time and observed price, and deactivate the alert unless repeat alerts are explicitly supported.
- The system shall allow users to list and delete their alerts.
- The system shall not trigger the same one-time alert more than once under concurrent processing.

## 6.10 Auto-sell rules

- The system shall allow a user to create an auto-sell rule only for a stock the user holds.
- The system shall validate quantity against available, non-locked holdings.
- The system shall support a target-price trigger, stop-loss trigger, or both.
- The system shall display active and inactive rule states and allow deletion or deactivation according to policy.
- When a rule triggers, the system shall submit a sell through the same order-validation and execution path as a manual sell.
- The system shall deactivate a one-time rule after a successful trigger and shall notify the user of success or failure.
- The system shall prevent duplicate sell submissions from repeated price events.
- Trading shall own stop-loss and auto-sell evaluation, order creation, and duplicate-trigger prevention for authenticated realtime execution prices.
- Trading shall synchronize from the Redis/provider latest-price snapshot on registration and recovery and shall handle stale feeds, disconnects, price gaps, out-of-order updates, slippage, and idempotent retries using a fail-safe policy.

## 6.11 SIP plans

- The system shall allow users to create recurring investment plans for supported stocks.
- A plan shall include stock, amount or quantity, frequency, start or next-run date, and status.
- The system shall allow viewing, updating, pausing, resuming, and cancelling plans according to policy.
- The system shall process due plans on schedule, validate funds and market conditions, and record each attempt.
- The system shall create corresponding orders or transactions using consistent wallet and holdings rules.
- The system shall show plan status, next execution, last execution, failure reason, and transaction history.

## 6.12 Notifications

- The system shall list notifications with timestamp, category, message, read state, and related stock or record where applicable.
- The system shall show unread count and unread-only views.
- The system shall allow marking one notification or all notifications as read.
- The system shall allow deletion where permitted.
- The system shall support notification delivery for authentication/security, KYC, order, wallet, settlement, alert, auto-sell, and SIP events.
- The system shall avoid exposing sensitive identity or financial details in notification previews beyond the approved policy.

## 6.13 Reports

- The system shall allow users to generate client-side PDF reports for portfolio summary, capital gains, account statement, and trade book using authorized application data.
- Reports shall include the user, reporting period where applicable, generation timestamp, currency, and clear column labels.
- Report values shall be traceable to API responses and persisted application records and shall identify unavailable data.
- The frontend shall show generating, success, empty, and failure states and shall not expose another user's records through request parameters or cached data.
- The initial release shall not require a separate Report Service or persisted report-job store; server-side asynchronous generation may be introduced later only when measured report size or load requires it.

## 6.14 AI market assistant

- The system shall accept natural-language questions within the supported market-data and portfolio-information domain.
- The system shall return a readable answer, relevant data context or references where available, and a clear advisory disclaimer.
- The system shall not present predictions, recommendations, or generated content as guaranteed financial advice or execution confirmation.
- The system shall refuse or safely redirect unsupported, harmful, privacy-invasive, or action-authorizing requests.
- The system shall use only user-authorized portfolio information and permitted market data.
- If the AI provider or market data is unavailable, the system shall explain the limitation and preserve the user’s ability to continue using core features.
- AI responses shall not directly place orders, move funds, change KYC, or perform admin actions without a separate explicit product workflow and confirmation.

## 6.15 Administrator dashboard and operations

- The system shall provide an admin-only dashboard with aggregate operational metrics such as user counts, account statuses, KYC queues, stock counts, order or activity summaries, and service-health indicators where available.
- The system shall allow administrators to search and paginate users by name/email and filter by status.
- The system shall allow administrators to block and unblock users, with confirmation and audit logging.
- The system shall allow administrators to approve or reject KYC requests with reasons.
- The system shall allow administrators to create, edit, activate/deactivate, search, and delete stock master records according to dependency rules.
- The system shall support validated bulk stock upload using approved CSV/Excel and optional image-archive formats, with row-level errors and a final summary.
- The system shall allow authorized administrators to trigger or force price refreshes and perform approved historical-price cleanup operations.
- The system shall show system-health status for configured services, data feeds, scheduled jobs, and real-time channels where telemetry exists.
- All high-impact admin operations shall be authenticated, role-checked, validated, auditable, and visible through success/failure feedback.

Market Data stock-master commands are reserved for the future route
`/api/v1/admin/market/stocks/**`. The route is owned by Market Data, exposed through the
API Gateway, requires administrator authorization from Identity, and must record an
audit event for every mutation. Stock-master admin endpoints are deferred and shall not
be implemented as part of the current documentation-alignment work.

## 6.16 Public, legal, and support pages

- The system shall provide public landing, login, registration, privacy, terms, support, unauthorized, account-status, and not-found experiences.
- The system shall display terms and privacy content before or during registration as required by policy.
- The system shall provide a clear route to support or issue reporting.
- The system shall prevent protected content from being exposed through direct URL navigation.

# 7. Role and Permission Matrix

| Capability | Visitor | Investor | Administrator |
| --- | ---: | ---: | ---: |
| View public pages | Yes | Yes | Yes |
| Register/login | Yes | Yes | Admin login or authorized login |
| View permitted public market data | Yes | Yes | Yes |
| Manage own profile/password | No | Yes | Yes for own account |
| Submit/view own KYC | No | Yes | No as investor action |
| Review KYC requests | No | No | Yes |
| Place/cancel own orders | No | Approved KYC only | No unless explicitly configured |
| View own wallet/holdings/reports | No | Yes | No cross-user access by default |
| Manage own alerts/SIPs/watchlists | No | Yes | No |
| Use AI assistant | Optional public scope | Yes with private-data controls | Yes within role scope |
| Manage users | No | No | Yes |
| Manage stocks/prices | No | No | Yes |
| View system health | No | No | Yes |

# 8. Core Business Rules and Invariants

1. A user shall access only resources owned by that user unless an administrator permission explicitly grants access.
2. A blocked or inactive account shall not authenticate or perform new investor transactions.
3. Trading shall require approved KYC.
4. Available wallet balance shall never become negative as a result of a successful transaction.
5. Locked wallet funds shall not be available for unrelated withdrawals or purchases.
6. Locked shares shall not be sold again or counted as freely sellable holdings.
7. Holdings shall be updated only by executed trades or approved corporate/administrative adjustments.
8. Cancelled and rejected orders shall not alter final holdings or settled wallet balances.
9. Every wallet-affecting action shall have a corresponding ledger record or reconciliation outcome.
10. Settlement processing shall be idempotent.
11. One-time alerts and auto-sell rules shall not trigger duplicate actions.
12. An order, alert, SIP, or automation result shall be traceable through identifiers, timestamps, and status history.
13. User-facing prices shall include a timestamp or freshness indicator whenever the source supports it.
14. Sensitive credentials, refresh tokens, KYC documents, and bank-account data shall not be logged or exposed in ordinary responses.
15. Destructive actions shall require confirmation and shall follow retention/audit policy.

# 9. End-to-End User Flows

## 9.1 New investor onboarding

1. Visitor opens the public application.
2. Visitor reviews terms/privacy information and chooses registration.
3. Visitor enters registration details.
4. System validates the input and creates the account.
5. User logs in and receives an authenticated session.
6. User completes profile information and submits KYC details/documents.
7. System marks KYC as pending and notifies the user.
8. Administrator reviews the request and approves or rejects it with a reason.
9. System updates account eligibility and notifies the user.
10. Approved user can proceed to wallet, research, and trading workflows.

## 9.2 Research and stock selection

1. User opens Market or Explore.
2. System loads active stocks and latest available data.
3. User searches, filters, sorts, or browses gainers/losers/most-traded stocks.
4. User opens a stock detail view.
5. System displays quote, freshness, chart, history, volume, indicators, and market context.
6. User may compare the stock, add it to a watchlist, create an alert, or begin an order review.

## 9.3 Buy order

1. Approved user selects a stock and chooses Buy.
2. User enters quantity, order type, and limit price if applicable.
3. System validates market, KYC, funds, quantity, price, and order constraints.
4. System displays an order-review summary and warnings.
5. User confirms.
6. System creates the order and locks required funds if it is not immediately executed.
7. If executable, the system executes the order, updates holdings, debits the wallet, and records fees.
8. If pending, the system displays pending status and processes it according to session rules.
9. System notifies the user and exposes the result in order history and portfolio views.

## 9.4 Sell order and settlement

1. User selects a held stock and chooses Sell.
2. User enters quantity and order parameters.
3. System validates eligible holdings, locks shares, and presents the review summary.
4. User confirms and the order executes immediately or becomes pending.
5. System reduces holdings, calculates realized P&L and charges, and creates a wallet credit in locked/unsettled funds.
6. Settlement job identifies eligible proceeds.
7. System moves the settled amount to available balance exactly once.
8. User receives order and settlement notifications and can inspect the ledger.

## 9.5 Price alert and auto-sell

1. User selects a stock and creates an alert or auto-sell rule.
2. System validates the target and, for auto-sell, validates eligible holdings.
3. System stores and activates the rule.
4. Price updates are evaluated against active rules.
5. A matching condition triggers a notification or submits an auto-sell through the standard order path.
6. System records the trigger, execution outcome, and rule state.
7. User can review the event in notifications, order history, holdings, and automation pages.

## 9.6 Wallet funding or withdrawal

1. User opens Wallet and selects add funds or withdraw.
2. User selects or links the relevant bank account where required and enters an amount.
3. System validates amount, account ownership, balance, and OTP.
4. User confirms the operation.
5. System creates a transaction with pending/success/failed status according to the configured funding model.
6. Wallet balances and transaction history are updated consistently.
7. User receives a notification and can view the reference and status.

## 9.7 Administrator operations

1. Administrator authenticates through the admin entry point.
2. System verifies the admin role and loads the admin dashboard.
3. Administrator selects KYC approvals, users, stocks, prices, or system health.
4. System loads paginated or summarized data with appropriate filters.
5. Administrator reviews a record and initiates an action.
6. System validates permissions and input, requests confirmation for high-impact changes, and performs the action.
7. System records audit information, displays the result, and refreshes affected data.

# 10. System Modules

The following are logical product modules, not a requirement to create one deployable microservice per item. Deployable ownership shall follow Section 17.4.

1. Public Web and Legal Experience
2. Identity and Session Management
3. User Profile and Account Lifecycle
4. KYC and Approval Management
5. Stock Master and Market Data
6. Real-Time Price Distribution
7. Search, Explore, and Comparison
8. Order and Trading Management
9. Portfolio and Holdings
10. Wallet and Bank Accounts
11. Settlement and Ledger
12. Watchlists
13. Price Alerts
14. Auto-Sell Automation
15. SIP Management
16. Notifications and Event Delivery
17. Reports and Export
18. AI Market Assistant
19. Administration and Operations
20. File and Document Access
21. Audit, Observability, and System Health

# 11. Non-Functional Requirements

## 11.1 Performance

- The system shall return common authenticated read requests within 2 seconds at the 95th percentile under the agreed baseline load, excluding third-party provider latency.
- Search and paginated list endpoints shall use bounded result sizes and shall not require loading unrelated entity graphs.
- The system shall target a 3-second or better initial rendering time for the primary dashboard on a representative broadband connection after static assets are cached.
- Visible real-time quote updates shall normally appear within 5 seconds of receipt from the configured provider/channel.
- Order confirmation shall provide a user-visible accepted/rejected result within 3 seconds for normal service conditions.
- Administrative user listing shall remain responsive for at least 10,000 users through projection-based or equivalent efficient pagination.
- Reports larger than the interactive response threshold shall use an asynchronous or progress-aware generation path.

## 11.2 Reliability and consistency

- The system shall target 99.5% monthly availability for core authenticated features, excluding planned maintenance and provider outages.
- Wallet, order, holdings, and settlement writes shall be transactional and recoverable.
- Retries shall be bounded and idempotency keys or equivalent safeguards shall be used for money-, order-, alert-, and automation-affecting operations.
- Scheduled jobs shall support restart recovery, duplicate prevention, and observable failure status.
- Real-time channel loss shall not corrupt persisted account data and shall fall back to polling or manual refresh where possible.
- Backups and restore procedures shall be defined and tested for production data.

## 11.3 Accuracy and correctness

- Financial amounts shall use decimal-safe arithmetic and explicit currency precision.
- Order, wallet, holdings, and settlement balances shall reconcile through auditable identifiers.
- Market-data timestamps, timezone conversions, and market-session decisions shall use a single documented source of truth.
- Historical and latest price calculations shall be deterministic for the same source data.
- AI answers shall distinguish sourced facts, calculations, uncertainty, and general educational commentary.
- The system shall show data freshness and shall never silently substitute missing data with fabricated values.

## 11.4 Security and privacy

- All protected APIs and pages shall enforce authentication and role authorization server-side.
- Passwords shall be stored using a strong adaptive one-way hash.
- Access tokens shall be short-lived; refresh credentials shall be protected and revocable.
- Production logs, analytics, and error responses shall not contain passwords, tokens, OTPs, KYC documents, full bank-account numbers, or secrets.
- OTP codes shall be delivered through the approved verification channel and shall never be returned in an API response, written to a browser console, or recorded in application logs.
- Secrets and credentials shall be supplied through externalized deployment configuration or an approved secrets provider and shall never be hard-coded or committed to source control.
- KYC documents shall use private server-managed storage and shall be retrievable only by authorized administrators. Profile and stock images may use explicitly controlled public read routes.
- File locations shall be configurable through deployment settings and shall remain outside publicly browsable application directories. Object storage is not required for the initial release.
- Sensitive data shall be encrypted in transit and encrypted at rest where supported by the deployment environment.
- The system shall protect against OWASP-relevant risks including injection, broken access control, CSRF/session abuse, insecure file upload, and sensitive-data exposure.
- Rate limiting, account lockout or throttling, OTP expiry, and abuse monitoring shall be applied to authentication and sensitive operations.
- Administrative and financial actions shall create audit information with actor, action, target, timestamp, outcome, and correlation identifier where supported.

## 11.5 Usability

- Primary flows shall provide clear loading, empty, success, partial, unavailable, and error states.
- Error messages shall explain the user action needed without revealing sensitive implementation details.
- Order review, wallet confirmation, destructive admin actions, and account deletion shall be explicit and understandable.
- Users shall be able to navigate core flows using responsive layouts on desktop and mobile-width screens.
- Prices, gains/losses, statuses, balances, and timestamps shall use consistent formatting throughout the application.
- The system shall preserve unsaved form input where safe when a recoverable network failure occurs.

## 11.6 Accessibility

- The web experience shall target WCAG 2.1 AA for supported core flows.
- Interactive controls shall have accessible names, visible focus states, keyboard operation, and appropriate semantic structure.
- Color shall not be the only indicator of gain/loss, status, warning, or error.
- Charts shall provide text summaries or accessible data alternatives where practical.
- Form errors shall be associated with the relevant field and announced to assistive technology.

## 11.7 Scalability

- The system shall support horizontal scaling of stateless API instances.
- Real-time connections shall be managed with a documented scaling strategy, including connection routing and event distribution where multiple instances are used.
- Market-data ingestion, notification delivery, report generation, and scheduled jobs shall be separable from interactive request processing as load requires.
- Database queries shall remain bounded and indexed for user, stock, order, price, notification, and timestamp access patterns.
- Each service shall have an explicit domain boundary and shall avoid uncontrolled shared writes to another service's data.

## 11.8 Maintainability and operability

- Public APIs shall have consistent validation, response envelopes, error codes, and documentation.
- Domain logic shall be separated from controllers and persistence concerns.
- Configuration shall be environment-specific and shall not require source changes for ordinary deployment settings.
- The system shall expose structured logs, health checks, metrics, and correlation IDs for core services.
- Automated tests shall cover authentication, authorization, KYC gating, order validation, wallet invariants, settlement idempotency, alerts, auto-sell, SIP execution, and admin permissions.
- Releases shall include database schema-evolution and rollback considerations, service compatibility checks, and a smoke-test checklist.

## 11.9 Compatibility

- The frontend shall support current major versions of Chrome, Edge, Firefox, and Safari subject to the approved browser-support matrix.
- The application shall function at common desktop and mobile viewport sizes.
- APIs shall preserve backward compatibility within a versioned contract or provide a documented deprecation and replacement policy.

# 12. Data and Audit Requirements

The system shall persist, at minimum, the following business records:

| Data group | Required records |
| --- | --- |
| Identity | User profile, credentials metadata, roles, status, refresh sessions |
| KYC | Submitted identity fields, document metadata, status, attempts, reasons, reviewer, timestamps |
| Market | Stock master, market classification, price history, indicators, source and freshness metadata |
| Trading | Orders, execution/fill details, charges, status history, cancellation/rejection reasons |
| Portfolio | Holdings, locked quantities, average cost, realized P&L, valuation snapshots if supported |
| Wallet | Wallet balances, bank-account metadata, transaction ledger, locks, settlements, references |
| Automation | Watchlists, alerts, auto-sell rules, SIP plans, SIP executions |
| Communication | Notifications, read state, delivery or trigger metadata |
| Governance | Activity/audit events, admin actions, system-health events, job outcomes |

The system shall define ownership, retention, masking, deletion, export, and archival rules for each data group before production launch.

# 13. Initial Release Scope

## 13.1 The first release shall include

- Investor registration, login/logout, token refresh, profile, password change, and account status.
- KYC submission, status tracking, private server-managed document storage, and admin approval/rejection.
- Stock search, listing, details, latest/history charts, RSI and MACD indicators, core market rankings, and the indicator-based Strong Buy Today scanner.
- The multiplexed Market Data price WebSocket, plus ticket-authenticated notification WebSocket delivery. Single-stock views subscribe through the multiplexed route.
- Market and limit buy/sell orders with validation, pending status, cancellation where eligible, and holdings updates.
- Wallet available/locked balances, transaction history, OTP-protected operations, and linked bank-account management within the approved simulation model.
- Portfolio and holdings dashboard with basic P&L and allocation.
- Watchlists, one-time price alerts, auto-sell rules, SIP creation and execution history, and notifications.
- Client-side PDF reports for portfolio, capital gains, account statements, and trade book.
- AI market assistant with advisory disclaimer, rate limits, and privacy controls.
- Admin dashboard, user management, KYC queue, stock management, price operations, and basic system health.
- Responsive web experience, server-side authorization, PostgreSQL-backed durable processing, monitoring, and automated critical-path tests.

## 13.2 The first release shall not include unless separately approved

- Real-money deposits, withdrawals, or live exchange execution.
- Guaranteed investment recommendations, financial advice, or price predictions.
- Fundamental-data scraping, fundamentals-based scoring, or a 15-minute combined Best Buy ranking.
- Unapproved automated collection or redistribution of Yahoo Finance fundamentals or other third-party licensed data.
- RabbitMQ, Erlang, Kafka, or infrastructure dependencies beyond the approved Market Data Redis cache/coordination use without an approved need.
- A separate KYC, Wallet, Automation, Report, Administration, or Audit microservice for the initial release.
- Options, futures, margin, short selling, derivatives, or complex order types.
- Multi-currency settlement or cross-border banking workflows.
- Social trading, public profiles, copy trading, or user-generated investment communities.
- Unbounded file types, arbitrary script uploads, unrestricted public document access, or mandatory S3-compatible storage.
- Direct AI execution of trades, withdrawals, KYC decisions, or administrative changes.
- Mobile-native applications unless separately scoped.

# 14. Future Enhancements

- Approved fundamentals ingestion from an official or licensed provider, with source, reporting-period, freshness, and licensing controls.
- A precomputed combined recommendation score using fundamentals, technical indicators, and liquidity. Such calculation shall run on scheduled or data-change events, not whenever a user opens the Market page.
- Production object storage for profile, KYC, and stock files when deployment scale or durability requires it.
- Production-grade payment and bank verification integrations.
- Exchange-grade order routing, partial fills, advanced order types, and corporate actions.
- Tax-lot accounting, tax reports, dividends, and capital-gains workflows.
- Personalized education, risk profiling, suitability checks, and goal-based investing.
- Advanced charting, screeners, custom indicators, backtesting, and portfolio optimization.
- Push/email/SMS notification channels with user preferences.
- Multi-currency portfolios and international settlement.
- Mobile/PWA experience, offline read support, and biometric authentication.
- Advanced AI citations, conversation history, evaluation, prompt governance, and human review controls.
- Redis outside the approved Market Data cache/coordination use, RabbitMQ, Kafka, or another broker only if measured load, delivery topology, or operational requirements justify the additional infrastructure. RabbitMQ and Erlang are not required for the initial release.

# 15. Success Criteria and Acceptance Measures

The product shall be considered ready for release acceptance when:

1. A new user can register, log in, submit KYC, and see a clear pending/approved/rejected state.
2. An administrator can approve/reject KYC and the user’s trading eligibility changes accordingly.
3. An approved user can search for a stock, view a current or clearly timestamped quote, inspect history, and add the stock to a watchlist.
4. A valid buy order updates order history, wallet state, and holdings exactly once.
5. A valid sell order updates holdings, realized P&L, wallet locked funds, and later settlement exactly once.
6. Invalid orders for unapproved users, insufficient funds, insufficient holdings, invalid quantities, and invalid limit prices are rejected without side effects.
7. Wallet balances and the transaction ledger reconcile for all supported wallet and trading scenarios.
8. An alert triggers one notification and transitions to the expected state when the target is crossed.
9. An auto-sell trigger creates no duplicate order and uses standard sell validation.
10. A SIP due for execution creates a traceable result and history entry, including failure reason when not executed.
11. Users cannot access another user’s profile, wallet, holdings, alerts, documents, reports, or notifications by changing identifiers or URLs.
12. Admin-only routes and APIs reject non-admin users.
13. Core read requests meet the approved performance targets under representative load.
14. Critical-path automated tests pass, including security, order/wallet invariants, settlement idempotency, and admin authorization.
15. Production configuration contains no plaintext secrets, and sensitive data is absent from ordinary logs.
16. The application provides usable responsive layouts and accessible keyboard/focus behavior for core flows.
17. A multi-stock screen uses one price WebSocket for its distinct visible stock IDs and removes obsolete subscriptions without duplicate connections.
18. A notification WebSocket accepts a valid single-use ticket and rejects missing, expired, reused, or cross-user tickets.
19. Strong Buy Today returns at most five deterministic RSI and MACD candidates and clearly identifies the feature as technical and non-personalized.
20. Every public Gateway route resolves to an owning microservice without a monolith fallback.

# 16. Traceability Matrix

| Objective | Supporting requirements/modules |
| --- | --- |
| Secure onboarding | 6.1, 6.2, 7, 11.4 |
| Research and informed decisions | 6.3 including Strong Buy Today, 6.4, 6.8, 6.9, 6.14 |
| Controlled trading | 6.5, 6.6, 8, 9.3, 9.4 |
| Correct money and settlement handling | 6.7, 8, 11.1, 11.2, 11.3, 12 |
| Automated investing and monitoring | 6.9, 6.10, 6.11, 6.12 |
| Operational governance | 6.2, 6.15, 11.4, 11.8 |
| Usable product experience | 6.16, 9, 11.4, 11.5, 11.6, 11.9 |
| Scalability and service ownership | 1, 6.4, 11.2, 11.7, 11.8, 17 |

# 17. Technical Stack

## 17.1 Frontend

| Concern | Technology |
| --- | --- |
| Application type | Responsive single-page web application |
| Language | JavaScript with JSX |
| Framework | React 18 |
| Build and development | Vite |
| Routing | React Router |
| State management | Redux Toolkit with redux-persist |
| API client | Axios with centralized interceptors and token refresh handling |
| Styling and UI | Tailwind CSS, shadcn/ui-style components, Radix UI primitives |
| Icons | Lucide React |
| Charts and visualizations | Recharts and Chart.js |
| Real-time communication | Native browser WebSocket; one multiplexed connection for visible stock IDs and a separate notification WebSocket |
| Reports and exports | Client-side PDF generation with an approved React-compatible library |
| Quality | ESLint, unit tests, integration tests, accessibility tests, and end-to-end tests |

## 17.2 Backend

| Concern | Technology |
| --- | --- |
| Language and runtime | Java 21 LTS |
| Framework | Spring Boot 4.x; documented compatibility exceptions require approval |
| API style | Spring MVC for blocking services and Spring WebFlux for reactive services |
| Security | Spring Security, JWT access tokens, refresh-token sessions, BCrypt password hashing |
| Persistence | Spring Data JPA and Hibernate for blocking domains; Spring Data R2DBC for reactive domains; PostgreSQL |
| Mapping and model support | Lombok with explicit DTO mapping; MapStruct may be used where approved |
| Caching | Spring Cache/local caches where appropriate; Redis for approved Market Data cache and coordination responsibilities |
| Scheduling and async work | Spring Scheduling, async execution, and virtual-thread support where appropriate |
| Real-time backend | Spring MVC with native WebSocket support for Market Data browser display and authenticated Trading execution streams |
| External market data | Provider adapter for prices and history; licensed provider required for production |
| File processing | Apache POI, OpenCSV, and controlled document/image upload handling |
| API documentation | Springdoc OpenAPI |
| Logging | SLF4J with Spring Boot logging; structured and correlation-aware production configuration |
| Testing | JUnit, Spring test support, AssertJ, REST-assured, and JaCoCo |

## 17.3 Microservices and platform architecture

| Concern | Technology or pattern |
| --- | --- |
| Architecture style | Independently deployable domain-oriented microservices |
| Service discovery | Spring Cloud Netflix Eureka |
| API entry point | Spring Cloud Gateway |
| Service communication | Synchronous REST for request/response flows; PostgreSQL transactional outbox workers plus authenticated internal REST for durable asynchronous delivery |
| Primary database | One PostgreSQL database with `identity`, `market_data`, `portfolio`, `trading`, and `notification_delivery` owner schemas |
| Configuration | Externalized environment or secret-provider configuration; no credentials in source control |
| Operations | Spring Actuator, structured logs, metrics, readiness/liveness checks, and system-health monitoring |
| Deployment composition | Eight deployable applications: two platform applications and six domain services |

## 17.4 Required service decomposition

| Service | Responsibilities | Owned data |
| --- | --- | --- |
| API Gateway | Single frontend entry point, routing, request correlation, rate limiting, CORS, and edge policies | Route and policy configuration; no business records |
| Service Registry | Netflix Eureka registration and discovery | Discovery metadata only; no business records |
| Identity Service | Registration, login, token lifecycle, users, roles, profile, password, KYC submission/review, and admin user operations | `identity` schema; private KYC storage and controlled profile-image storage |
| Market Data Service | Stock master, prices, history, RSI/MACD, rankings, external-provider ingestion, shared provider WebSocket subscriptions, browser display stream, authenticated Trading execution stream, stock images, and finalized-candle outbox | `market_data` schema and controlled stock-image storage |
| Trading Service | Orders, market-session rules, cancellation, watchlists, price alerts, auto-sell, SIP, automation execution, and notification outbox | `trading` schema |
| Portfolio Service | Holdings, reservations, average cost, realized/unrealized P&L, wallet, bank accounts, OTP challenges, ledger, and settlement | `portfolio` schema |
| Notification Service | In-app notifications, unread state, idempotent internal delivery, WebSocket tickets, and native notification WebSocket | `notification_delivery` schema |
| Market AI Service | Read-only natural-language market assistant, approved market-context retrieval, provider integration, and advisory safety | No owned write schema; read-only market-data contract |

## 17.5 Microservices communication and data rules

| Rule | Requirement |
| --- | --- |
| Public routing | Every public capability shall have one owning service and route through the API Gateway; no monolith fallback is permitted. |
| Boundary security | Every service shall validate user authentication or internal service identity at its boundary. |
| Database layout | One PostgreSQL database shall contain the `identity`, `market_data`, `portfolio`, `trading`, and `notification_delivery` service-owned schemas. |
| Data ownership | A service shall not write another service's schema; cross-service operations shall use APIs, scalar identifiers, outbox delivery, or approved read-only access. |
| Durable delivery | Producer-owned outbox records shall support claiming, bounded retries, failed-delivery inspection, replay, and consumer idempotency. |
| Event contract | Events shall include identifiers, type, source, destination, aggregate data, timestamps, schema version, correlation data, status, and retry metadata. |
| Market live delivery | Market Data shall keep browser/display subscriptions separate from Trading execution subscriptions. The shared provider connection may feed both, but browser visibility shall not control automated Trading monitoring. |
| Candle outbox boundary | `MARKET_5M_CANDLE_CLOSED` shall be emitted only after finalized five-minute candle persistence and shall remain separate from tick-level execution-price delivery. |
| Messaging infrastructure | RabbitMQ, Erlang, Kafka, and a separate rules engine are not required for initial-release correctness. Redis is approved only for rebuildable Market Data cache/coordination storage, not durable event delivery. |
| Trading consistency | Trading and Portfolio shall use authenticated reservation, commit, release, reconciliation, and idempotency contracts. |
| Health | Services shall distinguish liveness, readiness, dependency failure, and degraded operation where supported. |
| Compatibility | Frontend API paths shall remain compatible while services remain independently testable and operable. |

## 17.6 Technical implementation principles

| Area | Requirement |
| --- | --- |
| Business logic | Business rules shall remain outside controllers and UI components and shall have unit, integration, security, contract, and concurrency tests. |
| Source of truth | PostgreSQL shall own durable business state; Redis and other caches may optimize Market Data reads/coordination but shall remain rebuildable. |
| Configuration | Runtime settings and secrets shall be externalized and excluded from source control and build artifacts. |
| File storage | Profile, KYC, and stock files shall use configurable server-managed storage with private KYC access and validated public image routes. |
| Market-data usage | External market data shall be treated as display and simulation data unless its contract authorizes production trading use. |
| Scheduled processing | Refresh, settlement, automation, and notification jobs shall use bounded work, idempotency, recovery, and observable failure states. |
| Operations | Every service and scheduled worker shall expose health information and safe diagnostic logs. |

# 18. Glossary

| Term | Meaning |
| --- | --- |
| AMO-style order | An order accepted outside market hours and held for later processing according to market-session rules |
| Available balance | Wallet funds currently eligible for withdrawal or new purchases |
| Locked balance | Wallet funds reserved for pending buys or unsettled proceeds |
| Auto-sell | A rule that submits a sell order when a target or stop-loss condition is met |
| KYC | Know Your Customer identity-verification process |
| Limit order | An order that executes only at a price satisfying the user’s limit condition |
| Market order | An order intended for execution at the applicable current market price |
| SIP | Systematic Investment Plan; a recurring investment instruction |
| Settlement | The process that makes eligible trade proceeds or obligations final and available |
| Watchlist | A user-owned collection of stocks tracked for research or monitoring |
| Indicator-based buy candidate | A non-personalized RSI/MACD scanner result; not guaranteed advice or a fundamentals-based recommendation |
| Multiplexed WebSocket | One WebSocket connection carrying updates for multiple distinct visible stock IDs |
| Transactional outbox | A producer-owned PostgreSQL record written with business state and delivered later by an idempotent worker |
| Service-owned schema | A PostgreSQL schema whose write model and migrations belong to one microservice |
